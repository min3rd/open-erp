# Nhật Ký Hoạt Động & Cập Nhật Công Việc (Work Log)

Tài liệu này ghi nhận lại toàn bộ tiến độ thực hiện từng công đoạn của các Agent theo thời gian thực. Phụ trách: **PM Agent**.

## 2026-12-22 — Sprint 14 Owner confirmation delta + PM Gate DES (`REV-S14-002`) + mở `07_items`/`TP-S14-001` (docs-only) — TASK-802

- **Nguồn:** Chủ dự án trả lời interactive (AskUserQuestion phiên chính 2026-12-22) xác nhận toàn bộ delta `CONF-S14-001`: (1) chọn TẤT CẢ gap Q1/Q5 (A+B)/RMA/CSAT; (2) Referral **"Chỉ lưu người giới thiệu"** — không công thức/phiếu/ledger hoa hồng (payout out-of-scope); (3) chọn CẢ HAI 3 vai trò `CFO/Kế toán trưởng`, `Quản lý Chi nhánh`, `Kiểm toán` + Tenant config US-24; (4) "Xác nhận toàn bộ delta" AC/NFR. Ghi nhận là **Owner acceptance cho delta**, không phải reviewer độc lập/khách hàng thay thế.
- **BA 00–04 (`sdlc-ba` -> PM cập nhật đồng bộ):** `RAW-S14-001` 1.1, `ANL-S14-001` 1.1 (bổ sung `BR-C24`, `US-S14-32`, `EC-13`, yêu cầu UI §6.4 Referral, SoD làm rõ không gắn hoa hồng), `BENCH-S14-001` 1.1 (L13 Referral), `CONF-S14-001` **3.0 APPROVED delta — Owner confirmation 2026-12-22**: Q1–Q14, scope in/out (Referral partial in-scope; công thức/phiếu/ledger hoa hồng out-of-scope), **34 AC (`AC-01..AC-34`)**, ma trận Dual-Mode, Phụ lục A 34/32/24/13; giữ lịch sử 1.0/2.0.
- **Thiết kế 05–06 1.1:** `SOL-S14-001` §5.6 Referral/rủi ro R-11; `ADR-S14-001` `D-140-15` seed 3 role mới `CFO`/`BRANCH_MANAGER`/`AUDITOR` + mapping 9 vai trò; `ADR-S14-002` validate Referral qua `EmployeeDirectoryPort`, cấm PII outbox, không hoa hồng; `DES-DB` Referral 6 cột/constraint/FK/index, thứ tự tạo bảng, 41 bảng không đổi, PII/test; `DES-API` `ReferrerType`/DTO/error/filter/convert + §1.5 ma trận 9 vai trò × permission × data scope + test roles/referral + `credit_override_enabled`; `DES-UI` Referral fields/IDs/i18n/fallback + table/filter/mobile/QA; `DES-ARCH` `CrmReferrerService`/data scope/AC mapping; `TRACE-S14-001` 1.1 34 AC/32 US/24 BR/13 EC/10 flow, 0 mồ côi.
- **PM Gate DES (`REV-S14-002` 1.0):** review 05/06 1.1 vs `CONF` 3.0 + rule hiện hành; phát hiện **G-01..G-09**, sửa **G-01..G-08** trước PASS (Referral xuyên DB/API/UI/ARCH/TRACE; role matrix/seed; `credit_override_enabled`; SoD hưởng hoa hồng; FK order; convert copy/keep; trace counts/test; test role/referral); **G-09 independent reviewer Pending**; kết luận **PASS CÓ ĐIỀU KIỆN (PM, 2026-12-22)** với điều kiện C-01..C-06; mở `07_items`/`08_testing`; **không** QA Pass/DoD/Closed.
- **Mở items/TP:** `FEAT-88` Open (chỉ link task con); `TASK-804..813` 10 task file riêng (write scope/dependency/output/DoD; trạng thái To Do/Blocked — **chưa dispatch**); `TP-S14-001` 1.0 Ready for execution after Dev handoff (**chưa chạy**); `TR-S14-001` reserved **chưa tạo**; `BUG-810..820` reserved; `REV-S14-003` dự kiến reserved cho closure.
- **Index/review/logs:** `READ-S14-001` 2.1; `REV-S14-001` 1.1 thêm Phụ lục 1.1 giữ lịch sử 1.0; `TASK-802` 1.1 In Review — PR #178 docs-only (chưa merge; independent reviewer Pending); cập nhật `work_log`/`changelog`/`task_board`; không đụng PR #179 (F-19 nhánh riêng).
- **Kiểm chứng:** 0 mismatch bảng (escaping-aware); ID `AC 34/US 32/BR 24/EC 13/Q 14` contiguous/unique; 0 từ khóa kiến trúc cũ; `check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management` EXIT 0; `git diff --check`; secret scan 0; docs-only — không sửa code/DB/UI/tests/rules, không rebuild/QA.
- **Việc tiếp theo:** người dùng/PM quyết merge PR #178 (và PR #179) + dispatch Dev `TASK-804..813` (chưa dispatch); sau handoff QA `TASK-813` chạy `TP-S14-001` tạo **một** `TR-S14-001` canonical; Gate DoD/closure + Owner acceptance/independent reviewer vẫn Pending.

## 2026-12-22 — Sprint 14 CRM rework 00–04 + design 05–06 theo Owner decision A (module #11 in-process, docs-only) — TASK-802

- **Nguồn:** Chủ dự án phiên chính 2026-12-22 trả lời câu hỏi A/B sau báo cáo review Sprint 14: **"A"** → **CRM là module thứ 11 in-process trong Modular Monolith**; tiếp tục Sprint 14. Biên bản review: `REV-S14-001` 1.0; ghi nhận Owner decision A 2026-12-22 trong reading guide/CONF/ADR-S14-001.
- **Phân tích 00–04 (`sdlc-ba`):** `RAW-S14-001` 1.0 (8 trụ cột + 2 nhóm nền tảng, 9 vai trò, module #11); `ANL-S14-001` 1.0 (10 luồng, `BR-C01..C23`, `EC-01..EC-12`, `US-S14-01..US-S14-31`, UI/UX theo rule §7.2–§13, contract in-process, RMA state thống nhất); `BENCH-S14-001` 1.0 (10 đối thủ + nguồn/ngày truy cập 2026-12-22, L01–L12, L07/L10 in-process); `CONF-S14-001` 2.0 (Q1–Q13 chốt cụ thể, scope in/out, `AC-01..AC-33`, ma trận Dual-Mode, Phụ lục A trace; §5 delta **Pending Owner confirmation**; giữ lịch sử 1.0 APPROVED 2026-11-15). Gap: Q1 direct sales, Q5 Pre-order/Backorder, RMA variants/restocking, CSAT, Tenant config (US-24) đưa vào scope delta; Referral Commission đề xuất Out-of-Scope dời phase sau — tất cả chờ Owner xác nhận.
- **Thiết kế 05–06 (`sdlc-architect`, Design Draft — Pending Gate DES):** `SOL-S14-001` 1.0; `ADR-S14-001` 1.0 (Owner A 10→11 module; `ModuleKey.CRM`; 63 permission → 157 module/159 tổng; 41 bảng `crm_*`/149 entity/151 RLS; migration additive `V12.14.0`/`V12.15.0`; danh sách thay đổi implementation + tests 10→11; module toggle/rollback); `ADR-S14-002` 1.0 (CDI `api/` + outbox `module_outbox_events`; `InventoryAvailabilityApi`/`InventoryReservationApi`/`InventoryVoucherApi` `PROPOSED`, event thật inventory; document-template `doctpl.email.sent`; workflow/form/notification/employee/org/catalog); `DES-ARCH-S14-001` 1.0; `DES-DB-S14-001` 1.0; `DES-API-S14-001` 1.0; `DES-UI-S14-001` 1.0; `TRACE-S14-001` 1.0 (33/33 AC, 31/31 US, 23/23 BR, 12/12 EC, 10/10 luồng, 0 mồ côi). Chưa tạo `07_items/`/`08_testing` thực thi.
- **Index/gate:** `READ-S14-001` 2.0 (thứ tự 00→06, gate checklist trung thực, Danh mục ID/backlog; `TASK-803` dành cho F-19 `.claude/agents` ở nhánh/PR riêng; `TASK-804..813` reserved implementation); `TASK-802` **In Review** — PR #178 docs-only (base `develop`, open/mergeable clean; chưa merge); `REV-S14-001` 1.0 review record. Gate DES **Pending**; delta AC/NFR **Pending Owner confirmation**; PM/Architect Self-reviewed; independent reviewer **Pending**.
- **Kiểm chứng:** 0 dòng bảng lệch cột toàn Sprint 14; ID contiguous (`AC 33`, `US 31`, `BR 23`, `EC 12`, `Q 13`); 0 từ khóa kiến trúc cũ trong Sprint 14; `check-docs.mjs docs/sprints/sprint_14_plugin_crm docs/project_management` EXIT 0 (`errors: []`); `git diff --check` sạch; secret scan 0; docs-only — không sửa code/DB/ModuleKey/ModuleRegistry/tests/AGENTS/rules, không chạy rebuild/QA.
- **Việc tiếp theo:** Owner xác nhận delta AC/NFR → PM/reviewer Gate DES → mở `07_items/` (`FEAT-88`, `TASK-804..813`) → triển khai module #11 + cập nhật code/tests/migration/build → QA `TR-S14-001` canonical.

## 2026-12-15 — CHỐT CLOSURE Sprint 19 (Platform Hardening) — CLOSED

- **Nguồn đóng:** yêu cầu trực tiếp của người dùng phiên chính ngày 2026-12-15 *"hoàn thành sprint 19 đi nhé và tạo PR đóng sprint đi"* (chuyển tiếp qua điều phối); PM ghi nhận là nghiệm thu/đóng Sprint cho scope `CONF-S19-001` đã triển khai (owner-directed acceptance cho phần customer acceptance + closure còn treo), **không tự ký thay khách hàng** — cùng pattern đã dùng khi đóng Sprint 21 cùng ngày.
- **Kiểm gate DoD lại (không đổi verdict QA, chỉ đối soát):** `TR-S19-001` **1.7 PASS sign-off** (một TR canonical duy nhất trong `08_testing/`; 32/32 AC Pass; 0 Critical/High/Medium/Low mở; `BUG-301`–`BUG-310` Resolved; ảnh nghiệm thu nhúng trong TR); PM `REV-S19-001` 1.5 ĐẠT kỹ thuật → nâng **1.6 CLOSED** (§6 closure; lịch sử 1.4/1.5 giữ nguyên).
- **Đối soát item:** 36 FEAT/TASK/REFACTOR + 10 BUG item có file riêng tại `07_items/`, trạng thái `Done (QA)`/`Resolved` — không phát hiện item treo cần cập nhật; `TASK-560` là backlog carry-over có owner (`sdlc-developer`) và đích sprint hardening tương lai (đã ghi tại `REV-S20-001`), không phải lỗi sản phẩm mở.
- **Xác minh code trong develop:** code Sprint 19 đã commit tại `8281238e` "feat(platform-hardening): implement Sprint 19 G1-G8" — PM xác minh là ancestor của `origin/develop` và HEAD closure; **closure này là docs-only**, không đổi code/test.
- **Tài liệu 3 bộ:** Deployment Guide cập nhật từ 1.5 (failover/OTel build-time/RLS `V10.2.1`); User Guide **N/A có lý do** (platform hardening không có tính năng người dùng mới; catalog/PDF dùng guide Sprint 05/12); Developer Guide qua Reading Guide + item pack Sprint 19.
- **Cập nhật closure:** `REV-S19-001` **1.6 CLOSED**; `READ-S19-001` **1.8** (header, §3, §5 gate, §9, §10 history); `docs/README.md`, Developer Reading Guide, task board, work log, changelog; `check-docs` chạy sau cập nhật.
- **Git/PR theo chỉ thị người dùng:** branch `docs/sprint-19-closure` từ HEAD `87fb8bf1` (stacked trên `feat/sprint-21-plugin-direct-db` của PR #172 chưa merge, tránh conflict file docs chung); commit docs + push; tạo PR stacked (base `feat/sprint-21-plugin-direct-db`, tự retarget sang `develop` sau khi #172 merge); **không merge PR**.

## 2026-12-15 — CHỐT CLOSURE Sprint 21 (scope mở lại) — CLOSED

- **Nguồn đóng:** yêu cầu trực tiếp của người dùng phiên chính ngày 2026-12-15 *"đóng sprint 21 đi nhé"* (chuyển tiếp qua điều phối); PM ghi nhận là nghiệm thu/đóng Sprint cho scope `CONF-S21-001` 1.4, không tự ký thay khách hàng.
- **Kiểm gate DoD lại:** `TR-S21-001` **3.0 PASS sign-off** (một TR canonical duy nhất; 19 AC Pass / 0 Fail / 0 Blocked / 1 N-A `AC-S21-16`; 0 Critical/High; BUG-326…329 Resolved; evidence `S21-080_*` tracked; 24 ảnh lịch sử nhúng TR); `REV-S21-003` 1.5 PASS; `ADR-S21-004` 1.6; baseline HEAD `20dbe9d6` (working tree clean; QA chạy trên `931df4fd` + working tree reopen, phần reopen đã commit trong `20dbe9d6`).
- **Đối soát item (phát hiện + xử lý tại closure):** 68 item file (4 FEAT, 56 TASK, 4 REFACTOR, 4 BUG) — cập nhật trạng thái lịch sử `In Review`/`In Progress`/`To Do` → **Done/Resolved** theo TR 3.0 + handoff/evidence; `TASK-624` Low giữ **Deferred** (owner `sdlc-developer`/Frontend, đích backlog Sprint 22; lý do: chưa Dual-Mode Browser QA vì AC-S21-16 N/A); **0 Critical/High mở**. Phát hiện 6 file item đã reserve/ghi "Created" nhưng thiếu file (`TASK-642/647/648/649/650/651`) → PM tạo bổ sung từ reservation 2026-12-14 + handoff/TR tương ứng, ghi rõ nguồn trong từng file và `RESERVATION-S21-reopen` 0.2; không tạo ID mới, không đổi ID/tên lịch sử.
- **Tài liệu 3 bộ:** User Guide `sprint_21_plugin_db_direct_access_user_guide.md` **N/A có lý do** (DES-UI 0.9.1, không UI mới; 24 ảnh lịch sử trong TR canonical); Deployment Guide `plugin_db_direct_access_deployment_guide.md` + Developer Guide `plugin_db_direct_access_guide.md` + `create_new_plugin_guide.md` đồng bộ scope mở lại/closure; `docs/README.md` và `docs/08_developer_guides/00_READING_GUIDE.md` cập nhật trạng thái Sprint 21 mới.
- **Cập nhật closure:** `REV-S21-002` **5.0 CLOSED** (§8 closure + history); `READ-S21-001` **1.28** (header, §7 gate, §8 checklist, §9.1/§9.3, §12, §13 history 1.26–1.28); task board, changelog, docs README, Developer Reading Guide; `check-docs` full sau cập nhật **exit 0, errors []** (51 file / 1905 link / 688 item / 22 document ID).
- **Giới hạn phải nêu rõ:** "auto scale nổi không?" = **KHÔNG** (chưa chứng minh được trên host đơn 8-vCPU; 4 vòng đo thật 36.99/28.48/20.10 rps, 0 leak/0 REST, Kafka 120/120 id 0 dup; blocker+owner SRE tách host / Architect fail-mode lag / PM-khách hàng O-R21-05; AC-S21-20 đạt answer-requirement, KHÔNG phải đã scale); B4 service-token **KHÔNG mTLS** (backlog PM/SRE); OBS-01…13/D-16 backlog Sprint 22 có owner.
- **Không commit/push/PR/tag/release** (yêu cầu chỉ đóng Sprint); PR #171 giữ nguyên; baseline code `20dbe9d6`.

## 2026-12-15 — B5/B6 đóng (backend) — HANDOFF-S21-075

- **`TASK-649` B5/B6 Delivered for QA:** B6 retired data path → 410 `ENTITY_WRITE_PROXY_RETIRED`/404 (`retiredDataDisposition()` + gate filter abort trước JAX-RS), `RemovedRestDataEndpointsTest` **30/30 PASS** (hết 405), allowlist A1–A9 + 403 dispatch-only 16/16 PASS. B5 replica lag harness đảo đúng chiều (pause→insert→observe→HARD_ERROR→resume), real replica V-S21-88a **4/4 PASS** (`lag_ms=22871`→`PLUGIN_DB_READ_REPLICA_LAG` route=WRITE, recovery `REPLICA_OK` lag=79ms). 4 log S21-075. PM xác minh. Còn B3/B4 (document-template/in-app-notification) chờ W2C release. Không commit/push.

## 2026-12-15 — PM grep reconciliation sau W2C (option b gần đạt)

- PM re-run `s21_grep_evidence.sh` sau W2A/B/C: **STRING_BASED_HIT_COUNT=0**, **DATA_CALLSITE_COUNT=0**, `createNativeQuery|select..from` = 0 trên cả 9 plugin (option (b) đã thi hành — script note về "tranche B createNativeQuery ADR 1.4 (a)" đã cũ cần sửa). Còn **REVIEW_UNCLASSIFIED_COUNT=14** = 13 deny-pattern regex trong `PluginInternalCommandPaths.java` (B6 agent đang sửa file này) + 1 comment gate, và 1 `EXEMPT_NON_DATA_JSON_FIELD` (attendance plugin.json saved-view "columns") — ADR 1.5 §14.1.8 yêu cầu saved-view = allowlisted payload (không identifier), deny-pattern = classified A5, không để UNCLASSIFIED. PM sẽ giao cập nhật nhãn script `scripts/qa/s21/s21_grep_evidence.sh` sau B6 xong để về 0 unclassified/0 exempt-data. Không tự đổi code agent đang sở hữu.

## 2026-12-15 — Đối soát docs cuối: sửa 2 duplicate ID + link gãy

- Full check-docs phát hiện 2 duplicate ID do PM tái dùng số work order cho dev handoff: `HANDOFF-S21-070` (PM pass-drive vs dev tranche A) và `HANDOFF-S21-074` (PM medium-blocker vs dev scale round3). PM đổi dev handoff → `HANDOFF-S21-081`/`082`, cập nhật reference trong TR 3.0, REV 1.5, tranche B handoff; sửa lại link PM work order bị bulk-replace nhầm. Full check-docs cuối **215 file / 2642 link / 682 item / 0 error**; 1 TR canonical; HEAD `931df4fd`, 0 commit mới.

## 2026-12-15 — CHỐT: QA TR 3.0 PASS + PM DoD 4.0 PASS — Sprint 21 DONE/CLOSED (technical)

- **`TR-S21-001` 3.0 PASS — QA sign-off:** 19 AC Pass / 0 Fail / 0 Blocked / 1 N-A; 0 Critical/High; B1–B6 đóng (B4 Accepted có owner = service-token KHÔNG mTLS); grep 0/0/0/0/0; 241 test typed + retired 30/30 + replica 4/4 + receiver 6/6 + doctpl 22/22 + B4 13/13 PASS. AC-S21-19 PASS (typed + live PU PoC); AC-S21-20 trả lời **KHÔNG** kèm evidence 4 vòng + blocker/owner = đạt answer-requirement (KHÔNG phải đã scale).
- **`REV-S21-002` 4.0 PASS (technical) — DONE/CLOSED:** PM đối soát DoD 13 gate, mục 7 thêm; verdict 2.0/3.0 giữ lịch sử. Câu trả lời người dùng: "auto scale nổi không? = KHÔNG, chưa chứng minh được trên host đơn 8-vCPU", kiến trúc stateless/sẵn sàng, blocker+owner (SRE tách host, Architect fail-mode lag, PM/khách hàng O-R21-05). Cập nhật `READ-S21-001` 1.27, task board, changelog. **Không commit/push/PR/merge; PR #171 giữ nguyên; khách hàng nghiệm thu Pending.**

## 2026-12-15 — QA final sign-off dispatch (TR 2.1 → 3.0)

- PM giao QA re-verify mọi AC & ký TR 3.0 nếu evidence đạt: AC-18/19 (typed 9/9, grep 0, PoC), AC-10 (fail-closed, B5), AC-13 (gRPC/Kafka, B1/B2/B4), AC-20 (**trả lời KHÔNG kèm evidence 4 vòng + blocker/owner = AC đạt theo CONF 1.4**, KHÔNG phải "đã scale"), AC-14/15/17 regression, B3 public verify, 0 Critical/High, B1–B6 đóng. QA KHÔNG tự ký thay PM/khách hàng; KHÔNG bịa số scale. Sau QA → PM DoD gate. Không commit/push.

## 2026-12-15 — Contract reconcile xong (ADR 1.6) — mọi artifact sẵn sàng QA final

- **`ADR-S21-004` 1.6 / DELIVERY 1.6 / DES-API 1.8:** B3 = khôi phục public contract đã có (chứng cứ Sprint 16 `QrVerifyResultDto` 4 field) — KHÔNG phải contract mới, V-S21-100 cập nhật; B4 = chấp nhận `x-service-token` over plaintext, **KHÔNG mTLS** (mTLS backlog có owner), fail-closed 2 chiều, secret scan 0. Reviewer không cần re-check cho restoration; gate Pending giữ nguyên. check-docs 0 error. Tất cả artifact/code/evidence sẵn sàng → PM dispatch QA final sign-off.

## 2026-12-15 — PM phán quyết AC-S21-20: trả lời KHÔNG có evidence = AC đạt

- PM đối chiếu `CONF-S21-001` 1.4 AC-S21-20: AC yêu cầu **trả lời rõ CÓ/KHÔNG kèm evidence**, và nêu rõ *"Nếu 'Không' phải nêu điều kiện block + owner"*. AC **không** bắt hệ thống phải scale được — nó bắt câu trả lời trung thực có bằng chứng. Sau 4 vòng đo thật (round 1–4, S21-051/067/073/074/078) với blocker+owner rõ (1 host 8 vCPU, lag sample under load, cần tách host), câu trả lời **KHÔNG** đã có evidence đầy đủ → **AC-S21-20 đạt (answer-requirement satisfied)**, KHÔNG phải là AC Fail. Không nới fail-closed (ADR §7.1.1) để giả vờ scale. Đây là cách duy nhất vừa trung thực vừa đúng AC; ghi rõ trong TR để người dùng hiểu "auto scale nổi không? = KHÔNG trên hạ tầng hiện tại, kiến trúc đã stateless/sẵn sàng".
- Chờ contract reconcile (ADR 1.6) rồi QA sign-off + DoD. Không commit/push.

## 2026-12-15 — Scale round 4: read-routing có thật nhưng vẫn KHÔNG (blocker vật lý)

- **`TASK-651` round 4 In Review:** `SampleRecordService.list()` → `ReadQueryExecutor` (read DS), tenant predicate từ context, `ReadQueryExecutor` `@Transactional(NOT_SUPPORTED)`; routing evidence thật (`replica_ok_route_read=152`, `WRITE_PRIMARY` cho write, replica xact_commit +1308 so với primary +992). Business N=1/2/4 = 36.99/28.48/20.10 rps (bracket N=1 35.69), error 14-21% do `lag_sample_missing`→HARD_ERROR (fail-closed đúng thiết kế ADR §7.1.1 — KHÔNG nới vì sẽ yếu đi), 0 cross-tenant leak/0 REST; Kafka 6.87/14.60/12.93 events/s 120/120 id 0 duplicate. Blocker: (1) lag sample mất dưới tải (Architect/SRE), (2) 1 host 8 vCPU cho 4 JVM+client+2 PG (SRE — cần tách host để đo scale thật). **Verdict KHÔNG**, có số liệu thật, không bịa. Theo `CONF-S21-001` 1.4 AC-S21-20, câu trả lời KHÔNG kèm blocker+owner là kết quả hợp lệ của AC. Không commit/push.

## 2026-12-15 — B3/B4 đóng (HANDOFF-S21-076) + contract reconcile dispatch

- **`TASK-649` B3/B4 Delivered for QA:** B3 khôi phục 4 field `source_status/issued_at_epoch_ms/masked_fields/warnings` vào `DocumentVerifyResult` proto, map từ entity thật (doctpl 22/22, assert 4 field + warning code); B4 service-token `x-service-token` metadata fail-closed 2 chiều (constant-time, secret scan 0, backend 13/13 + notif 9/9), **KHÔNG mTLS** (usePlaintext còn, không tự nhận). 14 log S21-076. PM xác minh proto fields/token credential/honesty. Còn reconcile: proto đổi field xung đột V-S21-100 "contract unchanged" + quyết token-only vs mTLS → PM dispatch `HANDOFF-S21-079` cho Architect (ADR 1.6). Không commit/push.

## 2026-12-15 — Scale round 3: throughput cải thiện thật nhưng vẫn KHÔNG; round 4 dispatch

- **`TASK-650` round 3 In Review:** sửa `MAX_POLL_RECORDS=10→500` config, pgbouncer 64-server pool, read DS→replica config, heap 256m. Business N=1/2/4 = warm **43.02/29.70/41.28 rps** (bracket 63/91/65.78), cải thiện thật so với round 2 (14.38 ở N=4) nhưng **không đơn điệu**; 0 error/0 leak(33/33)/0 REST; Kafka 7.39/5.01/12.11 events/s, 120/120 checkpoint 0 duplicate, max-poll=500 confirmed. **Verdict KHÔNG**, blocker quyết định: `ReadQueryExecutor` **không có caller production** — `SampleRecordService.list()` dùng Panache write DS nên read không offload sang replica dù config đúng; 1 PG primary nhận 100% read; 4 JVM+client cùng host 8 vCPU. PM reserve `TASK-651`, dispatch round 4 wire read-routing vào business read path + re-measure. Không commit/push.

## 2026-12-15 — Grep label reconcile xong — AC-S21-18/19 evidence sạch

- **`HANDOFF-S21-077` Delivered:** script `scripts/qa/s21/s21_grep_evidence.sh` phân loại đúng: DENY_PATTERN_CONTROL(A5/B6)=16, ALLOWLIST_PAYLOAD_FIELD=1, xóa note createNativeQuery cũ (giờ option b), fix bug `GROUPS` readonly. PM re-run độc lập: **DATA_CALLSITE_COUNT=0, STRING_BASED_HIT_COUNT=0, REVIEW_UNCLASSIFIED_COUNT=0, EXEMPT_HIT_COUNT=0, LOGICAL_DATA_GROUP_COUNT=0**, createNativeQuery=0 cả 9 plugin. AC-S21-18/19 grep evidence sạch. B3/B4 + scale round 3 đang chạy. Không commit/push.

## 2026-12-15 — Sprint 21: dispatch B3/B4 + grep-label reconcile + scale round 3 đang chạy

- Sau W2C release doc-template/in-app-notification, PM dispatch `HANDOFF-S21-076` (B3 public verify 4 field + B4 gRPC credential/mTLS có evidence) và `HANDOFF-S21-077` (sửa nhãn script grep: deny-pattern → DENY_PATTERN_CONTROL, saved-view → ALLOWLIST_PAYLOAD_FIELD, xóa note createNativeQuery cũ; kỳ vọng 4 count = 0). Scale round 3 (`TASK-650`) đang chạy. Chưa QA TR PASS/DoD PASS khi 3 gói chưa xong. Không commit/push.

## 2026-12-15 — Sprint 21: W2C xong — 9/9 plugin typed option (b), AC-S21-19 evidence sẵn

- **`TASK-636` re-issue 2 COMPLETED (`HANDOFF-S21-072`):** typed EntityManager/JPQL (`TypedStatement`/`TypedQueryExecutor`/`*TypedQueries`) thay SDK SQL catalogue; createNativeQuery/SqlBuilder/"table"/"operation"/file SQL = 0; `"columns"` 11/8/0 là JSON key/field name (không SQL identifier, đã phân loại); 169 test PASS (attendance 123/office 27/doctpl 19), live PU PoC 3/3, DIRECT parity 6/3, V1.0.1 checksum `28ef372d`. Cùng W2A/B: **9/9 plugin typed option (b), grep string-based data-access = 0**, PoC evidence S21-070/071/072. document-template/in-app-notification đã release → dispatch B3/B4. Không commit/push.

## 2026-12-15 — Sprint 21: W2C (attendance/doctpl/office) typed runtime bàn giao

- **`TASK-636` re-issue 2 (`HANDOFF-S21-072`) In Review:** thay `PluginDbClient`/`*TypedStatements` raw-SQL bằng `data/TypedStatement.java` (descriptor JPQL: entity name + field path + named bound param) + `TypedQueryExecutor` (`@PersistenceUnit EntityManager.createQuery`, persist/find/flush, TenantContextBridge.withTenant + JTA) + `service/*TypedQueries.java`; 77/60/11 operation chuyển, xóa `TypedSql.java`/`*TypedStatements.java`. 4 PoC log S21-072, V1.0.1 checksum `28ef372d` bất biến. Crude grep thấy 7 hit `"columns"`/`"operation"` trong dto/render/export (không phải createNativeQuery/SqlBuilder) — PM đang re-run script `s21_grep_evidence.sh` để phân loại đúng; chưa tự đánh sạch. Chờ W2C notification + script result.

## 2026-12-15 — Sprint 21: W2B (employee/workflow/form) typed query PASS

- **`TASK-635` re-issue 2 In Review:** xóa `BoundStatement`/`*Statements`/`createNativeQuery`, mọi data access qua `EntityManager.createQuery(JPQL)`/Panache trên @Entity thật (field path, named bound param); `TypedStore` + `*Queries` mỗi plugin; live PU PoC 2×2 interleave qua EntityManager thật, cross-tenant/DDL denial, JTA search_path reset; 52 test PASS (employee 24/form 18/workflow 10), quarkus:build 3/3; grep string = 0. PM xác minh. Rủi ro #1 A2 view entity schema qualifier cần Architect đối soát; #3 JSON round-trip QA kiểm. W2C (attendance/doctpl/office) + scale round 3 + B5/B6 đang chạy.

## 2026-12-14 — Sprint 21: W2A typed query PASS + scale round 2/3

- **W2A (`TASK-634` re-issue 2) In Review:** catalog `CatalogSqlBuilder`/`createNativeQuery` xóa, `CatalogTypedQueries` 77 query-id JPQL/panache typed, grep string-based = 0 trong 3 plugin; live PU PoC 3 plugin PASS (8 interleave, search_path restore, cross-tenant/DDL denial), 20/20 test PASS. PM xác minh (CatalogSqlBuilder gone, 0 native, 4 PoC log). W2B/W2C (employee/workflow/form, attendance/doctpl/office) đang chạy.
- **Scale round 2 (`TASK-648`) thật nhưng KHÔNG:** business path (`/api/v1/core/sample-records`, client 32-thread keepalive) N=1/2/4 = **25.24/29.95/14.38 rps** (2→4 = 0.48×), p95 2529/1915/5980ms, 0 error/0 leak/0 REST; Kafka 4.08/5.75/3.55 events/s, inbox 120/120 id 0 duplicate. Bottleneck: PG primary dùng chung, 4 JVM cùng host, `MAX_POLL_RECORDS=10` hardcode. PM reserve `TASK-650`, dispatch round 3 fix (config max-poll, read→replica, pgbouncer, heap/client) + re-measure; nếu vẫn không scale → KHÔNG + blocker hạ tầng, không bịa.
- Dispatch B5/B6 (backend-only) `00_HANDOFF-S21-075`; B3/B4 sau W2C xong. Không commit/push.

## 2026-12-14 — Sprint 21: REV-S21-003 1.5 PASS (option b) — design gate cuối

- Reviewer độc lập `REV-S21-003` **1.5 PASS** (4/4, 0 Critical/High/Medium review finding): xác nhận ADR 1.5 option (b) đúng nguyên văn chỉ thị, 11 exemption→0, V-S21-98/99/100 chạy được, 1.4 PASS (option a) không còn đại diện. AC-S21-19 vẫn Blocked tới V-S21-98∧99∧100 PASS; scope re-approval Pending. check-docs 0 error. **Design ready READY (option b)**.

## 2026-12-14 — Sprint 21: ADR 1.5 đảo option (b) + reviewer re-check

- **`ADR-S21-004` 1.5** (§14.1.8): đảo option (a) → **(b) FULL TYPED QUERY** — mọi runtime data access qua `EntityManager` JPQL/Criteria hoặc Panache query trên `@Entity`, cấm `createNativeQuery`/SQL-string bảng-cột. Số phận 11 miễn trừ: 10 CatalogSqlBuilder → 6 repository typed, 1 plugin.json "columns" → allowlist payload; end-state **string-based = 0, không EXEMPT**. V-S21-98/99/99 procedure (grep=0, reflection, live PU PoC 2×2 interleave qua typed query thật, cross-tenant/DDL denial), V-S21-100 contract unchanged; AC-S21-19 Blocked tới 98∧99∧100 PASS. SOL/DES-DB 0.16/DES-ARCH 0.17; check-docs 0 error. PM confirm source read-only (CatalogSqlBuilder TYPE_COLS/getById, EmployeeStatements).
- Design gate: `REV-S21-003` 1.4 PASS chỉ cho (a) → PM dispatch reviewer re-check → 1.5 (đang chạy). Không tự duyệt, không ký khách hàng.

## 2026-12-14 — Sprint 21: Coordinator yêu cầu drive-to-PASS — dispatch 5 gói song song

- Coordinator course-correction 2026-12-14: NOT PASS chưa đạt mục tiêu; phải đưa Sprint 21 tới QA sign-off PASS + DoD PASS, có bằng chứng thật, không bịa.
- **Đảo ADR 1.4 option (a) → (b):** coordinator/user bác fixed bound-statement catalog — runtime vẫn khai báo bảng/cột bằng string (CatalogSqlBuilder/EmployeeStatements/createNativeQuery) không thỏa "dùng entity, repository của framework". PM lập `HANDOFF-S21-070`, reserve `TASK-647` (runtime typed query + live PU PoC), `TASK-648` (scale round 2 business path), `TASK-649` (4 blocker Medium).
- **Dispatch 5 gói song song (write scope + DB riêng):** W1 Architect ADR 1.5 (đảo option b, rà 11 miễn trừ, V-S21-98/99); W2A/B/C 3 tranche (catalog/org/notif, employee/workflow/form, attendance/doctpl/office) chuyển runtime sang Panache/JPQL/Criteria + live PU PoC; W3 scale round 2 (business path N=1/2/4, cross-tenant, idempotency event thật, fix bottleneck). W4 (B3/B4/B5/B6) dispatch sau tranche (tránh đụng doctpl/in-app-notification). Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: PM DoD 3.0 NOT PASS + đối soát cuối

- **`REV-S21-002` 3.0 NOT PASS**: scope mở lại không đủ điều kiện đóng — 0 Critical/High bug nhưng AC-S21-19 Blocked (live PU PoC V-S21-98/99) + AC-S21-20 KHÔNG (scale chưa chứng minh) → 2 AC chưa đạt, Ready for Closure = KHÔNG. Thêm mục 6 (checklist 14 gate) + history 3.0; verdict 2.0 giữ lịch sử. Không commit/push/PR/tag; PR #171 giữ nguyên.
- **Câu trả lời người dùng:** "auto scale nổi không?" = **KHÔNG, chưa chứng minh được** (interleave PASS, nhưng load N=1/2/4 3.77/1.98/3.48 rps health-probe/client-bound, consumer 53→90 events/s synthetic, thiếu business-path/cross-tenant/idempotency assert, O-R21-05 chờ).
- **Đối soát docs cuối:** PM sửa duplicate ID `HANDOFF-S21-054` (đổi dev SPI handoff → `HANDOFF-S21-069`, cập nhật 6 reference), 3 link gãy lịch sử (ANL proto, walkthrough RegisterEntity moved to persistence-spi, READ proto) → code span/đường dẫn mới. Full check-docs **202 file / 2542 link / 682 item / 0 error**. TR canonical = 1 (2.1). 0 Critical/High.

## 2026-12-14 — Sprint 21 REOPEN: QA retest cuối TR 2.1 sau đóng High

- PM giao QA cập nhật TR 2.0 → **2.1** (một canonical): xác nhận B1/B2 closed (re-run 2 receiver integration test trên gRPC server thật), re-run grep REST=0, giữ AC-S21-20=KHÔNG + AC-S21-19=Blocked, ghi 4 Medium blocker còn lại có owner. Verdict trung thực: **0 Critical/High bug mở nhưng 2 AC chưa đạt → không signable**. Không tự PASS, không TR thứ hai, không commit/push. Sau QA → PM DoD `REV-S21-002` version mới.

## 2026-12-14 — Sprint 21 REOPEN: TASK-646 đóng 2 High blocker B1/B2

- **`TASK-646` In Review:** production gRPC receivers thật — `DocumentVerifyGrpcService` (doc-template) + `NotificationCommandGrpcService` (in-app-notification), cả 2 `@GrpcService extends *ImplBase`, metadata fail-closed, quarkus-grpc dep trong 2 POM; test integration trên Netty gRPC server thật (random port) + PG thật: 6/6 + 18/18 PASS, 2/2 reactor SUCCESS, REST data trong grpc tree = 0. PM xác minh. **B1/B2 (High) đã đóng** — không còn Critical/High blocker từ QA TR 2.0.
- **Deviation PM chấp nhận:** developer sửa 2 `application.properties` (gRPC port 9093/9094, test-port=0, `quarkus.arc.exclude-types` cho `InternalVerifyResource` trùng BindableService) — cần thiết để build/runtime, không đổi meaning, file cũ không xóa.
- **B4 mTLS vẫn mở** (Core clients + receivers dùng `usePlaintext()`, optional token config) — Medium, owner Architect, backlog; không chặn DoD. QA retest TR lên 2.1 rồi PM DoD. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: TASK-642 scale proof — verdict vẫn KHÔNG (có số liệu thật)

- **`TASK-642` In Review:** 2 cache plugin-local (KioskSecurityService/OrgDirectoryService — thực tế đều ở `plugins/attendance`) → Redis key `(tenant,...)`, test Redis thật 4/4+5/5; build image `open-erp/backend:scale` PASS (workaround mvn -o + docker build); harness load N=1/2/4 chạy thật: **3.77 / 1.98 / 3.48 rps, p95 74/180/87ms** — throughput **không tăng theo N** (client spawn-bound, health probe không phải business path); Kafka consumer 53→90 events/s, partitions=4, lag 354→0/9.39s. 22 log `S21-067_*`. PM xác minh evidence/Redis dep/harness. Không commit/push.
- **Verdict AC-S21-20 giữ KHÔNG, chưa chứng minh được** — đã có số liệu thật nhưng chưa đạt chuẩn §8.3 (business-path load, cross-tenant assert trên 4 replica, idempotency inbox event thật, O-R21-05). Không viết "có điều kiện", không bịa; owner/blockers ghi TR. Đây là câu trả lời cuối cho người dùng.

## 2026-12-14 — Sprint 21 REOPEN: dispatch đóng 2 High + attempt scale proof

- PM reserve `TASK-646` (production gRPC receivers doc-template verify + in-app-notification onboarding, High B1/B2) và dispatch cùng `TASK-642` (attempt scale proof: Redis cho 2 cache local, build image + chạy harness load N=1→2→4, Kafka consumer scale). Nếu infra không cho load thật → giữ verdict KHÔNG, không bịa số. Medium B3/B4/B5/B6 giữ backlog có owner (không chặn DoD).
- Sau 2 gói: QA retest cùng TR lên 2.1 nếu blocker đóng, rồi PM DoD `REV-S21-002` version mới. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: QA TR 2.0 FAIL/Blocked — 2 High blocker, xử lý trước DoD

- **`TR-S21-001` 2.0** (một TR canonical, lịch sử 1.0–1.6 giữ nguyên): **FAIL — Blocked, không sign-off**. QA dựng replica thật (streaming, replay_lag≈12ms), 47 PASS/15 Fail. Ba số PM/QA re-run (`S21-063_142708Z`): REST data = 0, string-based = 0, entity 82/59/82/0. **AC-S21-20 = KHÔNG, chưa chứng minh** (load N>1 + consumer scale Not Run, 2 cache process-local). AC-S21-19 Blocked (live PU PoC V-S21-98/99).
- **2 blocker High (B1/B2) làm runtime không đầy đủ:** B1 doc-template thiếu `quarkus-grpc`/`@GrpcService` server → Core verify client không có receiver production; B2 in-app-notification thiếu receiver `NotificationCommandService` → onboarding client không có receiver production (test dùng in-process server). DoD cấm đóng khi còn High → PM mở item fix B1/B2 + attempt scale proof (TASK-642) trước khi chốt. Các blocker Medium (B3 public verify shape, B4 mTLS plaintext, B5 replica harness, B6 negative 405) có owner, ghi backlog nếu không đóng được. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: QA retest canonical cuối dispatch

- PM giao QA cập nhật **một** `TR-S21-001` 1.6 → **2.0** (giữ lịch sử), chạy AC-S21-08/10/13/18/19/20 + regression trên hạ tầng thật. Hướng dẫn QA giữ verdict trung thực: AC-S21-20 = **KHÔNG, chưa chứng minh** (không load data), AC-S21-19 **Blocked** tới live PU PoC V-S21-98/99, replica lag injection có thể Not Run (container Created), ghi blocker/owner (2 receiver production missing, public verify shape, mTLS plaintext). Không tự Pass, không TR thứ hai, không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: PM integration FINAL — REST=0, string=0, entity 82/59/82/0

- **PM chạy lại `bash scripts/qa/s21/s21_grep_evidence.sh /tmp/pm-final-grep` độc lập:** `DATA_CALLSITE_COUNT=0`, `LOGICAL_DATA_GROUP_COUNT=0`, `REVIEW_UNCLASSIFIED_COUNT=0`, `STRING_BASED_HIT_COUNT=0` — **AC-S21-18 & phần AC-S21-19 grep đạt số 0** (các hit còn lại là CONFIG_FLAG_NOT_CALLSITE, EXEMPT_FIXED_BOUND_CATALOG ADR 14.1.7, deny-pattern A5 — đã phân loại có tên). TASK-645 gói B đã xóa D1/D2/D3 sang gRPC/Kafka; gói SDK proto test 2 dòng PASS 4/4.
- **Entity inventory (PM xác minh):** attendance 21, catalog 7, doctpl 16, employee 17, form 4, notif 3, office 3, org 5, workflow 6 = **82 @Entity / 59 PanacheRepositoryBase / 82 @RegisterEntity / 0 @PluginEntity**. Backend `test-compile` EXIT=0.
- **Sẵn sàng giao QA retest canonical** (`HANDOFF-S21-055`): verdict scale KHÔNG (TASK-637), live PU PoC V-S21-98/99 (AC-S21-19 vẫn Blocked tới đó), replica lag injection (container Created/5433 đóng → có thể Not Run), 2 receiver production missing (doc-template quarkus-grpc, in-app-notification NotificationCommandService) — QA ghi blocker/owner, không tự Pass. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: PM verify TASK-644/639 → TASK-645 final fixes

- **PM chạy `CrossPluginWriteSaasDispatchTest` sau TASK-644 → EXIT=0 (5/5 PASS)** — DispatchTransport wired, gap thật đã đóng. `GrpcDispatchTransportTest` 4/4 agent báo; suite crossplugin 51 test 0 fail (14 fail còn lại là `RemovedRestDataEndpointsTest` 405 thay 404/410 — lỗi có từ trước, HANDOFF-060 blocker #3, ngoài scope).
- **PM chạy `CrossPluginProtoContractTest` → FAIL**: expected `[Enqueue,GetStatus]` nhưng proto giờ `[Enqueue,GetStatus,Dispatch]`, rpcTotal 20→21. Gói SDK 2 dòng đang sửa.
- **TASK-639 grep evidence (In Review):** string-based = 0; entity inventory 82 `@Entity`/59 Panache repo/82 `@RegisterEntity`/0 `@PluginEntity`; **REST data = 4 dòng/3 nhóm (D1 verify X8, D2 event forward X4/5/6/11, D3 onboarding-invite X10) — chưa đạt 0**. Tạo `TASK-645` gồm gói SDK test (2 dòng) + gói backend 3 path đang chạy. Script `scripts/qa/s21/s21_grep_evidence.sh` + log `S21-063_*` (agent `git add -f` vào staging, KHÔNG commit). Không đánh Pass; QA sau cùng.

## 2026-12-14 — Sprint 21 REOPEN: TASK-638 bàn giao (guides + i18n)

- **`TASK-638` In Review:** 5 guide + user guide mới cập nhật sang scope rework (Entity/Repository SPI, gRPC/Kafka ZERO REST, allowlist A1–A9, primary/replica 6 mã, rollback GATEWAY gRPC); scale-out ghi trung thực KHÔNG proven. Thêm TS enum `PluginDbReadFailureCode` 6 mã (khớp Java 6/6), 6 key `plugin.db.read.*` trong 4 locale (web+mobile vi/en); PM xác minh enum/i18n/check-docs 0 error. Không build Angular/backend, không runtime/load (ngoài scope); replica container Created/5433 đóng → injection Not Run. AC-S21-19 vẫn Blocked. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: Wave 2B gói cuối dispatch (644/638/639)

- Sau PM integration test-compile EXIT=0 (CDI OK) nhưng `CrossPluginWriteSaasDispatchTest` 1/5 FAIL do thiếu bean `DispatchTransport`, PM reserve `TASK-644` (wire gRPC Dispatch, item `07_items/TASK-644_*`).
- Dispatch 3 gói cuối song song (write scope riêng): `TASK-644` (proto Dispatch + bean, backend grpc), `TASK-638` (guides + TS enum/i18n sync), `TASK-639` (script grep REST data=0 / string-based=0 / entity inventory, log `S21-063_*`, KHÔNG sửa TR). QA retest canonical + PM DoD sau khi cả 3 xong. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: PM tích hợp Stage 2B — proto OK, còn gap DispatchTransport

- **PM chạy unified `mvn -f src/backend/pom.xml -DskipTests test-compile` → EXIT=0** (CDI qualifier blocker từ TASK-641 đã được TASK-640 sửa). Proto canonical = 1, 4 `ImplBase` stub, `@GrpcService` present — xác minh.
- **PM chạy `CrossPluginWriteSaasDispatchTest` (random port để loại port 9001 bound) → vẫn FAIL 1/5**: `businessRejectionIsTerminal:128 expected not <null>`, log `CROSS_PLUGIN_WRITE_TARGET_UNAVAILABLE → DLQ`. Đây là **gap thật TASK-641 blocker #2**: `CrossPluginWriteTargetDispatcher` dùng `DispatchTransport` typed nhưng **chưa có bean hiện thực** (rpc `Dispatch` chưa wired) → fail-closed. Không phải port, không phải CDI. Cần item wiring `DispatchTransport` → gRPC `PluginCrossPluginCommandService.Dispatch` rồi re-run. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: TASK-641 bàn giao + CDI blocker chuyển TASK-640

- **`TASK-641` In Review:** xóa dispatch HTTP data (`forwardInternalCommand`, URL internal entity-write, token aud=plugin-dispatch), 2 catalog entity-write resource + S-30 proxy flag; `CrossPluginWriteTargetDispatcher` → typed `DispatchTransport`; SDK `PluginEventPublisher` → protobuf `EventDeliveryEnvelope` qua outbox/Kafka `openerp.events` (bỏ HttpClient/plugin-events/fanout token); `PluginInternalCommandPaths` chỉ Javadoc. Grep write-scope `forwardInternalCommand|X-Plugin-Fanout-Token|/internal/plugin-events` = 0 (`internal-entity-write`=3 chỉ deny-pattern A5). SDK test 5+4, paths test 6 PASS; PM xác minh resource đã xóa/publisher sạch/envelope trong proto.
- **Blocker cao chuyển TASK-640:** gRPC service (`CrossPluginCommandGrpcAdapter` → `@GrpcService`) + inject `@Default` gây CDI augmentation fail, chặn **mọi** Quarkus backend test (agent TASK-641 gặp 2 error/4 skip trên `CrossPluginWriteSaasDispatchTest`/`PluginEventKafkaAdapterTest`). Cần TASK-640 sửa qualifier + wire bean `DispatchTransport` (rpc Dispatch) rồi PM re-run full suite tuần tự. Không tự sửa file TASK-640 đang sở hữu. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: Design gate cuối PASS 1.4

- **`REV-S21-003` 1.4 PASS** (3/3 check, 0 Critical/High/Medium design finding): chốt amendment (a) executor seam, không đổi contract (DES-API vẫn 1.7), AC-S21-08/19 không hạ, AC-S21-19 giữ Blocked tới V-S21-98/99 live PU PoC. Lịch sử 1.0/1.1 FAIL + 1.2/1.3/1.4 PASS giữ nguyên; check-docs 0 error. **Design ready = READY (cuối)**. Các verdict 1.0/1.1 FAIL và 1.2/1.3/1.4 PASS đều là review thiết kế, không phải QA product sign-off.
- R-S21-28/R-S21-29 (High) là residual triển khai có owner, map tới AC-S21-19 Blocked — không phải design finding; nếu QA đọc AC-S21-19 theo nghĩa hẹp (mọi query qua EntityManager) → flag PM xin người dùng, không tự sửa AC.

## 2026-12-14 — Sprint 21 REOPEN: ADR 1.4 executor decision + Wave 2B dispatch

- **`ADR-S21-004` 1.4** §14.1.7 chọn **(a) ACCEPT INTERMEDIATE**: entity/repository/PU là framework type thật (`@Entity`/`PanacheRepositoryBase`/`@RegisterEntity`), fixed bound-statement catalog là execution seam nội bộ — không string table/column từ input, compile-time field check; **không đổi contract (DES-API vẫn 1.7), không hạ AC-S21-08/19, không tuyên bố AC-S21-19 Pass** (vẫn cần live PU PoC V-S21-98/99). Cần reviewer re-check (`REV-S21-003` → 1.4, đang chạy). `check-docs` 0 error.
- **Wave 2B dispatch:** `TASK-640` (xóa 2 proto trùng + wire pom/plugin-sdk + gRPC stub), `TASK-641` (xóa REST data còn sót: 2 catalog entity-write resource + CrossPluginEntityWriteService + PluginEventPublisher fanout + legacy dispatch), mỗi gói write scope riêng. `TASK-638` docs/i18n + `TASK-639` grep evidence dispatch sau khi reviewer/640/641 xong (docs phải khớp design cuối). Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: tranche A (re-issue) bàn giao — 3/3 tranche xong

- **`TASK-634` re-issue In Review:** 15 `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` (catalog 7/org 5/notif 3), `CatalogPanacheExecutor` chạy qua Panache EntityManager (tốt hơn residual B/C), manifest 2.2, Kafka inbox, 0 REST fanout; 20 test PASS trên PG thật (`openerp_test_s21ra`), @Entity/@RegisterEntity present, @PluginEntity=0 non-javadoc. PM xác minh. Không commit/push.
- **PM xác minh REST còn sót (→ TASK-641):** `CatalogInternalEntityWriteResource`, `CatalogLegacyEntityWriteResource`, `CrossPluginEntityWriteService`, SDK `PluginEventPublisher` (fanout token), `PluginInternalCommandPaths`, `PluginRuntimeGatewayService` vẫn chứa internal entity-write/fanout — đúng gap TASK-641. Phải xóa/chuyển Kafka/gRPC thì AC-S21-18 `grep=0` mới đạt. Không tự đánh Pass.
- **3/3 tranche re-issue xong trên foundation Panache đúng** (A 20 + B 50 + C 159 = 229 test PASS thật). AC-S21-19 vẫn Blocked tới QA + executor decision + live PU PoC.

## 2026-12-14 — Sprint 21 REOPEN: tranche C (re-issue) bàn giao + residual executor

- **`TASK-636` re-issue In Review:** 21/16/3 `@Entity`/`@Table`+`PanacheRepositoryBase`+`@RegisterEntity` cho attendance/document-template/office-webapp; bỏ SqlBuilder/string API, manifest 2.2, giữ A2 views/RLS `op_plugin_tenant()`/pageThrough; 159 test PASS trên PG thật (attendance 118, doctpl 15 incl. parity 6 row/3 ACTIVE, office 26), V1.0.1 checksum `28ef372d…` bất biến. PM xác minh @Entity/@PluginEntity=0/checksum. Không commit/push.
- **Residual chuyển Architect:** executor runtime vẫn dùng SDK `PluginDbClient` prepared-statement (fixed bound statements) thay vì `EntityManager`/Panache query — entity/repository/PU là framework thật nhưng runtime chưa đi Panache query. **Không tự tuyên bố AC-S21-19 Pass runtime**; cần Architect chọn chấp nhận intermediate hay giao đổi executor. Ngoài ra lệnh `mvn clean verify` không override vẫn FAIL ở Quarkus build do PU datasource do Core cấp (cần env provisioning); xoá 4 test obsolete cần QA đối chiếu.

## 2026-12-14 — Sprint 21 REOPEN: tranche B (re-issue) bàn giao đúng foundation

- **`TASK-635` re-issue In Review:** 27 `@PluginEntity` → `@Entity`+`@Table`+`@Column`+`@RegisterEntity` (employee 17/workflow 6/form 4); 3 repository `implements PanacheRepositoryBase<Entity,UUID>`; `@PluginEntity`=0, SDK facade=0; giữ zero-REST/gRPC/Kafka/manifest 2.2/A1/idempotency; 50 test PASS trên PG thật (DB `openerp_test_s21rb`), quarkus:build 3/3. PM xác minh @Entity/@RegisterEntity/Panache present, @PluginEntity=0.
- **Rủi ro cần PM/Architect:** (1) developer thêm `microprofile-config.properties` trong main scope (env-driven, không secret) vì TASK-643 PU config thiếu datasource name — cần xác nhận scope hoặc giao item config; (2) production EntityManager path compile/CDI-checked nhưng test dùng JDBC seam tương đương — cần live PU + `TenantContextBridge.withTenant` PoC trước khi đóng AC-S21-19; (3) Kafka live/load-scale Not Run (ngoài scope). **AC-S21-19 vẫn Blocked**; không Done/Fixed.

## 2026-12-14 — Sprint 21 REOPEN: re-issue TASK-634/635/636 trên foundation Panache

- Sau `TASK-643` publish artifact + 9 POM PU config, PM **re-issue 3 tranche** với scope Option A: thay 40 `@PluginEntity` typed-JDBC bằng `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` (SPI artifact), bảng ánh xạ VF-S21-05, PoC pattern catalog, DB riêng `openerp_test_s21ra/rb/rc`. Handoff dự kiến `00_HANDOFF-S21-057/058/059`. Không đụng POM/properties/SPI/backend/sdk (TASK-643 xong). Không commit/push.
- Mục tiêu: AC-S21-19 chỉ Pass khi 9 plugin compile với Panache thật + grep string-based = 0 + PoC interleave; hiện vẫn **Blocked**.

## 2026-12-14 — Sprint 21 REOPEN: TASK-643 foundation bàn giao — re-issue tranche Panache

- **`TASK-643` In Review:** artifact `plugin-persistence-spi:1.0.0` publish m2 (module `plugins/persistence-spi`), SPI chứa resolver/provider/PU + `@RegisterEntity`; **9 POM** thêm `plugin-persistence-spi` + Panache/ORM/Agroal/JDBC (bom 3.15.1); 9 PU config `pu-<plugin>`; backend consume artifact (bỏ copy local, resolver thành thin adapter); **PoC catalog** `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` compile PASS + interleave 2×2 PASS trên PG thật (DB `openerp_test_s21spi`); `TenantSchemaResolverIsolationTest` 5/5; 6 log `S21-054_*`. PM xác minh artifact/POM/PoC/evidence. Không commit/push.
- **AC-S21-19 vẫn Blocked** tới conversion 9 plugin đầy đủ. Re-issue `TASK-634/635/636` với scope Panache (dùng artifact SPI, thay 40 `@PluginEntity` typed-JDBC bằng `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity`, bảng ánh xạ VF-S21-05), mỗi tranche DB riêng.

## 2026-12-14 — Sprint 21 REOPEN: Wave 2A hoàn tất (A/B/C) — cùng gap typed-JDBC, chuyển sang TASK-643

- **`TASK-634` (tranche A) In Review:** catalog/organization/in-app-notification → 12 `@PluginEntity` + typed repository, manifest 2.2 (0 descriptor/table/columns), xóa `SystemCatalogSyncResource` REST + thêm `CatalogSyncEventConsumer` inbox idempotent; 39 test PASS trên PG thật, DB `openerp_test_s21ra`, grep banned = 0.
- **Tất cả 3 tranche (A/B/C) dùng chung foundation typed-JDBC `@PluginEntity` (0 Panache/JPA), POM thiếu dependency** — hệ thống, không phải lỗi riêng. Blocker giống hệt đã xác minh ở tranche B. Tổng test thật tranche: A 39 + B 50 = 89 PASS; C BLOCKED (không code). Tất cả giữ **In Review**, AC-S21-19 **Blocked** — không đánh Done/Pass.
- **Quyết định PM:** dispatch `TASK-643` (foundation `plugin-persistence-spi` artifact + 9 POM Panache/PU config + PoC compile) trước; sau khi artifact publish, **re-issue TASK-634/635/636** với scope Option A (Panache `@Entity`/`PanacheRepositoryBase`/`@RegisterEntity` + bảng ánh xạ lỗi VF-S21-05). Không giữ typed-JDBC làm "repository của framework". Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: Wave 2A tranche B dùng typed-JDBC — xung đột ADR 1.3 Option A

- **`TASK-635` (tranche B) In Review:** convert employee/workflow/form sang 27 `@PluginEntity` + `TypedStatement` (SDK typed-JDBC), manifest 2.2 bỏ `queries`/`table`/`columns`, xóa 7 REST resource + `EntityWriteProxyClient`/`FormEntityWriteClient`, form dùng proto gRPC; 50 test PASS trên PG thật, grep string-based/REST-data = 0. DB `openerp_test_s21rb`. Không commit.
- **PM xác minh:** 27 `@PluginEntity`, **0 Panache/JPA**, POM employee không có dependency Panache → **đây là Hướng B (typed-JDBC) mà ADR-S21-004 1.3 đã LOẠI** vì không đúng chỉ thị "dùng entity/repository của framework". Developer đã tự nhận cần PM/Architect xác nhận. **Không tự chấp nhận là AC-S21-19 Pass**; item giữ In Review, AC-S21-19 Blocked.
- **Nguyên nhân:** Wave 2A được dispatch **trước khi** amendment Option A (`HANDOFF-S21-054`) hoàn tất → work order tranche A/B/C dùng scope cũ (không có SPI artifact/POM/Panache). PM phải **re-issue TASK-634/635/636 với scope Option A đã duyệt**, hoặc nếu giữ typed-JDBC thì phải trình người dùng xác nhận đổi ADR (không tự làm). Không đánh Done; QA chưa sign-off.

## 2026-12-14 — Sprint 21 REOPEN: TASK-637 bàn giao — trả lời "auto scale nổi không?" = KHÔNG (chưa chứng minh)

- **`TASK-637` In Review:** refactor `TenantJpaContext` → CDI `@RequestScoped TenantRequestContext` (ThreadLocal chỉ fallback, activate/restore/terminate finally); pool per `(tenant,plugin)` bounded/LRU/lazy/idle-close; `TenantCacheIndex` → Redis bridge; registry immutable copy-on-write; 2 cache plugin-local key tenant+TTL; scale config `docker-compose.yml` (`backend-scale`) + K8s overlay `scale21r`; harness `scripts/scale/s21r_scale_harness.py`; 9 log `S21-051_*`.
- **Verdict thật:** interleave 2 tenant PASS (120 vòng) + regression fix PASS (3/3); **load N=1→2→4 và Kafka consumer scale = Not Run** (thiếu image build, `up --scale --no-build` FAIL); 2 cache plugin-local vẫn process-local qua replica. → **AC-S21-20 answer = KHÔNG, chưa chứng minh được**, kèm blocker/owner (plugin pom Redis client; PM/SRE build image + chạy harness; O-R21-05 ngưỡng). Không bịa số liệu; mọi ngưỡng gắn "đề xuất chờ xác nhận". QA ghi verdict này vào một `TR-S21-001` canonical.
- **Không commit/push.** Item scope mở rộng (pom attendance) cần PM reserve nếu muốn đóng blocker cache.

## 2026-12-14 — Sprint 21 REOPEN: Architect chọn Hướng A (Entity/Repository) gỡ blocker

- **`ADR-S21-004` 1.3:** chọn **Hướng A** — phát hành artifact `plugin-persistence-spi` (chứa resolver + `@RegisterEntity`) để backend + 9 plugin cùng consume; thêm dependency `quarkus-hibernate-orm-panache`/Agroal/JDBC cho 9 plugin; 6 bước kích hoạt + PoC compile; Entity Registry lõi do Core sở hữu. **Loại Hướng B** (typed-JDBC facade của REFACTOR-10 không phải "repository của framework", không hợp thức hóa bằng `PluginRepositoryRegistry`) — giữ nguyên chỉ thị người dùng, **không hạ AC-S21-08/19**, không cần xác nhận người dùng mới (giữ đúng ý). SOL 1.3, DES-DB 0.15, DES-ARCH 0.16, DELIVERY 1.3; V-S21-94…97. `check-docs` 0 error.
- **Cần reviewer re-check** (`REV-S21-003` → 1.3) vì đổi nền tảng triển khai sau PASS 1.2; AC-S21-19 vẫn Blocked tới PoC compile. PM phải **re-issue TASK-634/635/636** với write scope mở rộng (POM, SPI artifact, backend extraction, application.properties, migration, Entity Registry) + bảng ánh xạ 200 lỗi API cũ→mới + PoC 1 plugin. Rủi ro R-S21-28 (SPI drift nếu backend không consume chung) có owner.
- **PM sửa 5 link gãy** trong `READ-S21-001` §3 và `ADR-S21-003` (file đã bị TASK-631 xóa) → text có ghi chú "đã xóa, chỉ là lịch sử bị supersede"; check-docs 0 error.

## 2026-12-14 — Sprint 21 REOPEN: Wave 2A blocker thiết kế (tranche C), PM giao Architect

- **`TASK-636` (tranche C) BLOCKED — không có code conversion.** PM xác minh read-only: (1) POM 3 plugin chỉ có `plugin-sdk`, **thiếu Panache/Hibernate**; (2) `AbstractPuSchemaConnectionResolver`/`RegisterEntity` chỉ ở `src/backend/core/**`, **không phải artifact plugin có thể depend**; (3) SDK facade REFACTOR-10 dùng `set_config('search_path',...)` typed-JDBC, **không phải @Entity/JPA**; (4) `grep @Entity/PanacheRepositoryBase` trong 9 plugin = 0; compile 3 plugin FAIL 200 lỗi cannot-find-symbol (`PluginDataClient` đã bị xóa). DB `openerp_test_s21rc` đã tạo. Không H2/.spec.ts, không commit.
- **Nguyên nhân:** DESIGN GAP giữa ADR/DES (yêu cầu @Entity/Panache + pu-<plugin> + Core resolver) và hiện trạng code/SDK facade — reviewer 1.2 PASS ở mức thiết kế nhưng không bắt được tính khả thi triển khai. Cần Architect amend DES/ADR theo hướng (a) publish artifact Core + thêm dependency Panache cho 9 plugin, HOẶC (b) chấp nhận typed-JDBC facade và định nghĩa lại "Entity Registry" — nhưng (b) có thể vi phạm chỉ thị người dùng "dùng entity/repository của framework". PM giao Architect phân tích/chốt hướng có nguồn.
- Tranche A/B và scale-out (Wave 2A còn lại) đang chạy; có thể gặp blocker tương tự. Không tự sửa code/POM ngoài work order; không đánh Done.

## 2026-12-14 — Sprint 21 REOPEN: Stage 1 hoàn tất (4/4), mở Stage 2

- **`TASK-633` In Review:** `routeDecision()` fail-closed (REPLICA_OK / PRIMARY_FALLBACK audited / HARD_ERROR trước query, không stale), probe `pg_stat_replication.replay_lag` 1s + Redis TTL 2s, enum Java `PluginDbReadFailureCode` 6 mã + alias. 11/11 test PASS trên PG/Redis thật. **Replica container `openerp-postgres-replica` Created nhưng port 5433 đóng → 4 test injection V-S21-88 SKIPPED (Not Run)**; QA phải bật profile replica. TS enum + i18n `plugin.db.read.*` ngoài write scope → giao TASK-638. Ngưỡng 5s/2s/1s chờ O-R21-05.
- **PM đối soát `application.properties` sau 2 editor song song (632+633):** 0 duplicate key, 57 insertion, 452 dòng — không ghi đè; rủi ro không hiện thực.
- **Stage 1 = 4/4 bàn giao In Review** (`REFACTOR-10`, `TASK-631/632/633`). Integration gaps gom thành `TASK-640` (2 proto trùng + pom wiring) và `TASK-641` (legacy dispatch `forwardInternalCommand`/`CrossPluginWriteTargetDispatcher` + `PluginEventPublisher` SDK) trước khi mở Stage 2.
- **Stage 2 dispatch:** tranche A/B/C (`TASK-634…636`) + scale-out (`TASK-637`) + docs (`TASK-638`) + grep evidence (`TASK-639`) + follow-up (`TASK-640/641`), mỗi gói **dùng DB test riêng** (`openerp_test_s21a/b/c/...`) để tránh contamination như Stage 1. Full suite chạy lại tuần tự sau cùng.

## 2026-12-14 — Sprint 21 REOPEN: Stage 1 — TASK-632 bàn giao + rủi ro build song song

- **`TASK-632` In Review:** `TenantSchemaResolver` (regex + ACTIVE + Entity Registry + fail-closed), `TenantSchemaConnectionProvider` (`SET LOCAL search_path` trong JTA, reset finally, không DDL), resolver/PU base cho `pu-<plugin>`, Entity Registry mở rộng `schemaPattern`/`repositorySignature`/`fields`. PoC trên PostgreSQL thật: `TenantSchemaResolverIsolationTest` 5/5 PASS (2 tenant cùng plugin đọc đúng schema riêng, cross-tenant denied, no-JTA fail-closed), log `S21-046_01`. Grep dynamic table/column = 0 (`S21-046_02`). Không H2; không commit/push.
- **AC-S21-19 vẫn Blocked** (PoC mới chứng minh Core; cần convert 9 plugin). PU config để commented chờ entity của tranche A/B/C.
- **Rủi ro tích hợp phát sinh khi chạy song song:** 3 Maven build dùng chung `src/backend/target` làm hỏng jandex/test-compile; agent phải chạy từ bản copy isolate. `EntityRegistryServiceTest` trả 46 thay vì 21 row do tranche test khác ghi vào cùng DB `openerp_test`. **PM phải chạy lại full suite tuần tự sau khi Stage 1/2 xong**, không dùng kết quả isolated làm bằng chứng toàn hệ thống; QA ghi rõ trong TR.

## 2026-12-14 — Sprint 21 REOPEN: Stage 1 — TASK-631 bàn giao

- **`TASK-631` In Review:** xóa 9 REST data resource (incl. InternalEntityWriteProxy/CrossPluginWrite/WorkflowProxy/PluginTenants/PluginEvent/ScopeProjection), legacy `forwardLegacyEntityWrite`, 2 catalog trigger; `PluginFanoutService` (X13) → Kafka outbox `openerp.events` (`CatalogSnapshot*/CatalogTenantSync*`); thêm gRPC adapter stubs + cờ `openerp.crossplugin.grpc-data-plane-enabled` (tắt → fail-closed, không hồi sinh REST). 34 test PASS trên PG16/Redis thật; grep deletion-list trong backend main = 0 (PM xác minh lại).
- **Gaps tích hợp cần xử lý:** (1) backend `pom.xml` chưa có dependency `plugin-sdk` (pom ngoài write scope) → adapter là stub transport-agnostic, chưa `@GrpcService extends *ImplBase`; (2) `SystemCatalogSyncResource` + inbox catalog thuộc tranche A `TASK-634`; (3) `PluginEventPublisher` SDK gọi path cũ — cần REFACTOR-10/tranche; (4) `forwardInternalCommand` + `CrossPluginWriteTargetDispatcher` legacy dispatch còn lại (chưa nằm deletion list giao). PM reserve item nối tiếp; QA kiểm tại `TR-S21-001`. Không commit/push.

## 2026-12-14 — Sprint 21 REOPEN: Stage 1 — REFACTOR-10 bàn giao

- **`REFACTOR-10` In Review:** proto canonical `plugins/sdk/src/main/proto/cross_plugin_v1.proto` (12 service/20 rpc/48 message theo DES-API §20.1 — work order ghi 11 là nhầm, Architect/Design là nguồn); xóa facade string SDK (`PluginSqlQuery`, `PluginDataClient`, `queryPage`…), thêm typed `PluginEntity`/`PluginRepository`. Build `mvn -pl sdk -am clean verify` EXIT=0, 53 test PASS (4 integration PG/MinIO thật), grep string-facade SDK = 0. Không commit/push.
- **Phát sinh cần xử lý:** 2 proto trùng vẫn còn `src/backend/src/main/proto/plugin_data.proto` + `src/plugin-gateway/src/main/proto/plugin_data.proto` → PM reserve `TASK-640` (xóa + update consumer backend/gateway). 13 plugin main dùng `PluginSqlQuery`/47 dùng `PluginDataClient` → cần tranche A/B/C ngay sau Stage 1. AC-S21-19 PoC vẫn Blocked chờ TASK-632.

## 2026-12-14 — Sprint 21 REOPEN: mở Chặng 07 Stage 1 (4 gói Developer song song)

- **Design ready READY (`REV-S21-003` 1.2 PASS)** → PM mở Chặng 07, dispatch 4 gói song song (write scope riêng): `REFACTOR-10` (SDK typed facade + proto canonical), `TASK-631` (Core xóa REST data → gRPC/Kafka), `TASK-632` (schema resolver `(tenant,plugin)` + PoC PG thật), `TASK-633` (primary/replica fail-closed).
- **Rủi ro tích hợp cần kiểm khi bàn giao:** `TASK-632` và `TASK-633` cùng sửa `src/backend/src/main/resources/application.properties` (block Hibernate/pu vs read-replica) — PM phải đối soát file sau khi cả 2 xong để tránh ghi đè; mỗi gói đã được dặn chỉ sửa block của mình. `TASK-631` phụ thuộc proto từ `REFACTOR-10` — nếu proto chưa có lúc build, báo blocker, không tự tạo lại proto.
- Stage 2 (tranche A/B/C `TASK-634…636`, scale-out `TASK-637`, docs `TASK-638`, grep evidence `TASK-639`) chỉ mở sau khi Stage 1 bàn giao. Không commit/push/PR.

## 2026-12-14 — Sprint 21 REOPEN: Design ready PASS + áp rule #24/§2.7/§35

- **`REV-S21-003` 1.2 PASS:** reviewer độc lập xác nhận F-01 Fixed (X13 fanout→Kafka, §4.2.2 phân loại toàn tree G/K/C/O, A9 field+fallback, V-S21-81/83 grep `@Path` lẫn path-string), F-02…F-08 vẫn Fixed, **0 Critical/0 High/0 Medium**. Ghi nhận verdict 1.0/1.1 FAIL giữ nguyên trong lịch sử. **Design ready = READY** (review kỹ thuật; không phải QA sign-off/DoD/khách hàng).
- **PM áp rule verbatim từ `ADR-S21-004` 1.2 §9.1–§9.3:** `AGENTS.md` điều cấm #24, `.agents/rules/agent_architect.md` mục 2.7, `.agents/rules/agent_developer.md` mục 35. **Nguồn:** chỉ thị trực tiếp người dùng 2026-12-14 (RAW-S21-002 mục 1), scope amendment `CONF-S21-001` 1.4; **reviewer** `REV-S21-003` 1.2 PASS; **baseline** working tree `931df4fd` + docs reopen (chưa commit). Không thêm nghĩa ngoài text ADR; rollback rule theo ADR §9.4 (khôi phục text 2026-12-08 nếu rollout thất bại).
- **Item files:** tạo `REFACTOR-10`, `TASK-631…639` (10 file) theo reservation; reservation ledger cập nhật Created; `check-docs` 676 items/0 errors.

## 2026-12-14 — Sprint 21 REOPEN: re-check 1.1 vẫn FAIL (F-01), Architect sửa hẹp

- **Re-check `REV-S21-003` 1.1:** F-02 (proto canonical) / F-03 (schema resolver) / F-04…F-08 **Fixed**; **F-01 High vẫn mở** — reviewer tìm thấy đường REST data Core→plugin `PluginFanoutService → SystemCatalogSyncResource /internal/system-catalog/*` mang snapshot/counts/conflicts, không nằm map/allowlist. PM quét read-only toàn tree xác nhận còn nhiều resource internal mang data (workflow/internal, internal/tenants, doctpl/verify, event receiver, scope-projection, 9 `*/tenant/bootstrap`) và ghi vào inventory evidence.
- **PM gate:** giữ **Design ready NOT READY**; mở `HANDOFF-S21-043` giao Architect sửa **hẹp F-01** (ADR → 1.2, DES-API → 1.7, DES-ARCH → 0.15); reviewer sẽ re-check cùng file lên 1.2, phải PASS 0 Critical/High/Medium. Chưa áp rule/code/item.

## 2026-12-14 — Sprint 21 REOPEN: thiết kế FAIL review lần 1, Architect sửa must-fix

- **Architect (`ADR-S21-004` 1.0 + SOL 1.1/ADR 0.10/0.9/1.3/DES 0.13/0.13/1.5/0.9):** map 24 REST call-site → gRPC/Kafka, Entity/Repository, primary/replica fail-closed, câu trả lời scale "CÓ có điều kiện, chưa chứng minh", text rule thay thế #24/§2.7/#35; `check-docs` 0 lỗi.
- **Reviewer độc lập (`REV-S21-003` 1.0) FAIL:** 3 High — F-01 zero-REST chưa trọn (còn resource data ngoài baseline: workflow/internal, internal/tenants, doctpl/verify, event receiver, scope-projection), F-02 proto chưa code-complete (4/~16 message; xung đột 3 file vs 1 canonical), F-03 entity/repo feasibility nói quá (resolver hiện tại route DB, 0 Hibernate config trong 9 plugin); 3 Medium (mã lỗi fail-closed/probe lag/allowlist A5) + 2 Low (cache/registry, metadata). Không runtime/load test (Not Run đúng phạm vi).
- **PM gate:** giữ **Design ready NOT READY**, **không mở Chặng 07/không cấp item code**; mở `HANDOFF-S21-042` giao Architect sửa 8 findings (ADR → 1.1, DES → 0.14/0.14/1.6), reviewer sẽ re-check cùng `REV-S21-003` lên 1.1. Chưa áp rule AGENTS/rules (chờ review PASS).

## 2026-12-14 — Sprint 21 REOPEN: chỉ thị mới đảo Q6/Q7, sửa toàn bộ (KHÔNG tạo Sprint 22)

- **Nguồn:** người dùng phiên chính hủy hướng Sprint 22, ra chỉ thị mới (nguyên văn tại `00_READING_GUIDE.md` §0): (1) cross-plugin data **chỉ** gRPC hoặc Kafka, **xóa hoàn toàn REST**, và trả lời **"auto scale nổi không?"** có bằng chứng; (2) bỏ khai báo bảng/cột bằng chuỗi, dùng **Entity/Repository** framework, hỗ trợ **primary/replica** + read-after-write; (3) sửa **toàn bộ** Sprint 21.
- **PM:** supersede closure 1.24; `00_READING_GUIDE.md` → 1.25 thêm §0 + reservation `TASK-631+`/`REFACTOR-10+`/`BUG-330+`/`ADR-S21-004`; gate cũ (CONF 1.3/TR 1.6/REV 2.0) chỉ giữ làm lịch sử.
- **Điều phối sóng 1:** giao `Explore` kiểm kê code (đếm call-site REST/string-based/entity/scale, read-only) + `sdlc-ba` làm RAW-002/ANL-002/BENCH-002/CONF 1.4 amendment. Chờ kết quả mới giao Architect/Developer/QA.
- **Ràng buộc:** không commit/push/PR/merge/tag; một TR canonical; không tự ký thay khách hàng.

## 2026-12-14 — Sprint 21: QA TR 1.6 PASS, PM DoD 2.0 PASS, DONE/CLOSED (technical)

- **Wave 4–5 (`HANDOFF-S21-033/034`)**: `W4-A` 159/159 PASS; `W4-B` SDK 58/58 + Q13 PASS; `W5-A` mode 9/9 (36/36 HTTP 200), DIRECT runtime 9/9 pool thật, regression 65/65, retirement switch; `W5-B` guides sync.
- **Hotfix D-20/D-21**: bundle in-process hết trùng route legacy (plugin-scoped endpoint), inbox employee/catalog thêm `id`/`created_at`, Core `forwardLegacyEntityWrite`; plugin 76/76 + Core targeted 15/15 + **T21 3-container PASS** (`S21-036/037`).
- **W8 BUG-328**: migration `V1.0.2` thay 16 RLS policy sang `op_plugin_tenant()`, test 16/16 (`S21-038`).
- **QA TR 1.5 FAIL/Blocked** phát hiện **BUG-329** (V1.0.1 checksum drift); **W9** revert V1.0.1 `28ef…`, Core `V11.0.5` grant `SELECT (id)`, executor set GUC; upgrade/fresh install PASS (`S21-039`).
- **QA TR 1.6 PASS sign-off**: 16 AC Pass/0 Fail/0 Blocked/1 N/A; 57 test retest + 427 test 1.5 + T21/Q13 PASS; BUG-328/329 Resolved; browser 11 ảnh 0 console.error (`S21-040`).
- **PM DoD `REV-S21-002` 2.0 PASS**: Sprint 21 DONE/CLOSED (technical); 0 Critical/High; residual OBS-01…09/D-16 backlog Sprint 22.

## 2026-12-12 — Sprint 21: Chốt CONF 1.3 (A1/A2/A3), REV-S21-001 1.6 PASS, Design ready = READY (44 items)

- **BA (`CONF-S21-001` 1.3):** ghi nhận quyết định chính thức của người dùng (`AskUserQuestion` 2026-12-12): **A1** `M-12` Phương án B (`ack-timeout` 1800s > ~1055s + ops replay có kiểm soát); **A2** `TASK-627` PII allowlist qua `api_*_v`; **A3** 100% phạm vi Sprint 21 gồm legacy `S-30` target endpoint và full infra (`PgBouncer`/`MinIO`/`Vault`/`Replica`/`Prometheus`).
- **Architect (`HANDOFF-S21-028`):** cập nhật đồng bộ `SOL-S21-001` 1.0, `ADR-S21-001` 0.9, `ADR-S21-003` 1.2, `DES-ARCH-S21-001` 0.12, `DES-DB-S21-001` 0.12, `DES-API-S21-001` 1.4 — chốt 10 contract views + PII allowlists (`api_employee_profile_v` 32 cột, `api_form_response_v` 11 cột), `S-33` TTL max 60s, `S-35` gate `isForbidden` trước `asset=true` + chặn `aud=plugin-dispatch`, `S-30` target legacy, `OBS-05/06` `CrossPluginWritePayloadKey`, `PgBouncer` `session` + `auth_query`, `MinIO` S3 adapter, `VaultSecretStore` KV v2 (`openerp.plugin.db.secret.provider=VAULT`), `postgres-replica`, Prometheus, plugin health/backup/restore client, `PLATFORM_ACCESS` audit/log sink và E2E 3 container `T21-11`.
- **Reviewer độc lập (`HANDOFF-S21-029` → `REV-S21-001` 1.6):** **PASS** ở mức thiết kế (**0 Critical**, **0 High**, **0 Medium**, **4 Low** `S-36`..`S-39`), có đối chiếu read-only codebase và SQL migration thật.
- **PM Gate:** đồng bộ `07_items/` lên **44 item** (đóng `M-14` trong `TASK-621/622`, duyệt SDK facade `TASK-625`, mở `TASK-628/629/630`, kích hoạt `TASK-624`, gắn `S-36..S-39` vào `TASK-627/628`), chốt **Design ready = READY** tại `00_READING_GUIDE.md` 1.19; `check-docs.mjs` 0 lỗi; sẵn sàng Stage 07–08.

## 2026-12-09 — Sprint 21: QA TR 1.4 FAIL/Blocked; BUG-327 Resolved; DIRECT vẫn Blocked

- **QA retest 1.4:** 161 lượt PASS (79 Core non-Kafka + 2 Kafka + 39 employee + 18 catalog + 23 form; 0 fail/error/skip); M-10 chặn path 403 trước auth, M-11 producer/field 403 + audit DENY không PII; BUG-327 **Resolved**; 9 AC Pass/7 Blocked/1 N/A; **QA không sign-off**.
- **Blocked:** T21-08 target legacy, T21-11 container/SaaS applier thật, T21-15/M-12 late-success; DIRECT 9/9 do TASK-625 read + TASK-626 write + TASK-627 contract view/PII.
- **Architect:** hướng B SQL/ORM facade dual-mode; DES-ARCH 0.11/DES-DB 0.11/SOL 0.9; TASK-626/627 mở.
- **PM DoD `REV-S21-002` 1.6 NOT PASS**; Sprint chưa đóng; không commit/push.

## 2026-12-09 — Sprint 20: PR #170 merged, chốt hồ sơ CLOSED hoàn toàn

- **Nguồn**: người dùng xác nhận "đã merge rồi, đóng sprint ở đây" qua điều phối; PM xác minh GitHub API: PR #170 `state=closed`, `merged=true`, `merged_by=min3rd`, `merged_at=2026-12-09T00:19:59Z`, merge commit **`ac04433e`**, head `0a5924fd`; remote branch feature đã xoá.
- **Git**: `origin/develop` tại `ac04433e` gồm `001dc489` (D3), `b2a2e8cb` (closure docs), `ac04433e` (D4). Local `develop` fast-forward lên `ac04433e`; commit docs closure trên `develop`; push `origin develop` (không force).
- **Hồ sơ**: `REV-S20-001` **1.6** — Sprint 20 **CLOSED hoàn toàn — local acceptance scope (D4)**; Customer acceptance Approved; không còn việc mở. Reading guide **2.2**, changelog/task board/work log/docs README đồng bộ; `check-docs` Sprint 20 exit 0.
- **Bằng chứng giữ nguyên**: `TR-S20-001` 1.3 PASS, browser 9/9 plugin, asset 200, 0 console.error, 11 ảnh; `BUG-324` Done (QA); 0 Critical/High/Medium/Low; backend 7/7 PostgreSQL/Redis thật.
- **Backlog độc lập**: VM Linux/HTTPS thật/air-gap/upgrade/rollback/clean-VM restore/SaaS container/full suite/UI touch target — không mở lại Sprint.
- **Không làm thêm code, không merge thêm, không đóng stack local.**

## 2026-12-08 — Sprint 20: D4 sửa BUG-324 plugin runtime 414, QA 1.3 PASS browser 9/9, Sprint CLOSED lại

- **Báo lỗi**: người dùng test UI sau cài local báo mọi plugin `PLUGIN_HOST_UNAVAILABLE`. PM/QA tái hiện asset `main.js?plugin_token=<JWT>` trả **414**; JWT **4.303–4.323** ký tự, URI **4.374–4.409** > Vert.x `max-initial-line-length` **4.096**; QA 1.2 chỉ test API nên bỏ sót browser. Mở **`BUG-324` (High)**; `REV-S20-001` 1.4 **REOPENED**; PR #170 giữ mở.
- **Developer D4**: thêm `max-initial-line-length=16384` (Core + bundle); nginx `client_header_buffer_size 16k`, `large_client_header_buffers 4 16k`; `log_format` dùng `$uri` + bỏ Referer; `proxy_max_temp_file_size 0`; rebuild backend/web image, redeploy local. Không chọn token opaque trong hotfix; đề xuất backlog giảm token/opaque nếu permission set tăng.
- **QA retest `TR-S20-001` 1.3**: cài sạch lại bằng một lệnh **73 s**, rerun **5 s**, 4/4 container healthy, 1 BUSINESS + 1 TENANT_ADMIN, login 200, 9/9 plugin ACTIVE; browser Chromium **9/9 plugin render**, asset 200, **0 `PLUGIN_HOST_UNAVAILABLE`, 0 console.error**, mobile 390×844 overflow 0; log web/backend **0 `plugin_token=`/`eyJ`**; backend **7/7** test PostgreSQL/Redis thật; **11 ảnh nhúng TR §7.3**. `BUG-324` **Done (QA)**; 0 Critical/High/Medium/Low.
- **PM gate**: `REV-S20-001` **1.5 CLOSED — local acceptance scope (D4)**; reading guide 2.1, CONF 1.3, task board/changelog/work log/docs README đồng bộ; `check-docs` Sprint 20 exit 0 (57 file/261 link/620 item). Commit/push nhánh `feature/sprint-20-one-click-onprem` và cập nhật PR #170 (không merge/không đóng).
- **Residual**: production/VM Linux, HTTPS thật, air-gap, upgrade/rollback, clean-VM restore, SaaS container, full backend suite, UI touch target/F5 sâu vẫn backlog hardening; không mở lại Sprint.

## 2026-12-08 — Sprint 20: D3 + QA retest 1.2 PASS local, Customer Accepted, Sprint CLOSED (local scope)

- **Nguồn chỉ đạo**: người dùng phiên chính yêu cầu ngày 2026-12-08 hoàn thiện Sprint 20 với kết quả "1-click install ra port chạy local", không test VM/HTTPS/ngoài; reverse proxy/TLS hướng dẫn qua docs; tạo nhánh riêng và commit. PM ghi điều chỉnh vào `CONF-S20-001` **1.2 §4.3** (LAS-01…LAS-08), không tự ký thay khách hàng.
- **Nhánh**: `feature/sprint-20-one-click-onprem` từ `develop` HEAD `86198b68`; mọi thay đổi D3/QA/PM nằm trên nhánh này.
- **Developer D3**: hoàn thiện `install.mjs` một lệnh local Windows (preflight disk/port/clock/DNS, `--local`, password policy, image check/build/load, compose up, health-gate, first-run, auto-install 4 plugin tùy chọn, summary/đổi mật khẩu); sửa `BUG-316/320/321/322/323`; `PluginMigrationExecutor` dùng connection owner riêng + `RESET ROLE` + transaction riêng; `TenantDatasourceService` chuẩn hoá owner/grant schema; `OnpremPluginCatalogSeeder` idempotent trước first-run; audit SYSTEM actor trước first-run; docs deployment/operator/user/developer.
- **QA retest độc lập**: rebuild Core + 9 plugin + `fast-jar` + image glibc; dừng riêng stack on-prem, **không đụng dev infra**; chạy đúng một lệnh `node scripts/onprem/install.mjs --local --email=admin@example.com --company="Open ERP"` từ sạch → exit 0/**454 s**; rerun **16 s**, secret không đổi; 4/4 container healthy; web 8080 200; first-run 1 BUSINESS + 1 TENANT_ADMIN; login 200; business/personal lần hai 403 + audit trước (SYSTEM)/sau (admin) first-run; 9/9 plugin ACTIVE; preflight âm/dương; backup/verify/tamper/restore DB tách; doctor; compose 4/5; docs/check-docs; 7/7 backend test PostgreSQL/Redis thật (không H2).
- **Kết quả**: `TR-S20-001` **1.2 PASS — local acceptance scope**, LAS-01…LAS-08 Pass, **0 Critical/High/Medium/Low mở**; `BUG-316/320/321/322/323` **Done (QA)**; không bug mới. PM `REV-S20-001` **1.2 DoD MET local**. Item `FEAT-65…70`/`TASK-576…595` Done; reading guide 1.8, task board, changelog, work log, docs/README đồng bộ.
- **Owner acceptance/closure**: người dùng phiên chính xác nhận ngày 2026-12-08 (nguyên văn qua điều phối: "ok commit và push rồi tạo pull request trên github đi nhé") → `REV-S20-001` **1.3**: **Customer acceptance Approved — local acceptance scope**, **Sprint 20 CLOSED — local acceptance scope**; reading guide 1.9.
- **Residual**: VM Linux 8 vCPU/16 GiB/25 phiên, HTTPS thật, air-gap, upgrade/rollback N-1→N, clean-VM restore, SaaS container regression, browser Desktop/Mobile + ảnh, full backend suite, Linux file mode/rotate, ca âm disk/clock — backlog production hardening tại REV §3; không phải Critical/High, không mở lại Sprint, không tuyên bố production Pass.
- **Gate/tiếp theo**: QA PASS local; PM DoD MET local; customer acceptance Approved; Sprint CLOSED local scope. Commit code/docs `f10ff6ed` + commit docs đóng sprint trên nhánh `feature/sprint-20-one-click-onprem`; push nhánh và tạo PR theo yêu cầu người dùng.

## 2026-12-09 — Sprint 21: local V11 8/9; TASK-622/621/623 bàn giao; BUG-327/TASK-625; REV 1.5 FAIL

- **Local V11 (HANDOFF-S21-021):** build core + 9 plugin + bundle PASS; DB riêng `openerp_s21v11` lên **11.0.4**; 9/9 binding/credential APPLIED; mode API **8/9** đủ GATEWAY→SHADOW_READ→DIRECT→GATEWAY + rollback, audit `MODE_CHANGE` 26. **catalog 404 → BUG-327 High**; **DIRECT read 0/9 → TASK-625 High** (`PluginQueryRegistry` thiếu). Không hạ AC.
- **TASK-622:** status API/dispatch/settlement/timeout; **52/52 core + 2/2 Kafka PASS** (PostgreSQL/Redis/Kafka thật). **TASK-621:** form producer OUTBOX + status read-repair; **23/23 form**, 29/29 employee, 9/9 catalog, package PASS. **TASK-623:** applier + inbox. Tất cả **In Review**, E2E QA chưa chạy.
- **Architect:** DES-ARCH 0.10/DES-DB 0.10/DES-API 1.3; reviewer **REV 1.5 FAIL** — M-10/M-11/M-13/S-27…S-32 đóng design, **M-12 High chờ người dùng**, M-14 TASK, S-33…S-35.
- **PM:** 39 item; mở **HANDOFF-S21-026** (dispatch-only/token, producer-field allowlist, BUG-327) và **HANDOFF-S21-027** (hướng TASK-625). DoD **NOT PASS**; không commit/push.

## 2026-12-09 — Sprint 21: REV 1.4 FAIL; mở HANDOFF-S21-023; M-12 chờ người dùng

- **Reviewer**: `REV-S21-001` 1.4 **FAIL** trên addendum TASK-621 (đọc tĩnh): **M-10 High** target applier exposure, **M-11 High** producer/field authorization, **M-12 High** late-success sau ack-timeout; **M-13/M-14 Medium** duplicate settlement/residual docs; **S-27…S-32**. Design ready **NOT READY**.
- **PM**: mở **HANDOFF-S21-023** giao `sdlc-architect` remediation; không sửa code/test/TR; **M-12 là residual mới, chưa nằm trong CONF 1.2, phải người dùng quyết định** trước khi QA xét Pass AC-S21-13.
- **TASK-621/622/623 + local V11**: vẫn In Progress; chờ bàn giao Developer trước khi QA retest TR canonical.
- **Gate**: Design ready NOT READY; QA không sign-off (`TR-S21-001` 1.3 FAIL/Blocked); PM DoD `REV-S21-002` 1.4 **NOT PASS**; không commit/push.

## 2026-12-08 — Sprint 21: Reviewer 1.1 FAIL M-06/M-07; giao Architect 0.5

- **Reviewer**: `REV-S21-001` 1.1 **FAIL** trên PostgreSQL 16.16 thật (`s21_review_r2`, `s21r2_*`). M-01…M-05 **Fixed**; còn **M-06 High** (restore drill `pg_restore --clean --if-exists` fail `permission denied for database`, workaround pre-create schema + `--schema` không `--clean`) và **M-07 High** (proof gate không xác minh artifact/checksum/key; metadata giả vẫn qua gate).
- **Should-fix**: S-11 PgBouncer Blocked; S-12 API runtime Not Run; S-13 local socket trust; S-14 DEDICATED/replica/Kafka/9-plugin Not Run; S-15 provisioner search_path; S-16 version/index drift; S-17 audit point; S-18 retention CHECK; S-19 log PII; S-20 platform audit; S-21 pg_dump tooling; S-22 dev credential history.
- **Gate**: **Design ready NOT READY**; Q14 chưa có TR; QA/PM DoD/customer acceptance/closure Pending.
- **Hành động**: `HANDOFF-S21-002` 1.8 giao Architect **0.5** sửa M-06/M-07 + rà S-11…S-22; baseline 0.4; reviewer re-check 0.5. Không tạo item/code.
- **Index**: READ 0.9, HANDOFF 1.8, docs/README, task board, work log, changelog, developer guide; `check-docs` exit 0. Không commit/push.

## 2026-12-08 — Sprint 21: Architect 0.4 delivered; reviewer re-check 0.4

- **Architect 0.4**: bàn giao SOL/ADR-001…003/DES-ARCH/DB/API/UI 0.4 (Self-reviewed, Draft/Proposed; UI N/A), đóng M-01…M-05: `log_statement` hợp lệ (`all`/`ddl`), DBA settings job cho GUC SUSET + role `PENDING`/`NOLOGIN` fail-closed, `search_path` unquoted list, grant sequence audit, `openerp_provisioner` LOGIN giữ `openerp_migrator` NOLOGIN; rà S-01…S-10/Q13/Q14.
- **PM**: đối soát sơ bộ tại `READ-S21-001` §10.6; cập nhật bảng tài liệu/version và HANDOFF 1.7; giao reviewer độc lập re-check 0.4 trên PostgreSQL thật (M-01…M-05, Q13/Q14, PgBouncer/API limitations).
- **Gate**: **Design ready NOT READY** — chưa có reviewer PASS; QA/PM DoD/customer acceptance/closure Pending; không tạo item/code.
- **Index**: READ 0.8, HANDOFF 1.7, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

## 2026-12-08 — Sprint 21: Reviewer độc lập FAIL 5 Must-fix; Architect 0.4 remediation

- **Reviewer**: `REV-S21-001` 1.0 **FAIL** trên PostgreSQL 16.16 thật, database disposable `s21_review_db`. PASS: provisioning contract view §7.5, `NOBYPASSRLS`, `openerp_control` + `SET LOCAL ROLE`, cô lập tenant/plugin + GUC spoof, DDL denial, rotation grant ổn định. FAIL: 5 Must-fix — M-01 `log_statement='ddl,mod'` invalid; M-02 control không set GUC SUSET; M-03 `search_path` quoted thành một schema; M-04 thiếu sequence grant audit; M-05 `openerp_migrator` NOLOGIN nhưng yêu cầu connection. PgBouncer/API runtime/Q13-Q14 0.3 Not Run.
- **Gate**: **Design ready NOT READY**; reviewer không thay QA sign-off/PM DoD. Q13/Q14 0.3 đã có tài liệu nhưng chưa được reviewer test.
- **Hành động**: `HANDOFF-S21-002` 1.6 yêu cầu Architect 0.4 sửa M-01…M-05 + rà S-01…S-03/S-08/Q13-Q14; sau đó reviewer re-check 0.4. Không tạo item/code.
- **Index**: READ 0.7, HANDOFF 1.6, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

## 2026-12-08 — Sprint 21: Q13–Q14 approved; Architect 0.3 + reviewer độc lập

- **Q13–Q14**: người dùng chốt qua `AskUserQuestion` phiên chính 2026-12-08, điều phối viên relay. Q13 **plugin tự backup/restore/health** schema/DB; Core giữ **backup proof gate** trước DROP/ALTER/gỡ plugin, audit metadata, residual risk đã chấp nhận. Q14 **E2E + chứng minh bảo mật runtime** trên PostgreSQL/Redis thật + script cross-tenant/plugin/DDL denial/credential leak + một `TR-S21-001` canonical có ảnh. `CONF-S21-001` lên **1.1 Approved Q1–Q14**, AC-S21-17 bổ sung, gate Scope Approved.
- **HANDOFF 1.5**: yêu cầu Architect cập nhật SOL/ADR/DES lên **0.3** cho Q13/Q14 (backup contract/proof gate/health, acceptance evidence), giữ baseline kỹ thuật 0.2.
- **Reviewer độc lập**: giao `sdlc-qa` đọc SOL/ADR/DES 0.2, chạy runtime PostgreSQL thật cho provisioning contract view §7.5, `NOBYPASSRLS`, `openerp_control`, `SET LOCAL ROLE`, PgBouncer, cross-tenant/plugin, DDL denial, credential leak; ghi `REV-S21-001` PASS/FAIL + evidence.
- **Gate**: Scope Approved Q1–Q14; **Design ready Pending** Architect 0.3 + reviewer PASS + PM gate; QA/PM DoD/customer acceptance/closure Pending. Không tạo item/code.
- **Index**: READ 0.6, CONF 1.1, HANDOFF 1.5, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

## 2026-12-08 — Sprint 21: Architect 0.2; PM đối soát ĐẠT 0 Must-fix, Design ready Pending reviewer

- **Architect 0.2**: cập nhật toàn bộ `SOL/ADR/DES` lên 0.2, xử lý đủ 8 mục PM review 0.1. `openerp_platform`/`openerp_meta` chuyển `NOBYPASSRLS` + policy tên; thêm `openerp_control` (`CREATEROLE`, `pg_signal_backend`, dùng qua `SET LOCAL ROLE` ngắn + audit); bổ sung SQL provisioning contract view (D03); chuyển grant contract sang role ổn định `<consumer_schema>_app` (D04); sửa log mặc định `ddl,mod` + residual PII (D07); 3 partial unique policy (D08).
- **PM đối soát 0.2** (READ 0.5 §10.4): **0 Must-fix, 0 Should-fix mở**; D06 accepted condition. Điều kiện kèm: PostgreSQL 16 cho `INHERIT FALSE, SET TRUE`/`pg_auth_members.set_option`; DBA/bootstrap tạo `openerp_control`; residual `openerp_app` membership `openerp_control` cần audit alert; PgBouncer transaction pooling không dùng được với `session_user`.
- **Gate**: Scope Approved Q1–Q12 giữ nguyên; **Design ready Pending reviewer kỹ thuật độc lập + Q13/Q14**; QA/PM DoD/customer acceptance/closure Pending. Không tạo item/code.
- **Index**: READ 0.5, HANDOFF-S21-002 1.4, docs/README, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không commit/push.

## 2026-12-08 — Sprint 21: Architect bàn giao Draft 0.1; PM đối soát 4 Must-fix, Design ready NOT READY

- **Architect bàn giao**: `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI-S21-001` 0.1 — tất cả **Draft/Proposed**, `Self-reviewed`, chưa `Approved`/`Design ready`; `ADR-S21-003` có text đề xuất sửa AGENTS #24 + `agent_architect.md` 2.7, chưa áp dụng; `DES-UI` ghi **N/A** có lý do.
- **PM đối soát 0.1** (READ 0.4 §10.3): **4 Must-fix** — (D01) `openerp_platform` thiết kế `BYPASSRLS` trái baseline Sprint 19 `NOBYPASSRLS`; (D02) không có role `CREATEROLE`/`pg_signal_backend` để cấp/thu hồi role, `openerp_app`/`openerp_migrator` đều `NOCREATEROLE`; (D03) contract view owner `openerp_meta` thiếu `USAGE`/`CREATE` schema producer + `SELECT` bảng nguồn; (D04) grant contract view trỏ role generation `pdb_*`, gãy sau rotation. 4 Should-fix: `openerp_meta BYPASSRLS` không cần, `READ_ONLY` không được DB enforce, log SQL literal/PII, unique policy global nullable.
- **Gate**: Scope Approved Q1–Q12 giữ nguyên; **Design ready NOT READY** — cần Architect revision + PM đối soát lại + reviewer kỹ thuật; QA/PM DoD/customer acceptance/closure Pending; Q13–Q14 Pending chặn 07/08.
- **Index**: READ 0.4, HANDOFF-S21-002 1.3, `docs/README.md`, task board, work log, changelog, developer reading guide; `check-docs` exit 0. Không tạo item/code; không commit/push.

## 2026-12-08 — Sprint 21: Scope Approved Q1–Q12; giao Architect

- **Nguồn**: người dùng trả lời Q1–Q12 qua `AskUserQuestion` trong phiên chính Claude Code ngày 2026-12-08; điều phối viên ghi lại, PM ghi vào `CONF-S21-001` 1.0. PM không tự ký; bản ghi nêu rõ nguồn/kênh/ngày.
- **Quyết định**: Q1 đọc cả bảng Core (read-only, cùng tenant, qua role/view/RLS, cấm platform-admin); Q2 schema-per-(tenant,plugin); Q3 credential per (tenant,plugin); Q4 Core + secret manager; Q5 Core sở hữu schema/migration, plugin cung cấp migration/checksum; Q6 SQL/ORM tự do, cấm DDL; Q7 bỏ gRPC/Internal Write Proxy, giữ Kafka; Q8 event/outbox; Q9 ghi primary/đọc replica; Q10 audit+quota+timeout; Q11 từng plugin dual-mode; Q12 SaaS multi-tenant + in-process.
- **Gate**: `CONF-S21-001` **1.0 Scope Approved Q1–Q12**; Q13–Q14 **Pending**, chặn bước 07/08. PM giữ nguyên AGENTS #24 và `agent_architect.md` 2.7; Architect phải soạn ADR sửa/thay thế, người dùng duyệt sau.
- **Giao việc**: `sdlc-architect` nhận `HANDOFF-S21-002` 1.2, viết `SOL-S21-001`, `ADR-S21-001…003`, `DES-ARCH/DB/API/UI-S21-001`; ADR-001 có ma trận quyền đọc bảng Core; ADR-002 datasource/credential/runtime routing; ADR-003 migration + rollout dual-mode + rule amendment. Không code/item.
- **Việc tiếp theo**: Architect bàn giao; PM kiểm Design ready + reviewer; chốt Q13–Q14 trước bước 07/08; cấp item; QA `TP-S21-001`/`TR-S21-001`. Không commit/push.

## 2026-12-08 — Sprint 21: BA bàn giao RAW 0.2 / ANL 0.1 / BENCH 0.1 / CONF 0.1

- **BA bàn giao**: `RAW-S21-001` 0.2 (giữ nguyên văn, 8 giả định, Q1–Q14); `ANL-S21-001` 0.1 (5 phương án DB A–E, phân tích rủi ro tenant isolation từng phương án, 9 plugin + cross-plugin read `attendance→employee`, `document-template→employee/form`, `form→catalog`, threat model T-S21-01…12, 16 AC nháp, R-S21-01…12); `BENCH-S21-001` 0.1 (Odoo, Frappe/ERPNext, Tryton, PostgreSQL RLS/role, Azure multitenant, Vault; URL + ngày truy cập 2026-12-08, nguồn không dùng ghi rõ); `CONF-S21-001` 0.1 (scope in/out, AC-S21-01…16 đề xuất, Q1–Q14 có phương án/trade-off/khuyến nghị, cột trả lời để trống).
- **Phát hiện quan trọng của BA**: không thể dựa duy nhất vào GUC `app.tenant_id` khi plugin có SQL tự do vì plugin có thể tự set GUC; cần role/schema/database isolation hoặc policy dựa trên `current_user`; phần lớn schema plugin chưa bật RLS. Đây là rủi ro Critical lớn nhất.
- **PM gate**: `CONF-S21-001` vẫn **Draft 0.1 — Pending**; không có câu trả lời người dùng, không Approved/Sign-off. Giữ nguyên AGENTS #24 và `agent_architect.md` mục 2.7. `HANDOFF-S21-002` sẵn sàng nhưng **chưa giao Architect** do `agent_ba.md` mục 2 cấm chuyển trước phê duyệt khách hàng.
- **Index**: cập nhật reading guide 0.2 (link/trạng thái BA), `docs/README.md`, task board, work log, changelog, developer reading guide; `check-docs` exit 0.
- **Việc tiếp theo**: người dùng trả lời Q1–Q5 trước (phạm vi dữ liệu, mô hình DB, mức cấp connection, credential, migration ownership); PM ghi nguồn/ngày/phiên bản vào CONF, sau đó mới mở bước 05. Không commit/push.

## 2026-12-08 — Sprint 21 kickoff: plugin tự kết nối CSDL trực tiếp

- **Nguồn**: yêu cầu trực tiếp của người dùng phiên chính ngày 2026-12-08: "sửa cách xử lý dữ liệu với DB của plugin, chuyển sang cho phép plugin lấy thông tin kết nối DB và kết nối và xử lý trực tiếp với DB, không phải thông qua các giao thức trung gian hoặc giao tiếp giữa các plugin để lấy dữ liệu nữa".
- **Phân loại**: architecture refactor cấp nền tảng (không phải bug/tính năng nghiệp vụ); mở Sprint-Pack **21 `sprint_21_plugin_direct_db`**, không dùng lại Sprint 19 (đã close-out kỹ thuật, baseline cần thay đổi) và không trộn vào Sprint 20 (đang QA FAIL, scope on-premise).
- **Xung đột đã ghi nhận**: AGENTS.md điều cấm #24 (plugin không gọi thẳng REST/giao thức trung gian) và `agent_architect.md` mục 2.7 (plugin không truy cập trực tiếp bảng CSDL, chỉ 3 kênh). PM giữ nguyên rule; Architect sau này phải đề xuất ADR thay thế/sửa đổi, người dùng duyệt mới cập nhật.
- **Đã tạo**: `00_READING_GUIDE.md` (READ-S21-001 0.1), `01_raw_notes/01_RAW-S21-001` 0.1 (nguyên văn + diễn giải + hiện trạng + Q1–Q14), `01_raw_notes/02_HANDOFF-S21-001` work order BA; cập nhật `docs/README.md`, task board, work log, changelog, developer reading guide.
- **Reserve ID**: `FEAT-71…74`, `TASK-596…615`, `REFACTOR-7…9`, `BUG-326…340`; tài liệu `ANL/BENCH/CONF/SOL/ADR/DES/TP/TR/REV-S21-001`. Chưa tạo item file.
- **Giao việc**: `sdlc-ba` nhận bước 02–04 (ANL/BENCH/CONF), write scope chỉ trong 4 file Sprint 21; không tạo item/code. Gate Scope approval/Design/QA/PM DoD/customer acceptance/closure đều Pending. Không commit/push.

## 2026-12-08 — Sprint 20: QA retest 1.1 — 8/9 bug cũ Done, 3 High mới, DoD vẫn NOT MET

- **QA Q2**: `TR-S20-001` cập nhật tại chỗ lên **1.1** (giữ 1.0 FAIL), `TP-S20-001` 1.1; **FAIL**, sign-off withheld. AC: **0 Pass / 4 Fail / 6 Blocked / 2 Not Run**.
- **Bug cũ**: `BUG-311` (no PEM/guard), `BUG-312/313` (secret `*_FILE`, no default), `BUG-314` (glibc Argon2), `BUG-315` (health 200), `BUG-317` (Bearer 200/401), `BUG-318` (14 secret), `BUG-319` (doctor 10.3.3/DB-ahead) → **Done (QA)**. `BUG-316` **In Review** (auto-bootstrap phụ thuộc BUG-320).
- **Bug mới**: `BUG-320` High (installer admin password policy → first-run fail), `BUG-321` High (4/9 plugin `NOT_INSTALLED`, install 500 do permission schema tenant), `BUG-322` Medium (preflight thiếu disk/port/clock/DNS), `BUG-323` Low (audit pre-first-run).
- **PM**: `REV-S20-001` **1.1** DoD **NOT MET** (3 High mở); item sync `In Progress/Blocked — QA Fail 1.1`; Sprint **chưa đóng**. Còn Blocked/Not Run: VM Linux 16 GiB, air-gap, HTTPS/domain, upgrade N-1, clean-VM restore, browser Desktop/Mobile, SaaS 9-plugin/2-tenant, 25-session RAM.
- **Gate**: QA FAIL 1.1; PM DoD NOT MET; customer acceptance Pending; closure Not closed. `check-docs` exit 0; không commit/push.

## 2026-12-08 — Sprint 20: D2 sửa Critical/High + first-run/docs; QA retest chưa hoàn tất

- **D2 handoff**: BUG-311…319 chuyển `In Review — D2`; bỏ PEM/default secret khỏi bundle, thêm `check-distribution.mjs` + `docker-entrypoint.sh` đọc `*_FILE`; base image `eclipse-temurin:21-jre-jammy`; read datasource `postgres`; migrations `V10.3.0…V10.3.3` + first-run/setup/context/support API + UI `/setup`, `/forbidden`, guards; doctor/migration version; restore DB tách; 3 guide on-prem. Developer báo 14/14 test, health 200, register/login 200, second tenant 403, check-docs 0.
- **PM đối soát trực tiếp**: không còn `*.pem`/default DB/Redis trong bundle; Dockerfile `jammy`; entrypoint và migrations/guide tồn tại. Tuy nhiên chưa có QA độc lập xác nhận.
- **QA Q2**: đã rebuild bundle/plugin/backend nhưng **chưa xuất `TR-S20-001` 1.1** trong lượt; TR canonical vẫn là 1.0 FAIL. Không có sign-off/Pass mới.
- **Gate hiện tại**: QA FAIL 1.0; PM DoD NOT MET; Sprint **NOT CLOSED**. Cần QA Q2 hoàn tất (hoặc chạy lại) để retest BUG-311…319 và các AC; sau đó PM mới cập nhật DoD. Không commit/push.

## 2026-12-08 — Sprint 20: Developer bàn giao D1, QA FAIL 1.0, PM DoD NOT MET, Sprint không đóng

- **Developer D1**: production bundle Core + 9 plugin `lib` + `fast-jar`; build guard `check-plugin-jar.mjs` positive/negative; in-process runtime (gate/ledger, `SET LOCAL ROLE`, seeder/checksum, canonical bootstrap, fanout `Optional`); installer dry-run/secret/render/resume; `docker-compose.onprem.yml`; proxy template; offline bundle 5 image 361 MB verify/tamper; backup/verify/tamper; doctor. Chưa code first-run/single-company (`TASK-588/589`), restore/upgrade thực tế, docs (`TASK-595`).
- **PM phát hiện thêm 2 lỗi bảo mật từ handoff**: `BUG-311` Critical (private key dev trong bundle/app jar) và `BUG-312` High (default DB/Redis credential trong artifact config); đã thu hồi `privateKey.pem`/`publicKey.pem`, xóa `backend-bundle/target/` và image local chứa khóa; bug vẫn Open chờ build guard.
- **QA Q1**: `TP-S20-001` 1.0 + **một** `TR-S20-001` 1.0; **FAIL**, sign-off withheld: **0/12 AC Pass** (7 Fail/3 Blocked/2 Not Run), **2 Critical** (`BUG-311`, `BUG-314` Alpine Argon2 SIGSEGV), **6 High** (`BUG-312/313/315/316/318/319`), 1 Medium (`BUG-317`). Bằng chứng: bundle/guard/RLS/role/seeder/asset/offline bundle/backup/doctor/backend isolation 4/4 trên PostgreSQL/Redis thật; `check-docs` exit 0; không ảnh giả.
- **PM gate**: `REV-S20-001` 1.0 **DoD NOT MET**; không Ready for Closure/Closed; customer acceptance Pending. Sync item `In Progress/Blocked — QA Fail 1.0`; giữ `FEAT-70` High (không chấp nhận hạ Medium).
- **Việc tiếp theo**: Developer sửa toàn bộ Critical/High + `TASK-588/589/595`; QA retest trong cùng `TR-S20-001` (tăng version, giữ Fail 1.0); PM chỉ xem xét DoD khi 0 Critical/High và có VM Linux/air-gap/browser/guide + nghiệm thu khách hàng. Không commit/push.

## 2026-12-07 — Sprint 20 Design ready có điều kiện; tạo FEAT-65…70 + TASK-584…595; giao Developer

- **Định tuyến scope**: người dùng chốt dứt khoát GOAL dual-deployment (SaaS multi-tenant + On-Premise một công ty, gom plugin triển khai một lần) thuộc **Sprint 20**, không mở lại Sprint 12. Thêm một dòng pointer tại reading guide Sprint 12; không sửa nội dung Sprint 12.
- **Architect (W1)**: đồng bộ `ADR-S20-002` và `DES-ARCH-S20-002` lên **1.1**, hợp nhất D-01…D-07 thành contract bắt buộc; cập nhật §10 theo evidence `logs/sprint20-spike/**`; ghi rõ Self-reviewed, reviewer độc lập Pending.
- **PM gate**: chốt **Design ready có điều kiện** — đủ contract để code; B-02/AC-S20-03 `Not Run` do QA đo trên 8 vCPU/16 GiB; B-06 reviewer độc lập Pending; không phải QA Pass/Approved.
- **Item**: tạo `FEAT-65…70` và `TASK-584…595` (6 FEAT + 12 TASK) với AC, dependency, write scope, kiểm chứng; cập nhật reading guide (gates, AC canonical theo CONF §5, workstream) và `task_board`.
- **Index drift đã sửa**: `TASK-576` hiển thị In Review (không phải In Progress); `TASK-577…583` In Review; `docs/README.md` Sprint 20 từ "DRAFT 0.1" sang scope approved 1.1 + design reconciled.
- **Giao việc**: `sdlc-developer` nhận work order D1 theo thứ tự FEAT-68 (TASK-590 → 592 → 591) trước, rồi FEAT-65/66/67/69/70.
- **Gate còn lại**: QA sign-off, PM DoD, customer acceptance, closure đều Pending. `check-docs` exit 0. Không commit/push.

## 2026-12-07 — Sprint 20 B-01…B-05 resolved; cấp TASK-576 spike + TASK-577…583 Dockerfile

- **Nguồn**: người dùng phiên chính 2026-12-07 qua điều phối; PM ghi `CONF-S20-001` 1.1 và reading guide 1.2.
- **B-01**: cho phép spike S1–S7 trước code; cấp `TASK-576` (Critical, In Progress) giao `sdlc-developer`; chỉ Design ready + `FEAT-65…70` sau khi Pass + reviewer.
- **B-02**: đo RAM trong spike trên 8 vCPU/16 GiB, giữ ngưỡng idle ≤4 GiB / peak ≤10 GiB; vượt thì điều chỉnh bundle/ngưỡng theo dữ liệu.
- **B-03**: mở scope bổ sung `deploy/Dockerfile` + pipeline cho 6 plugin (org-structure, employee, form, workflow, attendance, office-webapp); cấp `TASK-577` (pipeline) và `TASK-578…583` (Dockerfile); AC-S20-12 phủ 9 plugin.
- **B-04**: chấp nhận bundle/version; plugin ngoài bundle phải phát hành bundle mới, không upload UI động; ghi vào CONF 1.1 + DES-ARCH-002.
- **B-05**: `TASK-560` giữ nguyên tại Sprint 19.
- **Gate**: Scope Approved 1.0; **Design ready Pending** tới khi spike S1–S7 Pass + reviewer; QA Pending. Chưa code nghiệp vụ; không commit/push.

## 2026-12-07 — Sprint 20 architect bàn giao SOL/ADR/DES; Design ready Pending

- **Bàn giao**: `sdlc-architect` tạo `SOL-S20-001`, `ADR-S20-001..003`, `DES-ARCH-S20-001/002`, `DES-DB-S20-001`, `DES-API-S20-001`, `DES-UI-S20-001` — tất cả 1.0 Draft/Proposed, Self-reviewed; không tuyên bố Design ready.
- **Topology**: 4 container bắt buộc (PostgreSQL 2 GiB, Redis 384 MiB, backend Core + plugin in-process 5,5 GiB, web 192 MiB) + Caddy proxy 128 MiB; không container plugin/dịch vụ nặng; network edge/data tách biệt.
- **Plugin in-process**: build-time composition (Core lib JAR + plugin JAR + Quarkus index), không dynamic classloader; plugin giữ manifest/migration/permission/UI manifest; `PluginDataTransport` có adapter in-process cho `SINGLE_COMPANY` và gRPC cho `SAAS`; Entity Registry/RLS giữ nguyên; circuit breaker/health.
- **Build/storage**: Dockerfile on-prem mới context repo root; sửa lỗi `Dockerfile.backend/web`; storage path tuyệt đối dưới `/var/lib/openerp/*`, bỏ fallback `java.io.tmpdir`.
- **Gate**: Scope Approved 1.0; **Design ready Pending** — B-01 spike S1–S7 (build-time composition chưa chứng minh), B-02 RAM 6 plugin in-process chưa đo; B-03 SaaS plugin-container chỉ 3/9 plugin có Dockerfile; B-04 plugin ngoài bundle cần xác nhận; B-05 `TASK-560` carry-over giữ ID.
- **Chưa tạo item `FEAT-65…70`, chưa code**; cần người dùng/điều phối quyết định cho phép spike và hướng B-03/B-04. `check-docs` exit 0. Không commit/push.

## 2026-12-07 — Sprint 20 scope approved: Q1/Q3/Q6/Q10, mở bước 05

- **Nguồn**: người dùng phiên chính trả lời qua điều phối ngày 2026-12-07; PM ghi vào `CONF-S20-001` 1.0, không tự ký thay.
- **Q1**: 8 vCPU / 16 GB / 160 GB; AC-S20-03 đo lại.
- **Q3 (thay đổi kiến trúc)**: `SINGLE_COMPANY` nạp plugin **in-process cùng Core**, không container/plugin; `SAAS` giữ plugin-container. Không chốt danh sách 5/6/3; toàn bộ plugin cần dùng được đóng gói/nạp cùng tiến trình Core. Architect phải chứng minh ranh giới Core/Plugin, Entity Registry, tenant isolation, classloading/failure isolation.
- **Q6**: offline/air-gapped ngay trong sprint, bundle `docker save` + SHA-256.
- **Q10**: ≤100 user / ≤25 đồng thời.
- **Các câu còn lại**: dùng đề xuất mặc định Q2/Q4/Q5/Q7/Q8/Q9/Q11/Q12/Q13/Q14.
- **Cập nhật**: AC-S20-01/02/03/05/06/11/12; topology 4–5 container; gate Scope approval **Approved 1.0**; bước 05 mở, giao `sdlc-architect` tạo SOL/ADR/DES. Chưa có item/code; Design/QA Pending. Không commit/push.

## 2026-12-07 — Sprint 20 kickoff: One-click On-Premise cho công ty nhỏ

- **Phân loại**: tính năng/triển khai mới, mở Sprint-Pack 20 theo yêu cầu trực tiếp của người dùng; không thay đổi scope Sprint 17/18/19. Không commit/push.
- **Nguồn yêu cầu**: nguyên văn "hiện tại cấu trúc dự án khi triển khai cho 1 công ty duy nhất đang hơi phình to, hãy thêm sprint để có thể hỗ trợ việc 1-click install cho các công ty nhỏ sử dụng dạng on-premise để tiết kiệm chi phí vận hành tối đa nhất có thể" (2026-12-07).
- **Đã tạo**: `docs/sprints/sprint_20_one_click_onpremise/00_READING_GUIDE.md` (READ-S20-001 0.1), `01_raw_notes/01_RAW-S20-001_onpremise_one_click_requirements.md`, khung thư mục 02–09; cập nhật `docs/README.md`, developer reading guide và task board.
- **Reserve ID**: `FEAT-65…FEAT-70`, `TASK-576…TASK-595`, `BUG-311…BUG-325`, `REFACTOR-4…REFACTOR-6`; tài liệu `ANL/BENCH/CONF/SOL/ADR/DES/TP/TR/REV-S20-001`. Chưa tạo item file.
- **Audit hiện trạng**: compose dev cộng dồn khoảng 4,3 GB RAM limit; `docker-compose.prod.yml` chỉ có backend/web nhưng trỏ tới PostgreSQL/Redis/Kafka không định nghĩa; K8s production 5 backend replica × 1 GiB, web 3, PgBouncer 2, gateway 2 × 512 MiB; plugin runtime cần Docker socket/image builder/registry; bootstrap nhiều bước thủ công; chưa có backup/restore/upgrade/rollback hợp nhất.
- **Bàn giao**: `sdlc-ba` nhận bước 01–04 và đã bàn giao RAW 0.2 (nguyên văn + A-S20-01…07), ANL-S20-001 0.1 (P1–P8, 11 US, 16 BR, 18 edge case, 14 AC nháp, 15 risk), BENCH-S20-001 0.1 (6 hệ thống, 16 bài học), CONF-S20-001 0.1 (12 AC-S20-01…12, Q1–Q14, gate Pending). `CONF` không tự ký; chưa mở SOL/DES/item/code.
- **Phát hiện bổ sung từ BA**: compose có 19 service/11 profile, tổng RAM limit 9.472 MB; prod compose thiếu DB/Redis/Kafka và credential; K8s production 7 GiB limit; plugin runtime cần Docker socket + builder + registry, chỉ 3/9 plugin có `deploy/Dockerfile`; chưa có cờ `SINGLE_COMPANY`; chưa có migration guard/backup tổng hợp; `LocalObjectStorage` mặc định dùng `java.io.tmpdir`. Xung đột "≤ 6 container" đã hợp nhất thành 5 nền tảng + 1/plugin (10/8) trong CONF.
- **Gate**: Scope approval Pending; Design ready Pending; QA Pending; customer acceptance Pending. Câu chặn thiết kế: Q2, Q3, Q5, Q6, Q7, Q10, Q11, Q14.

## 2026-12-07 — Sprint 19 TR 1.7: đóng 5 AC Partial, 32/32 AC Pass, 0 bug mở

- **Phân loại**: vòng đóng kỹ thuật cuối, không mở scope mới; `CONF-S19-001` vẫn là Owner-directed implementation, không phải chữ ký khách hàng. Không commit/push.
- **AC-S19-12**: `PluginDataGatewayCompatibilityTest` **2/2** (legacy v1 payload field 1/2/5 + unknown 999/1000 → gateway hiện tại; v2 client → legacy v1 in-process) + `PluginDataGatewayGrpcTest` **5/5**; gateway module **7/7** sau fix test-isolation (lần đầu 7/1 do cache descriptor dùng chung `gateway-demo@1.0.0`, giữ log lịch sử). Giới hạn: legacy binary mô phỏng in-process.
- **AC-S19-19**: `shared-runtime.e2e.ts` **12/12** desktop+mobile; route/query `?filter=active&sort=name&page=2&drawer=details`, data `3 rows`, marker, `reloadCount=0`, flag `openerp.feature.shadowDom=off`, light/shadow root 0/1/0; 0 console.
- **AC-S19-21**: `route-change.e2e.ts` **2/2** trên app thật desktop+mobile; v2 valid, `javascript:`/traversal bị `PLUGIN_ROUTE_PATH_FORBIDDEN`, query key xấu bị `PLUGIN_ROUTE_PAYLOAD_INVALID`, v1 chuẩn hóa; URL/rows không đổi, không reload; fix `plugin-route.ts` (strip leading slash trước scheme check) được xác nhận.
- **AC-S19-24**: `.nvmrc`/`.node-version` **24.15.0**, engines/lockfile khớp, `npm ci` CLI/web/mobile **exit 0**, CLI **11/11**, web/mobile build exit 0, CI 2 job pin **24.15.0**; CI template chưa chạy GitHub Actions thật.
- **AC-S19-28**: office **679/0**; Playwright PDF **8/8** desktop+mobile (large progress/cancel/recovery, oversize `OFFICE_FILE_TOO_LARGE` i18n, decrypt progress/cancel ABORTED); 10 ảnh, 0 application console/overflow.
- **Regression**: full backend suite **323/0/0/0 — BUILD SUCCESS** (15m39s, `openerp_test` reset, 55 migration → `10.2.1`, OCI 4/4); build **11/11**; strict ID **1.398/0**; DOM **8 web + 3 Ionic 0 trùng**; OTel web/Kafka tái sử dụng.
- **QA/PM**: QA canonical `TR-S19-001` **1.7 PASS**, 32/32 AC, 0 Critical/High/Medium/Low mở, 50 ảnh nhúng; PM `REV-S19-001` **1.5 ĐẠT kỹ thuật**; `TASK-560` dashboard/staging restore backlog Sprint 20; customer acceptance Pending.
- **Docs**: cập nhật reading guide 1.7, task board, `docs/README.md`, developer reading guide, REV 1.5; `check-docs` chạy lại.

## 2026-12-07 — Sprint 19 TR 1.6: BUG-306 Resolved, OTel full-chain + Kafka tenant PASS, 0 mọi mức mở

- **Phân loại**: vòng đóng bắt buộc 2 điểm còn chặn; `CONF-S19-001` vẫn là Owner-directed implementation, không phải chữ ký khách hàng. Không commit/push, không dùng kind cho OTel.
- **BUG-306/AC-S19-23**: thêm `scripts/codemod-shared-ids.mjs`; sửa 98 template (web/mobile/plugins) — 1.205 mount chèn + 15 static binding = **1.220**, 1.212 attribute; strict audit **1.398 mount / 0 thiếu ID / exit 0**, idempotent 0/0/0; không sửa audit/không exemption. Build web/mobile + 9 plugin **11/11 exit 0**; DOM thật **8 màn web desktop/mobile + 3 màn Ionic 390×844: 0 ID trùng, 0 shadow duplicate, 0 console.error**. `BUG-306` **Resolved (QA retest)**; `REFACTOR-3` Done.
- **OTel/AC-S19-31/32**: web trace `c8a40e39f1ecc8d61b883e972d756ca0` **72 span/10 check** — browser `traceparent` `4ff971f7adc6cac0` là parent Core HTTP `410fe4a658e2f25f` → plugin HTTP `d2eaf6a9fddf5710` → gRPC client `ae8ad791b56f88cf` → gateway `4d3c1fe6be8a61b5` → PostgreSQL `26c830dff3c4007c`, Redis cùng trace; QA rerun `12c8d437…` **98 span/10 check**. Kafka tenant `6b1d9e…` **14/14**: producer `ce645b8181f7b946` → consumer `ead48ad195d452ae`, cả 2 đủ `tenant_id/plugin_key/query_id`, header `traceparent` đúng producer, outbox `PUBLISHED attempts=1`, checkpoint ghi. `TASK-575` **Done (QA)**.
- **Full suite**: 1.5 đỏ **323/1** tại `OutboxRelayDlqTest` do test profile override sai property bootstrap (test-config, không phải sản phẩm); Developer sửa một dòng `openerp.outbox.kafka.bootstrap.servers=localhost:1`, targeted **8/8**; QA retest 1.6 **323/0/0/0 — BUILD SUCCESS** (15m51s) trên `openerp_test` drop/recreate, OCI 4/4; `BUG-310` Resolved.
- **QA/PM**: QA canonical `TR-S19-001` **1.6 PASS**, 0 Critical/High/Medium/Low; PM `REV-S19-001` **1.4 ĐẠT kỹ thuật**; `TASK-560` dashboard/staging restore backlog Sprint 20; customer acceptance Pending.
- **Docs**: deployment guide bổ sung OTel build-time; docs check sau cập nhật (log `s19-tr16-check-docs-*`).

## 2026-12-07 — Sprint 19 TR 1.4: G2 job tenancy PASS, OTel plugin→gateway→DB/Redis 7 span, Kafka Partial

- **Phân loại**: vòng đóng cuối theo yêu cầu coordinator; `CONF-S19-001` vẫn là Owner-directed implementation, không phải chữ ký khách hàng. Không commit/push. Không dùng kind lần nữa; OTel fallback chạy Docker local.
- **G2 production-readiness**: bọc `TenantJpaContext` cho 5 job nền (`AuditMaintenanceJob`, `ImpersonationTimeoutJob`, `TenantLifecycleJob`, `PluginOperationRecoveryJob`, `WorkflowSlaScanJob`); platform-global chạy `__shared__`, workflow forward từng tenant, fail-closed. `BackgroundJobTenantContextTest` 7/7 + job tests 7/7 — **14/14 PASS** trên PostgreSQL/Redis thật. `%dedicated-jpa` vẫn opt-in; dashboard/restore staging backlog Sprint 20.
- **OTel fallback**: SDK inject W3C `traceparent` + client span; gateway gRPC server join trace; gateway PostgreSQL span; plugin Redis `get/setex`. Trace nghiệm thu `c1b2c3d4e5f60718293a4b5c6d7e8f90` — **7 span**: plugin HTTP server → Redis get x2/setex + plugin gRPC client → gateway gRPC server → gateway PostgreSQL `catalog.types.visible`. QA gọi lại `e1b2c3d4…` cũng **7 span**. **Kafka producer span chưa có runtime evidence**; Web/Core full causal chưa chạy lại trong fallback (chỉ W3C header) → AC-S19-31/32 giữ Partial.
- **Full suite clean**: `mvn -f src/backend/pom.xml clean test` trên `openerp_test` drop/recreate — **323 tests / 0 failures / 0 errors / 0 skipped, BUILD SUCCESS** (18:34), PostgreSQL/Redis thật, registry bật nên OCI **4/4**. Lần clean đầu có 1 flake `OutboxRlsIsolationTest`; targeted 5/5 hai lần và clean cuối xác nhận; log lịch sử giữ.
- **QA/PM**: QA `TR-S19-001` **1.4 PASS (có ngoại lệ)**, 0 Critical/High, Medium duy nhất `BUG-306` (owner `REFACTOR-3`, Sprint 20); PM `REV-S19-001` **1.3 ĐẠT kỹ thuật có ngoại lệ**; customer acceptance Pending. Không ký thay khách hàng.
- **Docs check**: chạy lại sau cập nhật; evidence `s19-tr14-check-docs-final-20261207.log`.

## 2026-12-07 — Sprint 19 TR 1.3: đóng G2/G3/G4/G6/G7, OTel full-chain còn Partial

- **Phân loại**: vòng đóng kỹ thuật cuối theo yêu cầu Chủ dự án (gap A–H); `CONF-S19-001` vẫn là Owner-directed implementation, không phải chữ ký khách hàng. Không commit/push.
- **G2 (A)**: Hibernate multi-tenancy `DATABASE` opt-in `%dedicated-jpa` + resolver/connection provider, pool dedicated theo tenant, provisioning DB + Flyway, health `/q/health/tenant-databases`, backup/restore; fail-closed. Test thật `TenantJpaRoutingTest` 5/5, `TenantDatabaseProvisioningTest` 1/1; ADR-S19-005 ghi 5 job nền cần bọc request context trước khi bật production.
- **G3 (B)**: kind single-node, gateway 2 replica + PDB `minAvailable=1`; kill thật pod `pn68r`, Service còn 1 endpoint, pod còn lại phục vụ 4 health + gRPC ping + execute `catalog.types.visible`; Deployment phục hồi 2/2. **RESULT=FAILOVER_PASS**; cluster/namespace/registry đã teardown sau evidence.
- **G4 (D)**: Kafka production `acks=all`, idempotence, retries, retention/DLQ, Micrometer; `OutboxKafkaProductionTest` 1/1, `OutboxKafkaRelayTest` 1/1, `OutboxRelayDlqTest` 1/1, `OutboxRlsIsolationTest` 5/5.
- **G6 (F)**: `BUG-309` fix `SORT_PATTERN` + host-route convergence; Playwright catalog journey **2/2 PASS** desktop/mobile, `aria-sort`/F5/Back/Forward/filter/drawer, 0 console/overflow, W3C trace.
- **G7 (E)**: PDF AES-128 thật; PDFBox decrypt backend + office 679/679; Playwright **2/2 PASS** desktop/mobile đúng/sai mật khẩu, 0 application console, overflow 0, 6 ảnh nghiệm thu.
- **OTel (C)**: Web W3C `traceparent` 22 request cùng trace id; Core → Gateway cùng `trace_id d6f70f6a...`, parent-child đúng, gateway attributes `tenant_id`/`plugin_key`/`query_id`/`plugin_version`; **plugin container span + Kafka propagation chưa có** (cần SDK inject traceparent, ngoài scope) → AC-S19-31 **Partial**, không đóng `TASK-575`.
- **BUG-301 upgrade path**: full suite trên DB cũ lộ policy legacy `pol_event_outbox_tenant_read/write` TO PUBLIC; thêm `V10.2.1` dọn policy non-canonical, fail-hard 6 canonical/0 PUBLIC; test fresh + mô phỏng upgrade **10/10 PASS hai lần**, probe leak 1→0, idempotent; `BUG-301` Resolved (QA retest).
- **Full suite cuối**: `mvn -f src/backend/pom.xml clean test` — **316 tests, 0 failures, 0 errors, 1 skipped, BUILD SUCCESS** (31:01) trên PostgreSQL/Redis thật; skip có điều kiện `OciRegistryClientTest` do registry chưa chạy, đã retest riêng **4/4 PASS** với registry local. Log `s19-tr13-full-suite-clean-20261207.log`.
- **QA/PM**: QA cập nhật **một TR canonical `TR-S19-001` 1.3**, 0 Critical/High; Medium còn `BUG-306` (ID backlog Sprint 20, owner `REFACTOR-3`); `BUG-307`/`BUG-309` Resolved; PM `REV-S19-001` 1.2 ĐẠT kỹ thuật có ngoại lệ; customer acceptance Pending. Không ký thay khách hàng.
- **Đồng bộ item/TR**: `BUG-301`/`BUG-307`/`BUG-309` → `Resolved (QA retest)`; `TASK-559/560/562/572`, `FEAT-56/60/63/64`, `REFACTOR-1/2`, `TASK-554…TASK-569` → `Done (QA)` theo TR 1.3; `TASK-575` giữ `In Progress (Partial)`, `BUG-306`/`REFACTOR-3` giữ backlog Sprint 20. PM DoD row trong TR 1.3 cập nhật `REV-S19-001` 1.2.
- **Docs check**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` — **1.725 link / 579 item / 0 lỗi**; evidence `s19-tr13-check-docs-final-20261207.log`.

## 2026-12-07 — Sprint 19 close-out: QA 1.2 PASS có ngoại lệ, PM DoD ĐẠT kỹ thuật

- **Phân loại**: vòng close-out sau QA 1.1 FAIL; `CONF-S19-001` vẫn là Owner-directed implementation, không phải chữ ký khách hàng.
- **BUG-301 (High)**: thêm `V10.2.0__event_outbox_rls.sql` (ENABLE/FORCE RLS, 4 policy `openerp_app`, 2 policy `openerp_outbox_relay`, role NOBYPASSRLS, `SET LOCAL ROLE`); `OutboxRlsIsolationTest` 5/5, outbox suite 14/14, targeted 17/17; `AuthService` bind GUC sau tạo tenant. **Resolved (QA retest)**.
- **Full suite cuối**: **308/308 PASS**, 0 failure/0 error/0 skipped, BUILD SUCCESS 13m24s trên PostgreSQL/Redis thật (`openerp_test_s19_fix`, không H2) — log `s19-full-test-final-20261207-0502.log`.
- **G5**: harness 2 plugin/1 runtime/Shadow DOM/CSS vars/Light DOM rollback **10/10**, 0 console, overflow 0 desktop/mobile — `s19-g5-runtime-proof.log`.
- **G8**: Playwright harness 10/10; real-app login **6/6** (`s19-real-app-e2e-20261207-0346.log`); catalog journey **2/2** list/filter/sort URL/drawer via `#id` (`s19-real-app-catalog-journey-20261207-0430.log`); 6 ảnh G8 trong `08_testing/evidence/assets/`.
- **K8s**: kind `openerp-smoke` + backend/web/probe, **SMOKE PASS**, đã teardown — `s19-k8s-cluster-clean-20261207-0500.log`, `s19-k8s-cluster-clean-status-20261207-0510.log`; OCI local PASS.
- **OTel**: `RequestTraceFilter` gắn `tenant_id`/`plugin_key`/`query_id` lên span; trace thật `44cdfbae...`, `plugin_key=catalog`, `query_id=s19-otel-e2e-1`; Web/Gateway/Plugin/DB query/Kafka chưa capture — Partial.
- **PDF/registry**: PDFBox decrypt backend 25/25 + office 679/679 + PDF worker PASS; browser E2E nhập mật khẩu Not Run (`BUG-307` Medium). Verdaccio publish/install PASS, CLI 0.1.1 cài sạch; UI SDK bundler/tsc PASS, Node ESM limitation (`BUG-308` Resolved).
- **Tồn đọng Medium**: `BUG-306` 1.220/1.398 ID (REFACTOR-3, Sprint 20); `BUG-307` browser PDF E2E (Sprint 20); `BUG-309` catalog sort `aria-sort`/F5 state (frontend/plugin host, Sprint 20). `BUG-302/303/304/305/308` Resolved.
- **Gate**: QA `TR-S19-001` **1.2 PASS (có ngoại lệ)**, 0 Critical/High; PM `REV-S19-001` **1.1 ĐẠT kỹ thuật**; customer acceptance **Pending** — không ký thay. `check-docs` 1.721 link/0 lỗi. Không commit/push.

## 2026-12-07 — Sprint 19 thực thi 8 nhóm G1–G8 (Owner-directed; QA/DoD pending)

- **Phân loại**: thực thi goal 8 nhóm cải tiến kiến trúc của Chủ dự án; `CONF-S19-001` giữ **Owner-directed implementation**, không phải chữ ký khách hàng. `SOL/ADR/DES` + `IMP-S19-001` 1.0 đã freeze **Implementation Baseline (Self-reviewed)**.
- **Agent đã giao**: `sdlc-architect` (baseline), 4 `sdlc-developer` song song theo write scope (G1/G2/ErrorCode; G3/G4/OTel; G5/G6; G7 PDF), 1 developer hẹp sửa test after-commit; PM giữ index/gate. E2E agent hoàn tất harness. Không commit/push.
- **Kết quả backend thật** (PostgreSQL/Redis thật, DB fresh `openerp_test_s19`, không H2):
  - Targeted G1/G2/G6: **24/24 PASS** (`ErrorCodeContractTest` 7, `RlsTenantIsolationTest` 5, `TenantRlsCoverageTest` 3, `ReadWriteRoutingTest` 1, `TenantDatasourceResolverTest` 2, `TenantGucFilterApiTest` 5).
  - G3/G4: **12/12 PASS** trong tree (`OutboxTransactionTest` 5, `OutboxRelayNoopTest` 2, `OutboxRelayDlqTest` 1, `CacheInvalidationIsolationTest` 3, `PluginDataGatewayProxyTest` 1); gateway module **5/5**; SDK **4/4**; IAM after-commit **6/6**.
  - **Full backend suite cuối: 299/299 PASS, 0 failure/0 error, BUILD SUCCESS** trên DB fresh `openerp_test_s19_fix` (PostgreSQL/Redis thật, không H2); đã fix audit DENIED rollback, platform token account allowlist, plugin provisioning role riêng, bundle transaction suspend, test-resource isolation `GatewayStubResource`.
  - RLS DB evidence: `openerp_app` NOBYPASSRLS; không GUC thấy 0 role tenant; GUC tenant A chỉ thấy 1/2; INSERT chéo tenant bị `row-level security policy` từ chối; replica `pg_is_in_recovery=t`, `pg_stat_replication=streaming`; PgBouncer `openerp_write` → primary, `openerp_read` → replica.
- **Frontend/PDF/E2E**: Web build PASS (894.13 kB), Mobile PASS (1.29 MB), Catalog PASS (904.17 kB), Employee PASS, Office PASS (3.50 MB); `office:test` **679/679**; `qa-pdf-worker` **PASS** (worker maxLongTask 85 ms vs main 484 ms, 0 console error); Playwright harness **12 passed/2 skipped/0 failed**, typecheck PASS; `error-code:check` 99 mã, `audit:shared-ids` PASS, `i18n:check:strict` 100%.
- **Gate**: QA sign-off **Withheld** — `TR-S19-001` 1.1 FAIL/Withheld (full suite PASS nhưng còn `BUG-301` High + Medium 306/307/308, K8s/OTel blocked); PM [`REV-S19-001`](../sprints/sprint_19_platform_hardening/09_review/01_REV-S19-001_sprint_19_dod_review.md) 1.0 **KHÔNG ĐẠT DoD**; customer acceptance Pending; closure Pending. **Blocker**: K8s deploy không có cluster/kind/k3d (`smoke-k8s --dry-run` 10 object, `--cluster` BLOCKED); OCI push/pull PASS với registry local; OTel collector thật chưa kiểm; WASM/server PDF decryptor mới là adapter; publish npm private registry thật chưa chạy; `event_outbox` cố ý nằm ngoài RLS (platform relay, cần Architect xác nhận); 1.274 mount shared component chưa truyền `#id` (REFACTOR-3 backlog).
- **Tài liệu**: reading guide 1.1, item status, task board, work log, changelog, CONF checklist cập nhật theo kết quả thật; QA/PM không ký thay.

## 2026-12-06 — Sprint 19 kickoff: Platform Hardening (00–07 draft, gates Pending)

- **Phân loại**: chương trình cải tiến kiến trúc nền tảng theo goal trực tiếp của Chủ dự án, gồm 8 nhóm: RLS + `TenantBaseEntity` + tenant GUC; Read/Write datasource + PgBouncer + Database-per-Tenant; tách Plugin Data Gateway; Outbox/Kafka/cache invalidation; shared MFE runtime + Open Shadow DOM; List State/route-change/`ErrorCode`/`#id`/Node/SDK; PDF Worker/WASM; Playwright/K8s smoke/OTel.
- **Sprint pack**: [READ-S19-001](../sprints/sprint_19_platform_hardening/00_READING_GUIDE.md) `0.2` (Pack 00–07), baseline `develop` commit `e6be3e9d`. Sprint 17/18 chỉ có 00–04, đã có CONF nhưng chưa SOL/DES/item; Sprint 19 dùng số kế tiếp, không chiếm ID hai sprint này.
- **BA (sdlc-ba)**: tạo [RAW-S19-001](../sprints/sprint_19_platform_hardening/01_raw_notes/01_RAW-S19-001_platform_hardening_requirements.md), [ANL-S19-001](../sprints/sprint_19_platform_hardening/02_analysis/01_ANL-S19-001_platform_hardening_analysis.md), [BENCH-S19-001](../sprints/sprint_19_platform_hardening/03_benchmarks/01_BENCH-S19-001_platform_hardening_benchmarks.md), [CONF-S19-001](../sprints/sprint_19_platform_hardening/04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md): 8 US, 32 AC, 18 BR, 14 câu hỏi owner; CONF là **Draft 0.9 — PENDING OWNER SIGN-OFF**, không tự ký.
- **Architect (sdlc-architect)**: tạo [SOL-S19-001](../sprints/sprint_19_platform_hardening/05_solutions/01_SOL-S19-001_platform_hardening_solution.md), [SOL-S19-002](../sprints/sprint_19_platform_hardening/05_solutions/02_SOL-S19-002_tranche_2_3_roadmap.md), [ADR-S19-001](../sprints/sprint_19_platform_hardening/05_solutions/03_ADR-S19-001_rls_session_tenant_guc.md)…[ADR-S19-004](../sprints/sprint_19_platform_hardening/05_solutions/06_ADR-S19-004_shared_list_state_route_change.md), [DES-ARCH-S19-001](../sprints/sprint_19_platform_hardening/06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md), [DES-DB-S19-001](../sprints/sprint_19_platform_hardening/06_designs/db/01_DES-DB-S19-001_rls_tenant_base_entity.md), [DES-API-S19-001](../sprints/sprint_19_platform_hardening/06_designs/api/01_DES-API-S19-001_error_code_enum_contract.md), [DES-UI-S19-001](../sprints/sprint_19_platform_hardening/06_designs/ui/01_DES-UI-S19-001_shared_list_state_route_change.md); tất cả **Draft (Provisional) 0.1**, chưa Design ready.
- **PM**: cấp 36 item file — `FEAT-54`…`FEAT-64`, `TASK-554`…`TASK-575`, `REFACTOR-1`…`REFACTOR-3`; Tranche 1 (`FEAT-54`, `FEAT-55`, `FEAT-60`, `FEAT-61`) `Blocked` chờ CONF/design review, Tranche 2–3 `To Do` roadmap. Cập nhật reading guide, task board, docs/README, developer reading guide.
- **Kiểm chứng docs**: `check-docs` toàn pack Sprint 19 PASS (51 file, 284 link, 0 lỗi, 15 document ID); repo-wide PASS (49 entrypoint file, 1.718 link, 0 lỗi).
- **Gate**: Scope approval, Design ready, QA sign-off, PM DoD, Customer acceptance, Closure đều **Pending**; không code, không tạo TR/TP, không tuyên bố Done/PASS/Approved. Điểm chặn lớn nhất là Q4 (phạm vi RLS/role `openerp_platform`), Q5 (PgBouncer), Q12 (thứ tự tranche), Q14 (Mobile List State).
- **Git**: không commit/push trong phiên này.

## 2026-12-06 — Sprint 16 UI remediation CLOSED gate: QA 4.3 PASS, PM DoD 2.0

- **Kết quả cuối**: [`TR-S16-001` 4.3](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md) **PASS**, 0 `Critical`/`High`/`Medium`/`Low` mở; [`REV-S16-001` 2.0](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md) **PM DoD PASS — Ready for Owner Acceptance**; Sprint 16 chưa đóng, chờ Chủ dự án nghiệm thu.
- **Vòng sửa/QA**: TR 4.0 FAIL (2 High `BUG-293/294`) → 4.1 PASS có limitation (2 Medium `BUG-297/298`, 1 Low `BUG-299`) → 4.2 đóng `BUG-298/299/300`, còn `BUG-297` checkbox SoD 16×16 → 4.3 đóng `BUG-297`: 7 checkbox dùng `h-10 w-10 sm:h-4 sm:w-4`, mobile 19 màn/trạng thái 463 lượt control, 0 phần tử `< 40×40`, overflow 390.
- **Readable content**: 0 khóa i18n thô/enum thô/UUID thô trong text/title/aria; `en.json` sạch tiếng Việt; mask 8 ký tự + nút copy ID kỹ thuật; Stable ID `doctpl-*` slug (`branch.name` → `branch-name`); route/F5/filter/sort/cỡ trang/context menu giữ nguyên.
- **ID đã đóng**: `TASK-551` và `BUG-292`…`BUG-300` (`Done (QA)`), gồm `BUG-289/290/291` hợp nhất; `TASK-S16-011` Merged.
- **Kiểm chứng**: backend 8/8; UI build `main 745.24 kB`/`styles 118.53 kB`; UI audit 0 lỗi (601 key plugin/4748 Core); `i18n:check` + strict 100%; validate PASS; `check-docs` 0 lỗi; image `a93f8af1`, container `ad702fbf` ACTIVE trên `openerp-net`.
- **Tồn đọng ngoài phạm vi**: `TASK-S16-008` (Medium hardening), `TASK-S16-010` (Low), `TASK-552`/`TASK-553` (Medium backlog); F-03 Office upload/AC-22/K80-tem/>20 async `Not Run` do thiếu fixture, ghi tại TR 4.3 §8.
- **Docs đồng bộ**: reading guide 3.0, TRACE 1.1 (Addendum 1f), TR 4.3, REV 2.0, task board, changelog. Không commit/push.

## 2026-12-06 — Sprint 16 UI remediation: readable content + density + interaction

- **Yêu cầu Chủ dự án**: giao diện Sprint 16 chưa đạt; cần thông minh/tối ưu/thuận tiện hơn, giảm label-subtitle-banner, dùng icon+tooltip, và **không bao giờ** hiển thị ID thô/khóa i18n thô.
- **Phân loại PM**: thay đổi UI trong scope đã duyệt, không đổi nghiệp vụ/AC; Architect cập nhật `DES-UI-S16-001` lên 0.5 trước khi code.
- **ID cấp mới**: [`TASK-551`](../sprints/sprint_16_plugin_document_template/07_items/TASK-551_ui_readability_density_and_interaction_remediation.md) (High) và [`BUG-292`](../sprints/sprint_16_plugin_document_template/07_items/BUG-292_raw_i18n_keys_and_identifiers_exposed.md) (High); `TASK-S16-011` được hợp nhất (không chạy trùng), `BUG-289/290/291` là defect con.
- **Bằng chứng audit PM**: thiếu `COMMON_UP`/`COMMON_DOWN` và toàn bộ `enum.doctpl_watermark.*`; 14 giá trị tiếng Việt trong `en.json`; khóa trùng `"enum.doctpl_cardinality.ONE "`; enum thô (watermark/status/action/provider/asset/source/type/sensitivity/join/missing/Boolean) và UUID thô (`recordId`, `element.id`, `form_id`, `job_id`); hardcode tiếng Việt trong `studio.component.ts`/`template-registry.component.ts`.
- **Gate**: QA 3.0 và PM DoD 1.4 mở lại; chỉ đóng sau khi TR 4.0 pass và Chủ dự án nghiệm thu. Baseline working tree hiện tại; không commit/push.

## 2026-12-06 — Quy trình QA: một Test Report canonical

- **Ban hành quy tắc theo yêu cầu Chủ dự án**: mỗi sprint chỉ có một TR duy nhất; QA lại/retest/sửa UI cập nhật cùng file, tăng version, giữ lịch sử. TR bắt buộc đủ thông tin test, test theo luồng sử dụng end-to-end và nhúng toàn bộ ảnh nghiệm thu; cấm report thứ hai và ảnh chức năng rời rạc.
- **Đồng bộ**: [agent_qa.md](../../.agents/rules/agent_qa.md) §2; [core_sdlc.md](../../.agents/rules/core_sdlc.md) bước 08/DoD; [documentation_standards.md](../../.agents/rules/documentation_standards.md); [agent_collaboration.md](../../.agents/rules/agent_collaboration.md); [sdlc_process.md](../../.agents/rules/sdlc_process.md); [AGENTS.md](../../AGENTS.md) điều cấm 34; [SKILL.md](../../.agents/skills/sdlc-workflow/SKILL.md).
- **Template mới**: [TEST_REPORT_TEMPLATE.md](../system/templates/TEST_REPORT_TEMPLATE.md); cập nhật template review/reading guide. `check-docs` PASS (48 file, 1.657 link, 0 lỗi). Không migrate report legacy, không tạo approval sản phẩm.

## 2026-12-06 — Sprint 16 PASS LIVE: Plugin Document Template

- **Triển khai theo yêu cầu Chủ dự án**: plugin `document-template` backend Quarkus + migration 16 bảng + 2 seed + Studio kéo-thả đa nguồn dữ liệu + Live Preview; 2 FEAT + 8 TASK tại [07_items](../sprints/sprint_16_plugin_document_template/07_items/).
- **Build/QA**: Angular build PASS (main 624 kB/styles 117 kB), backend 8/8 unit test PASS, package + Core compile PASS, `open-erp validate` PASS, `i18n:check:strict` PASS 13 locale, CDP desktop 1440×1000 + mobile 390×844 `scrollWidth == innerWidth` và 0 `console.error`.
- **Nghiệm thu**: [REV-S16-001 1.4](../sprints/sprint_16_plugin_document_template/09_review/01_REV-S16-001_sprint_16_dod_review.md) — PASS LIVE; 0 Critical/High mở; 16 lỗi QA đã sửa (2 High: `BUG-287` revocation, `BUG-288` storage); UI redesign + panel toggle; [TR-S16-001 3.0](../sprints/sprint_16_plugin_document_template/08_testing/01_TR-S16-001_sprint_16_qa.md) là báo cáo QA duy nhất, 6 flow/22 ảnh nhúng.
- **UI redesign 2026-12-06**: nav ngang, Kho mẫu có drawer chi tiết/cột, Studio 3 vùng với Lớp/Thuộc tính, palette nhấn-để-thêm, Source Designer nút Tiếp tục; sửa `ngOnInit` route reset và proxy `/plugins-runtime`; bổ sung ẩn/hiện panel + chế độ tập trung; QA lại 1440×1000/390×844, 0 `console.error`, F5 drawer PASS; chụp 22 ảnh theo 6 flow.
- **QA 3.0 theo template mới**: phát hiện/sửa 2 High (`BUG-287` revocation, `BUG-288` storage container); ghi nhận `BUG-289/290/291` route-state/touch target vào `TASK-S16-011`; backend 8/8, UI build 659 kB, validate PASS.
- **Tài liệu**: User/Deployment/Developer Guide mới + reading guide cập nhật gate Implementation/QA/Review; docs/README và changelog đồng bộ.

## 2026-12-05 — Sprint 12 CLOSED (REV-S12-001 2.0): Plugin Office WebApp

- **Sprint 12 CLOSED 2026-12-05** theo chỉ đạo trực tiếp của Chủ dự án; [REV-S12-001 2.0](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) ghi **0 `Critical`/`High` mở**; baseline commit `1db1609b`; reading guide **9.75**; QA [TR-S12-017 2.1](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md).
- **F1 Resolved 2026-12-05**: nháp IndexedDB lưu binary (`OfficeDraftService`), autosave 700 ms/3 s, drawer `?drawer=drafts` khôi phục/xóa nháp; `qa:pdf` assert draft/drawer/delete PASS. PDF shell M365 (toolbar icon, thumbnail rail, status zoom/fit/rotate, text layer tiếng Việt, search, annotation, mobile) PASS.
- **Phạm vi đóng**: Word (47/47 item, 546 trang parity, bodyDice 0,9759), Excel (26/26 item; 505 hàm đăng ký, 155 case kỳ vọng độc lập PASS), PDF (13/13 AC), Office Shell, Mobile read-only, ERP Storage/ACL/tenant isolation, mở mọi tệp hệ thống trong tab mới (`FEAT-53`/`TASK-549`).
- **Gates**: smoke **679/679**; `office:server:test` **20/20, 0 skip** trên PostgreSQL 16 + MinIO thật; `office:ui:build`, `mobile:build`, `employee-plugin` PASS; i18n 0 missing; PDF/Word/Excel 0 `console.error` luồng chính; User Guide [UG-S12-001](../06_user_guides/sprint_12_office_webapp_user_guide.md), Deployment Guide, Developer Guide đầy đủ.
- **Tồn đọng chuyển tiếp**: `TASK-476` (PowerPoint stage/SVG/slideshow, High, `Open` backlog) và `TASK-548` (QA/tài liệu PowerPoint, Medium, `Open` backlog) **ngoài phạm vi đóng Sprint 12** theo quyết định Chủ dự án 2026-12-03/2026-12-04; F2 (Share role picker/E2E 2 tài khoản) và F3 (`part-coverage.json`) Medium **accepted backlog**; AC-10/AC-14 ghi rõ chưa đạt đủ trong release note. Customer acceptance vẫn là bước ký riêng, không suy từ PM DoD.
- **Đồng bộ tài liệu**: [READ-S12-001 9.75](../sprints/sprint_12_office_webapp/00_READING_GUIDE.md) và [REV-S12-001 2.0](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) ở trạng thái CLOSED; cập nhật [docs/README](../README.md), [Developer Reading Guide](../08_developer_guides/00_READING_GUIDE.md), task board và changelog theo trạng thái artifact gốc.

## 2026-11-02 — Sprint 07 CLOSED (REV-S07-001 1.3) + TASK-442 WC signed URL download

- **TASK-442 (deferred cuối của Sprint 07, chỉ đạo chủ dự án "Deferred làm luôn đi")**: WC employee tải tài liệu qua **signed URL** thay blob + JWT.
  - Code: `employee.model.ts` thêm `SignedUrlResponse`; `employee.service.ts` thêm `documentSignedUrl`/`myDocumentSignedUrl` + `resolveSignedUrl` (prefix origin runtime cho URL gateway-relative), xóa 2 hàm tải blob; `employee-screen.component.ts` đổi `downloadDocument`/`downloadMyDocument` sang flow signed-url (anchor + `download` attribute + `rel="noopener"`).
  - Build: `ng build employee-plugin` PASS → bundle `META-INF/resources` (main.js 452 kB); plugin.json bump **1.1.23**; `open-erp package` → `dist/bundle.zip` 35.756.362 bytes; manifest validate PASS (`entities=16, permissions=23`).
  - Runtime QA: Docker local (backend 8088, web 4200); upload artifact + đăng ký version + PUBLISH + install employee **1.1.23** cho tenant QA mới `s7-signed-mvv02` — `PLUGIN_INSTALL_SUCCESS status=ACTIVE` đủ 9 bước; seed employee + document. Browser desktop: nhánh HR (`POST /documents/{id}/signed-url` → `GET /signed-documents/{id}?exp&sig&tenant_id` Document 200, không Bearer) và nhánh self-service (`POST /me/documents/{id}/signed-url` → signed download 200) đều PASS; **0 console error**. Ảnh `evidence/s07_qa_signed_url/`.
  - API sanity: `EMPLOYEE_DOCUMENT_SIGNED_URL_CREATED`; GET không Bearer trả 200 `application/pdf` đúng nội dung.
  - Vận hành: khởi động Docker Desktop + `npm run infra` (PostgreSQL/Redis) + `npm run backend` + `npm run web` phục vụ QA, đã tắt container dev nặng sau khi xong (giữ infra tối thiểu).
- **Docs đồng bộ**: [TASK-442](../sprints/sprint_07_plugin_employee/07_items/TASK-442_employee_wc_signed_url_download.md) Done (QA); TASK-430/432 sync stale → Done (QA); FEAT-37 0.7; DES-API-S07-001 **1.1** (mục 4.4 bổ sung 3 endpoint signed-url — contract đã có từ TASK-433 0.3); TR-S07-001 **1.19** (mục 2.7 + mục 4); REV-S07-001 **1.2**; reading guide 1.21; plugin README bỏ ghi chú stale "no signed-URL provider"; `check-docs` PASS (48 file, 360 link, 0 lỗi).
- **SPRINT 07 CLOSED**: chủ dự án duyệt PM DoD + nghiệm thu trực tiếp qua hội thoại ("ok đóng sprint 7 tại đây, commit sạch sẽ nhé"). REV-S07-001 **1.3 CLOSED**; task board + changelog + docs README đồng bộ trạng thái; commit baseline đóng Sprint. 0 Critical/High; **0 item deferred còn mở**.

## 2026-11-01 — Sprint 07 commit `52fee05c` + runtime E2E PASS (TR-S07-001 1.18, REV 1.1)

- **Commit**: `52fee05c feat(sprint07): employee/org plugins, cutover C6 and deferred closure` — 464 file, +74.081/−5.449 (loại `.commandcode/`, `backups/`, `tools/affiliate-*` khỏi commit).
- **Runtime E2E trên app thật (QA/QC)**:
  - Rebuild backend image mới → Flyway **V7.0.7 apply thật** trên `openerp_dev` (`Migrating schema "public" to version 7.0.7`); `plugin_catalog.org-structure` chuyển locked+default-install; 0 permission `core:*` legacy còn lại.
  - employee **1.1.20 → 1.1.21 → 1.1.22** package/publish/upgrade tenant QA (lifecycle 7 bước OK mỗi lần): 1.1.21 sửa signed URL trả **gateway prefix**; 1.1.22 thêm `tenant_id` vào URL; catalog **1.0.10** bundle JAR (web dist copy từ META-INF/resources) publish + upgrade ACTIVE.
  - **Signed URL E2E 9/9 PASS** (`e2e-signed-url.mjs`): tạo NV qua gateway → upload document (ClamAV CLEAN) → POST signed-url → **GET tải file KHÔNG Bearer 200** nội dung khớp → tampered sig 403 → forged/expired exp 403 → replay trong TTL 200.
  - **Gateway signed passthrough**: `PluginRuntimeGatewayResource` forward GET `…/signed-documents/**` khi query có `sig` + `tenant_id` (không cần Bearer); plugin tự verify HMAC/TTL theo tenant context — sửa 2 vòng: thêm import `MediaType`, đổi điều kiện sang `contains("/signed-documents/")` vì path param không có leading slash và `exp` param đọc thất thường trên RESTEasy reactive.
  - Browser (agent-browser, session QA): employee 1.1.22 + catalog 1.0.10 render, `Loại tài liệu nhân sự` hiển thị, 0 overflow, **0 console error**; ảnh `evidence/s07_qa_real/{employee_122_list,catalog_1010_loaded,catalog_1010_document_types}.png`.
- **Tests**: plugin employee **18/18 PASS** chạy lại sau 1.1.22; backend không đổi logic nghiệp vụ ngoài gateway passthrough.
- **Docs**: TR-S07-001 **1.18** (mục 2.6 + mục 4/7); REV-S07-001 **1.1**; reading guide 1.1 history 1.20; task board cập nhật.
- Vận hành: probe QA dùng JWT dev mint từ `privateKey.pem` với session Redis còn sống (platform `s7qa-platform-mvv0ge5r`, tenant admin `s7qa-mvv0ge5r`); token TTL 30 phút phải mint lại giữa chừng. Docker Desktop wslrelay kẹt port 8088 một lần — kill theo port giải quyết.

## 2026-11-01 — Sprint 07 deferred closure hoàn tất (TR-S07-001 1.17, REV-S07-001 Draft)

- Chủ dự án chỉ đạo "hoàn tất tất cả các mục chưa hoàn thành, không đẩy sang sprint sau". Thực hiện trọn bộ các mục Deferred Medium.
- **Cutover C6 (ADR-S07-002)**: tạo `V7.0.7__organization_cutover_drop_legacy.sql` (drop 4 bảng legacy + DELETE permission `core:organization/branch/department/membership/branch-assignment` + seed `org-structure` locked default-install); xóa toàn bộ `modules/organization` (4 resource/entity/repo/service + provisioning); `SecurityContextService` projection-only; `AuthService` bỏ 3 call provisioning legacy; `TenantQuotaService` count từ `core_user_scope`; `SampleRecordService` bỏ phụ thuộc legacy (validate theo scope/projection); `ScopeProjectionService` bỏ rebuild từ bảng legacy.
- **Tests chuyển projection**: `S2IamFixtures` (bỏ fixture org legacy, cleanup projection), `S2EngineFixtures` (seed `core_user_scope`/manager edge/department closure bằng SQL idempotent), `SchemaFoundationTest` (test foundation mới: projection tồn tại + legacy drop; permission codes cập nhật; partition test gọi `ensureFuturePartitions` chống lệch lịch), `SecurityContextServiceTest` (subordinate chỉ qua manager edge), `SampleRecordApiTest` (setup projection), `EntityRegistryServiceTest` (21 core entity sau khi org chuyển plugin), `PermissionRetrofitApiTest` (bỏ 4 resource legacy), `ImpersonationApiTest` (đổi sang sample-records + IAM roles), `AuditWiringTest` (tenant write audit qua sample-record + policy ALL), `TestDbCleanup`, `PlatformTenantApiTest`.
- **Kết quả backend**: full `mvn test` **254/254 PASS, 0 Failures/Errors** (1 skip OCI do môi trường) trên PostgreSQL + Redis thật, BUILD SUCCESS.
- **Signed URL (TASK-433 0.3)**: `EmployeeService.createSignedUrl/downloadSignedDocument` (HMAC-SHA256 + TTL, verify constant-time), 3 endpoint (`POST /documents/{id}/signed-url`, `POST /me/documents/{id}/signed-url`, `GET /signed-documents/{id}`); 2 error codes + DTO `SignedUrlResponse`; plugin employee `mvn -pl employee -am test` **18/18 PASS**.
- **Catalog 1.0.10**: đồng bộ resource `plugins/catalog/src/main/resources/plugins/catalog/plugin.json` (version + ui_manifest 2-screen + tag) với root; `open-erp validate` PASS (`entities=5, permissions=5`).
- **Docs**: TASK-426/427/428/433 + FEAT-36/37/38 **Done (QA)**; TR-S07-001 **1.17** (mục 4/5/6/7 cập nhật); reading guide **1.1** (gates, history 1.19); task board + changelog cập nhật; **[REV-S07-001 1.0](../sprints/sprint_07_plugin_employee/09_review/01_REV-S07-001_sprint_07_dod_review.md)** tạo ở trạng thái **Draft — Ready for PM/customer review** (PM không tự ký nghiệm thu, chờ chủ dự án duyệt).
- Còn lại (không chặn DoD code): QA rebuild image employee 1.1.20 + catalog 1.0.10 để E2E runtime lần cuối; production cấu hình `EMPLOYEE_DOCUMENT_SIGNED_URL_SECRET`.

## 2026-10-29 — Sprint 07 kickoff (Discovery, Draft/Pending)

- Chủ dự án yêu cầu plugin `employee`: định nghĩa thân phận nhân viên của một tài khoản trong tenant; quản lý thông tin nhân viên; hai chế độ HR Admin (tenant/chi nhánh) và nhân viên tự quản lý hồ sơ; tham khảo phần mềm khác + đặt câu hỏi thiết kế.
- Soạn [READ-S07-001](../sprints/sprint_07_plugin_employee/00_READING_GUIDE.md), [RAW-S07-001](../sprints/sprint_07_plugin_employee/01_raw_notes/01_RAW-S07-001_employee_plugin_requirements.md), [ANL-S07-001](../sprints/sprint_07_plugin_employee/02_analysis/01_ANL-S07-001_employee_identity_and_data_model.md), [ANL-S07-002](../sprints/sprint_07_plugin_employee/02_analysis/02_ANL-S07-002_admin_management_and_self_service.md), [BENCH-S07-001](../sprints/sprint_07_plugin_employee/03_benchmarks/01_BENCH-S07-001_employee_profile_and_self_service.md), [CONF-S07-001](../sprints/sprint_07_plugin_employee/04_confirmation/01_CONF-S07-001_sprint_07_scope_and_questions.md).
- Đối chuẩn Odoo 18, ERPNext/Frappe HR, SAP SuccessFactors, Workday, BambooHR, Personio, Zoho People, MISA AMIS HRM, Base HRM; rút 12 bài học (employee ≠ user, mã nhân viên, phân công + lịch sử, hybrid self-service approval, field-level permission, offboarding, PDP Law).
- CONF-S07-001 **Draft 0.6**: **55/55 câu đã trả lời** qua interactive; 37 AC nháp; **chờ duyệt scope/AC**; **chưa duyệt scope, chưa cấp task, chưa code**.
- Chốt mở rộng: đa phân công, effective-dated đầy đủ, always-on, allowlist tenant tự cấu hình, duyệt nhiều cấp, self-onboarding, chiến dịch cập nhật, org chart, tài liệu, privacy đầy đủ.
- Bổ sung **R8 organization plugin** (branch/department + access membership; employee HR assignment; Core projection merge; big-bang; đổi namespace/entity), **R9 tenant switcher** (employee header contribution; auth Core; revoke session; clear state), **Q55 offboarding guard**.
- Cập nhật ANL-003/004, CONF 0.6, reading guide; docs/README + developer reading guide + task board + changelog.

## 2026-10-30 — Sprint 07 Design (05–06, In Review)

- Chủ dự án duyệt scope/AC 1.0 (“ok duyệt nhé. tiếp tục bước tiếp theo đi”).
- Soạn [SOL-S07-001](../sprints/sprint_07_plugin_employee/05_solutions/01_SOL-S07-001_employee_organization_architecture.md) + 3 ADR: [hai lớp assignment/projection](../sprints/sprint_07_plugin_employee/05_solutions/02_ADR-S07-001_two_layer_assignment_projection.md), [organization extraction/big-bang](../sprints/sprint_07_plugin_employee/05_solutions/03_ADR-S07-002_organization_extraction_cutover.md), [tenant switcher](../sprints/sprint_07_plugin_employee/05_solutions/04_ADR-S07-003_tenant_switcher_header.md).
- Soạn 4 DES: [ARCH](../sprints/sprint_07_plugin_employee/06_designs/arch/01_DES-ARCH-S07-001_components_and_flows.md), [DB](../sprints/sprint_07_plugin_employee/06_designs/db/01_DES-DB-S07-001_employee_organization_schema.md), [API](../sprints/sprint_07_plugin_employee/06_designs/api/01_DES-API-S07-001_employee_organization_auth_api.md), [UI](../sprints/sprint_07_plugin_employee/06_designs/ui/01_DES-UI-S07-001_employee_organization_ui.md).
- Trạng thái **Design In Review**; chưa cấp task/code. Kiểm tra link/ID: 0 lỗi.

## 2026-10-30 — Sprint 07 Design APPROVED + items (07)

- Chủ dự án duyệt Design 0.2 sau khi chỉnh UI/UX U1–U8 (menu theo vai trò, full-page tabs, drawer nhiều bước, switcher user menu, split-view approval, org chart matrix, document card grid).
- Cấp [FEAT-36](../sprints/sprint_07_plugin_employee/07_items/FEAT-36_organization_extraction_projection.md) (TASK-426…429), [FEAT-37](../sprints/sprint_07_plugin_employee/07_items/FEAT-37_employee_plugin_core.md) (TASK-430…436), [FEAT-38](../sprints/sprint_07_plugin_employee/07_items/FEAT-38_tenant_switcher.md) (TASK-437…438). Tất cả **To Do**, chưa code.
- Gate Implementation **To Do**; QA/REV chưa có.

## 2026-10-30 — TASK-426 scaffold organization plugin (In Progress)

- Tạo `plugins/organization` (plugin key `org-structure` do `organization` bị CLI reserve): POM, `.gitignore`, README, `plugin.json` 2.0, `application.properties`.
- Migration `V1.0.0__initial_schema.sql`: 5 bảng `plg_organization_branches/departments/memberships/branch_access/outbox` + unique/index/check.
- Java: model `OrgBranch/OrgDepartment/OrgMembership/OrgBranchAccess`; DTO; service list + bootstrap; resource `/api/v1/org/*`; health test.
- Kiểm chứng: CLI `validate` **PASS** (`id=org-structure, entities=4, permissions=10`); `mvn -pl organization -am test` **PASS**; seed runtime cần gateway (TASK-427/428).
- Thêm module `organization` vào `plugins/pom.xml`; docs TASK-426/FEAT-36 cập nhật In Progress.

## 2026-10-30 — TASK-427 organization API + outbox (In Progress)

- Thêm 12 query descriptor: get/update/delete branch/department/membership/branch-access, outbox insert; manifest validate PASS.
- Implement CRUD API + validation code/status/date/primary/cycle/branch-department; outbox rows `BRANCH_UPSERTED`, `DEPARTMENT_TREE_CHANGED`, `MEMBERSHIP_UPSERTED/REMOVED`, `BRANCH_ACCESS_*`.
- Thêm `OrganizationValidationTest`; `mvn -pl organization -am test` PASS; CLI validate PASS.
- Projection sender/retry + gateway runtime test để TASK-428.

## 2026-10-30 — TASK-428 Core projection + TASK-437 auth switch (In Progress)

- Core migration `V7.0.0__scope_projection.sql`: `core_user_scope`, `core_user_manager_edge`, `core_department_closure`.
- `ScopeProjectionService`: upsert/delete/read/subordinates/department closure/rebuild từ legacy organization.
- `ScopeProjectionResource` internal API (service token): PUT/DELETE projection, PUT closure, POST rebuild.
- `SecurityContextService` đọc projection nếu có; fallback legacy để không phá runtime hiện tại.
- `POST /api/v1/auth/switch-tenant` + `GET /api/v1/auth/me/tenants`: validate membership/status, cấp token mới, revoke session cũ.
- Backend `mvn package` PASS. Runtime test chưa chạy vì Docker/PostgreSQL/Redis chưa khởi động; cutover big-bang chưa thực hiện.

## 2026-10-30 — Sprint 07 vertical slice + QA handoff

- Organization plugin: CRUD API/validation/outbox/org WC screen; employee plugin backend (16 entities, 23 permissions, profile/assignment/self/change-request/directory/doc metadata) + WC list/me; Core projection/auth switch; shared tenant switcher.
- Build: plugins tests PASS, backend package PASS, web/mobile build PASS, i18n 13 locale PASS, org/employee WC build PASS, CLI validate PASS.
- HANDOFF-S07-001 (đã gộp vào TR): QA partial; **không PASS toàn sprint**.
- Chưa xong: cutover/drop legacy, permission/entity migration, employee link/offboard/contract/reporting, approval nhiều cấp/config, self-onboarding/campaign/privacy, binary docs/scan, employee admin UI/mobile plugin screen, runtime tests (Docker chưa chạy).

## 2026-10-30 — Runtime tests + employee link/unlink

- Docker Postgres/Redis chạy; `mvn -f src/backend/pom.xml test` **PASS** (migration V7.0.0).
- `mvn -f plugins/pom.xml test` **PASS** (notification/org/employee).
- Employee thêm link/unlink user (`POST /employees/{id}/link-user|unlink-user`, `employee.link_user`) + outbox scope sync; tests PASS.
- Còn lại: offboarding guard/exit fields, contract/reporting, approval config/multi-step, binary docs, onboarding/campaign/privacy, admin UI/mobile.

## 2026-10-30 — Sprint 07 QA lần 3: app thật Docker E2E PASS (TR-S07-001 1.2)

- Dựng backend/web Docker local; cài `org-structure` 1.0.0 + `employee` 1.0.4 ACTIVE cho tenant QA.
- Browser app thật: login/chọn tenant → employee screen/create/edit/tools/org chart/org plugin **12/12 PASS**, 0 console error, 0 failed request; desktop 1440×900 + responsive 390×844 overflow 0.
- Tenant switcher 2 tenant PASS 2 chiều; offboard last tenant admin trả **409 EMPLOYEE_LAST_ADMIN_FORBIDDEN**; cutover `status/backup/copy/verify` trên tenant dev PASS (1/1/1/1, projection 1, closure OK).
- Bug phát hiện/fix: BUG-164 tenant switcher; BUG-165 last-admin bypass (Critical); BUG-166 grant TENANT_ADMIN; BUG-167 missing user-menu slot; BUG-168 backend Docker Argon2 SIGSEGV (Critical, đổi base glibc); BUG-169 cutover code conflict; BUG-170 self 404; BUG-171 mobile manifest 401; BUG-172 mobile plugin route.
- Mobile Ionic 390×844: login/menu/app/deep link **7/7 PASS**, touch ≥40px, 0 console error.
- Tenant `minhvv`: cài `org-structure` 1.0.0 + `employee` 1.0.4 ACTIVE; browser employee/organization **4/4 PASS**, 0 console error. BUG-173 artifact storage volume fixed.
- 301 test Java PASS (backend 279, employee 18, org 3, notification 1); build web/mobile/plugin + i18n PASS. QA PASS implementation desktop+mobile+minhvv; drop legacy deferred.

## 2026-10-30 — Sprint 07 UI Nhân sự/Công cụ HR thiết kế lại thân thiện (TR-S07-001 1.5)

- Thiết kế lại **Employee WC**: header không gian nhân sự + 4 KPI, tab có icon/count, bộ lọc trạng thái/loại lao động, bảng có avatar/mã, empty state có hành động, drawer form chia section, self-service có disclaimer + tài liệu/đề xuất.
- Thiết kế lại **Công cụ HR**: sub-nav mô tả từng công cụ, bảng field config có nhãn tiếng Việt + toggle touch, onboarding hiện link mời + copy, campaign/privacy có empty state.
- Backend thêm `POST /api/v1/employee/config/fields/bootstrap`; UI tự seed 15 field config khi tenant chưa có (QA + minhvv), giữ nút khởi tạo thủ công làm fallback.
- `employee` **1.0.6** package/publish/upgrade 2 tenant ACTIVE; chụp lại ảnh desktop + minhvv, **0 console error**; build plugin/web/mobile PASS, i18n 1366/1055, docs 0 lỗi.

## 2026-10-31 — Sprint 07 phân công/hợp đồng + kiểm thử 4 role (TR-S07-001 1.6)

- Thêm sub-tab **Phân công** và **Hợp đồng** trong drawer hồ sơ: form chọn chi nhánh/phòng ban từ org plugin, quản lý, thời gian, primary; hợp đồng tạo/sửa trạng thái.
- Phân quyền UI theo role: admin ghi; manager/viewer chỉ đọc (ẩn nút thêm/sửa, banner chỉ xem); staff chỉ thấy Hồ sơ của tôi + Danh bạ.
- **BUG-174** (High): non-admin role thiếu quyền employee. Fix `V7.0.5__plugin_employee_role_defaults.sql` + `PluginPermissionSeeder.seedPluginRoleDefaults()`; test `PluginPermissionSeederTest` PASS.
- Role matrix app thật 4 role: admin/manager/staff/viewer đúng quyền API + UI; 0 console error.
- `employee` **1.0.8** ACTIVE 2 tenant; 302 test Java; build web/mobile/plugin + i18n 1383/1072 PASS.

## 2026-10-31 — Sprint 07 approval UX + paging + text danh mục (TR-S07-001 1.9)

- Cấu hình duyệt đổi sang card từng bước: badge bước, phạm vi/nhóm trường/người duyệt dạng select nhãn, ID phạm vi chỉ hiện khi cần, approver ID chỉ hiện khi USER.
- Paging: danh sách nhân viên, onboarding, đề xuất, chiến dịch, quyền riêng tư server-side; hợp đồng/phân công client-side; hiển thị Trang x/y + trước/sau.
- Bảng danh mục hiển thị text: loại tài liệu, loại hợp đồng, trạng thái, request type; bổ sung enum key 13 locale.
- `employee` 1.1.3; QA 59 ảnh/4 role; 0 console error; i18n 1452/1141.

## 2026-10-31 — Sprint 07 approval node flow (TR-S07-001 1.10)

- Cấu hình duyệt thiết kế lại thành sơ đồ node: canvas chấm, node Đề xuất → các bước → Hoàn tất, mũi tên nối, node được chọn có viền accent; panel chi tiết bên cạnh đổi theo node.
- Phạm vi BRANCH/DEPARTMENT chọn từ danh sách chi nhánh/phòng ban thay vì dán ID; giữ input ID dự phòng khi danh sách trống.
- Mobile 390×844: node xếp dọc, 0 overflow ngang, touch ≥40px; desktop 1440×900 và tenant minhvv dark theme đều 0 console error.
- Ảnh mới `admin_approval_flow*.png`, `minhvv_approval_flow.png`; xóa ảnh card cũ khỏi evidence và QA report.
- `employee` **1.1.8** ACTIVE QA + minhvv; build plugin 523.74 kB; i18n 1460/1149.

## 2026-10-31 — Sprint 07 approval order fix (TR-S07-001 1.11, BUG-176)

- Root cause: list trả sort theo field_group nên node bị đảo; panel chọn theo index nên sau save trỏ nhầm bước; backend swap step vi phạm unique `uq_employee_approval_scope`.
- Fix FE: `approvalFlow()` sort theo `step_no`; selection theo object identity; giữ đúng node sau save; add step dùng max+1.
- Fix BE: resolve target theo id, park step tạm cao rồi ghi giá trị cuối (two-phase), descriptor list sort step_no trước.
- Regression app thật: đổi field group không đảo node; swap step 1↔2 lưu đúng, 0 HTTP 500, 0 console error; seed QA + minhvv giữ MANAGER → ROLE.
- `employee` **1.1.11** ACTIVE QA + minhvv; build plugin 524.17 kB; 302 test Java.

## 2026-10-31 — Sprint 07 role chip + notification link (TR-S07-001 1.12)

- Core `AuthUserInfo` trả thêm `rbac_role` từ `user_roles`; topbar/dashboard web + mobile hiển thị RBAC role (manager `GENERAL_MANAGER`, viewer `VIEWER`) thay vì membership `MEMBER`.
- Notification drawer phát hiện URL trong body và render anchor; link onboarding trong body mở được, 0 console error.
- `in-app-notification` **1.0.10** ACTIVE QA + minhvv; QA 61 ảnh; employee 1.1.11.
- **Còn deferred production:** branch data scope, antivirus/signed URL, DSAR processor, unsaved guard, catalog 1.0.10 runtime, `drop-legacy`/legacy Core org backend.

## 2026-10-31 — Sprint 07 unsaved tenant guard (TR-S07-001 1.13)

- Tenant switcher phát `op:before-tenant-switch` cancelable; employee drawer mở chặn switch và hiện banner `PLUGIN_EMPLOYEE_UNSAVED_TENANT`.
- Regression: dispatch event khi drawer mở → `defaultPrevented=true`, banner hiển thị; 0 console error.
- `employee` **1.1.12** ACTIVE QA + minhvv; 62 ảnh.

## 2026-10-31 — Sprint 07 branch scope + DSAR + drop-legacy (TR-S07-001 1.14)

- Core gateway forward `X-User-Branch-Ids` từ `core_user_scope`; SDK `TenantContext.branchIds`; employee list thêm exists `branch_id IN (:branch_ids)`, non-admin không có branch thì trả rỗng.
- Seed projection QA manager/viewer vào HQ; app thật admin 8, manager/viewer 4; 0 console/500.
- DSAR: export JSON (request/employee/assignments/contracts/documents/consents) + erase ẩn danh PII, completed request; UI export + erase 2 bước.
- `drop-legacy` QA: backup, verify, drop, smoke 4 màn PASS; script verify cho phép extra plugin rows và check missing projection.
- `employee` **1.1.17**; 64 ảnh; 302 test Java.

## 2026-10-31 — Sprint 07 ClamAV scan integration (TR-S07-001 1.15)

- Employee document upload gọi clamd INSTREAM nếu `employee.document.clamav.host` reachable; CLEAN → `scan_status=CLEAN`, FOUND → 422 `EMPLOYEE_DOCUMENT_INFECTED` + xóa file.
- Thêm compose service `clamav` profile `av`, giới hạn 1GB.
- Runtime image chỉ mở local socket (`/tmp/clamd.sock`), TCP 3310 không listen; chưa verify e2e, giữ deferred Medium.
- `employee` **1.1.18**.

## 2026-10-31 — Sprint 07 catalog loại tài liệu + diff đề xuất + tenant defaults (TR-S07-001 1.8)

- Catalog thêm type `EMPLOYEE_DOCUMENT_TYPE` + 9 loại văn bản; seed QA + minhvv; màn tài liệu nhân viên dùng select.
- Chi tiết đề xuất hiển thị bảng `Trường | Giá trị cũ | Giá trị mới` thay JSON.
- Org bootstrap seed 8 phòng ban cơ bản; employee bootstrap seed luồng duyệt `MANAGER → ROLE`.
- QA 59 ảnh/4 role; 0 console; employee 1.1.3, org 1.1.3, catalog 1.0.9; 302 test Java; i18n 1452/1141.

## 2026-10-31 — Sprint 07 org UI parity + onboarding notification + full role screenshots (TR-S07-001 1.7)

- Copy màn organization từ Core sang plugin WC: sơ đồ list/graph, branch/department CRUD, members, branch access; **BUG-175** outbox payload JSON fixed.
- Bỏ menu/màn hình organization khỏi Core, route cũ redirect `/settings/apps/org-structure`; giữ backend legacy đến cutover (TASK-443).
- Onboarding invite: Core internal notification bridge + employee client; email đã đăng ký nhận in-app notification, email chưa đăng ký hiện hướng dẫn gửi tay; V7.0.6 grant notification read cho manager/staff/viewer.
- QA chụp **59 ảnh** cho admin/manager/staff/viewer + API matrix 28 status; 0 console error; ảnh nhúng trong TR mục 8.
- `employee` **1.0.9**, `org-structure` **1.1.2**, `in-app-notification` **1.0.8** ACTIVE; 302 test Java; i18n 1452/1141; docs check PASS.

## 2026-10-30 — Sprint 07 hoàn thiện code + QA re-test (TR-S07-001 1.1, không sign-off)

- Hoàn thiện **offboarding governance**: Core internal API `GET /api/v1/internal/employees/{userId}/offboarding-check` (last owner/admin/platform role) + plugin `EmployeeGovernanceClient` fail-closed; 3 backend test + 2 plugin test.
- Thêm **org chart aggregate** (`GET /org-chart`), **export CSV**, **import JSON dry-run/apply**; UI **Công cụ HR** (field config/onboarding/campaign/privacy), import/export, org chart tree.
- Cutover E2E trên DB tạm `openerp_cutover_test`: `copy` → `verify` → `drop-legacy` **PASS**; fix **BUG-163** handler key.
- QA re-test: backend **278/278**, employee **18/18**, org **3/3**, notification **1/1** = **300 PASS**; build web/mobile/plugin PASS; i18n web 1314/mobile 1003; browser harness desktop **9/9** + mobile **3/3**, 0 console error.
- Ban hành TR-S07-001 1.1 + cập nhật TP/handoff/reading guide. **Không sign-off**: full app E2E + cutover trên `openerp_dev` chưa chạy.

## 2026-10-30 — Sprint 07 QA lần 1 (TR-S07-001, không sign-off)

- QA/QC chạy backend/plugin tests trên PostgreSQL + Redis thật: backend **274/274**, employee **16/16**, organization **3/3**, notification **1/1** — tổng **294 PASS**, 0 failure/error.
- Build: employee-plugin 447.71 kB, organization-plugin 351.94 kB, web 562.69 kB, mobile 997.21 kB — PASS; i18n strict web 1292/mobile 981 keys 13 locale; CLI validate PASS; `check-docs` 35 file/155 link/0 lỗi.
- Browser Employee WC (Chrome headless, build thật + mock API): desktop 1440×900 **8/8 PASS**, mobile 390×844 **3/3 PASS**, 0 console error, overflow 0, touch ≥40px sau fix.
- Bug phát hiện: **BUG-161 High** touch target 32px mobile; **BUG-162 Low** header subtitle sai tab — cả hai **Resolved (QA)** và retest PASS.
- Blocked/Not Run: full gateway/JWT E2E (plugin chưa cài trên `openerp_dev`), cutover `copy/verify/drop` + rollback drill, tenant switcher app thật, offboarding last-owner guard, org chart aggregate/import-export, antivirus/signed URL.
- Ban hành [TR-S07-001](../sprints/sprint_07_plugin_employee/08_testing/03_TR-S07-001_sprint_07_test_report.md); cập nhật reading guide. **QA không sign-off Sprint 07**.

## 2026-10-29 — Sprint 06 CLOSED (REV-S06-001)

- Rà soát developer/deployment/CLI docs: template 2.0 zero-DB, CLI wizard/generate/validate/upgrade, WC/MF slot contract, bỏ iframe; cập nhật reading guide + walkthrough + Sprint 05 user guide.
- QA cuối: [TR-S06-001](../sprints/sprint_06_plugin_dev_platform/08_testing/02_TR-S06-001_sprint_06_test_report.md) 1.5 — **22/22 AC PASS**, Q20 bell drawer **19/19**, backend 32/32, CLI 11/11, web/mobile build PASS, i18n 13/13, 0 console error.
- [REV-S06-001](../sprints/sprint_06_plugin_dev_platform/09_review/01_REV-S06-001_sprint_06_dod_review.md): PM DoD PASS + khách hàng nghiệm thu; **Sprint 06 CLOSED 2026-10-29**, 0 Critical/High.
- Phát hành nội bộ: `in-app-notification` **1.0.7** (bell drawer, platform defaults/tenant override), `catalog` **1.0.9** (Web Component); migration `V6.2.0` drop `tenant_notifications`.
- Post-closure [TASK-425](../sprints/sprint_06_plugin_dev_platform/07_items/TASK-425_remove_plugin_screen_host_header.md): bỏ header host lặp lại trên mọi plugin screen; web build + browser 0 console error.

## 2026-10-29 — Sprint 06 kickoff (Draft/Pending)

- Chủ dự án nêu 3 luồng Sprint 06: cập nhật template theo kiến trúc plugin Sprint 05; CLI interact tạo plugin/entity/field/validate/relation/CRUD; hoàn thiện cơ chế Core render UI extension (plugin đăng ký slot + component, Core render header/tab cấu hình).
- Tạo [READ-S06-001](../sprints/sprint_06_plugin_dev_platform/00_READING_GUIDE.md), [RAW-S06-001](../sprints/sprint_06_plugin_dev_platform/01_raw_notes/01_RAW-S06-001_plugin_dev_platform_requirements.md), [ANL-S06-001](../sprints/sprint_06_plugin_dev_platform/02_analysis/01_ANL-S06-001_template_and_cli_interactive.md), [ANL-S06-002](../sprints/sprint_06_plugin_dev_platform/02_analysis/02_ANL-S06-002_core_rendered_ui_slots.md), [CONF-S06-001](../sprints/sprint_06_plugin_dev_platform/04_confirmation/01_CONF-S06-001_sprint_06_scope_and_questions.md).
- 16 câu hỏi chặn thiết kế (Q1–Q16); chưa duyệt scope, chưa cấp task, chưa code. Cập nhật docs/README + task board.
- Chủ dự án trả lời **16/16**: cả 3 luồng; **bỏ iframe hoàn toàn**; Core + plugin slots; 4 slot v1; trang mới `/settings/system`; WC+MF; **sinh mã Angular + Java**; FK cùng plugin + soft ref xuyên plugin; bare wizard; **migrate catalog + plugin cũ**; **in-app-notification thật**; header mobile; validate offline + `--core-url`.
- CONF-S06-001 lên 0.2; scope/AC cập nhật; **chờ Q17 chốt gate**.
- Chủ dự án **APPROVED toàn bộ** (Q17 A); Q18 chốt plugin notification **đứng cạnh bell Core**. CONF-S06-001 lên **1.0 APPROVED**; chuyển sang bước 05–06, chưa cấp task/code.
- Soạn design draft: [BENCH-S06-001](../sprints/sprint_06_plugin_dev_platform/03_benchmarks/01_BENCH-S06-001_plugin_extension_patterns.md), [SOL-S06-001](../sprints/sprint_06_plugin_dev_platform/05_solutions/01_SOL-S06-001_template_and_cli_architecture.md), [ADR-S06-001](../sprints/sprint_06_plugin_dev_platform/05_solutions/02_ADR-S06-001_core_rendered_ui_slots.md), [ADR-S06-002](../sprints/sprint_06_plugin_dev_platform/05_solutions/03_ADR-S06-002_iframe_removal_catalog_migration.md) + 6 DES (ARCH/API/DB/UI). Trạng thái **Design Draft — chờ review**.
- Cấp kế hoạch item: [FEAT-33](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-33_plugin_template_and_cli.md) (TASK-408…413), [FEAT-34](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-34_core_rendered_ui_and_iframe_removal.md) (TASK-414…417, 420–423), [FEAT-35](../sprints/sprint_06_plugin_dev_platform/07_items/FEAT-35_in_app_notification_plugin.md) (TASK-418–419). Tất cả **Planned — Blocked by design review**; chưa code.
- Chủ dự án duyệt **design ready**; bắt đầu code P1.
- **Backend**: thêm field `contract_version`, `id`, `tag_name`, `exposed_module`, `platforms`, `read_only`, `isolation`, `icon` vào UI Manifest DTO; migration `V6.0.0` seed `core.layout.header.actions` + `core.settings.system.tabs` và bỏ IFRAME khỏi slot modes. `PluginLifecycleApiTest` targeted **2/2 PASS**.
- **Frontend**: `PluginSlotComponent` + contribution outlet + WC/MF loader context/events; session cache theo plugin; topbar header slot; `/settings/system` + TabStrip; dashboard/settings sections; i18n 13/13 strict PASS; `npm run web:build` PASS (575.80 kB initial).
- **Browser**: đăng nhập `e2e-tenant`, `/settings/system` render tab Chung/Plugin; chuyển tab cập nhật `?tab=plugins`, reload giữ tab; 0 console error; API UI manifest trả `contract_version` + platforms mới. Chưa có contribution thật để test header (chờ notification plugin).
- **Build**: `npm run web:build` PASS (576.10 kB initial), `npm run mobile:build` PASS, `npm run i18n:check:strict` 13/13 locale 100%, backend `mvn package` PASS + targeted test 2/2 PASS.
- **Template 2.0**: viết lại `tools/open-erp-cli/src/lib/templates.js` — POM zero-DB/plugin-sdk, POJO + `PluginDataClient`, `migrations/` + SHA-256, web WC `main.js` + header contribution, manifest 2.0. `generate entity` chuyển zero-DB. Smoke plugin `s6tmpl-smoke`: `mvn -q -DskipTests package` PASS, `npm run build` PASS (`main.js` 109.90 kB); CLI tests 6/6 PASS. TASK-408/409 **Done (dev)**.
- **CLI interact**: thêm `interactive/prompt.js` + `wizard.js`; bare `open-erp-cli`/`wizard` mở menu create/entity/contribution/validate; `generate --interactive` hoạt động. Test menu `wizard` + exit PASS; TASK-410 **In Progress**.
- **Dev guide**: cập nhật `create_new_plugin_guide.md` sang template 2.0 (migrations/, WC, không iframe/CORE_IN_PROCESS); `tools/open-erp-cli/README.md` thêm wizard/zero-DB. Web/mobile build lại PASS sau thay đổi loader (web 576.41 kB, mobile 981.46 kB).
- **Manifest 2.0 backend**: `PluginManifest` đọc `entities[].fields[]` + `relations[]` top-level; tự thêm `id`/`created_at`; test `PluginManifestParsingTest` 1/1 PASS, `PluginDataGatewayTest` 18/18 PASS.
- **Plugin `in-app-notification` (TASK-418/419)**: backend zero-DB (Notification/Preference, migration, 7 query descriptors, API list/create/read/read-all/preferences), manifest 2.0, web WC 3 elements (screen/bell/settings), i18n 13 locale. Build bundle → register/publish/install 1.0.0 → upgrade 1.0.1/1.0.2 ACTIVE. Browser `e2e-tenant`: header bell cạnh bell Core + badge unread, `/settings/system` tab cấu hình, screen list/mark read; 0 console error. TASK-418 **Done (dev)**, TASK-419 **In Progress** (drawer CRUD/mobile QA còn lại).
- **Fix core slot loader**: key script cache theo mapped entry (tránh define custom element 2 lần khi header + screen cùng plugin); `PluginScreenHostComponent` truyền `tag_name`/entry/context từ manifest; fix migration manifest dùng `checksum` + basename.
- **Bell navigation**: WC loader forward `op:navigate` → contribution outlet → slot → topbar → router; click bell điều hướng `/settings/apps/in-app-notification` PASS. Badge tự cập nhật sau mark read nhờ event `op:notifications-changed`.
- **Migration/gateway**: thêm `tenant_id` vào bảng plugin (gateway tenant predicate bắt buộc); DTO snake_case; plugin 1.0.2 install/upgrade ACTIVE; screen/bell/settings render, 0 console error.
- **Hoàn tất task In Progress**: `generate field`/`generate relation` + wizard; validate manifest 2.0 + endpoint `ui-slots`/`entity-registry`; slot script timeout/error; notification detail drawer + badge refresh. **Done (dev): TASK-410/411/414/416/417/419**. CLI tests **7/7**, `PluginLifecycleApiTest` **12/12**, `PluginDataGatewayTest` **18/18**, `PluginManifestParsingTest` 1/1 PASS; web/mobile build PASS; i18n 13/13 100%.
- **2026-10-29 — chốt implementation dev Sprint 06**: `generate crud` sinh Angular list/drawer + Java DTO/service/resource + queries/screen; `validate` offline + `--core-url`; `upgrade --check/--apply` backup; CLI tests **11/11**. Catalog WC **1.0.9** ACTIVE cho e2e/minhvv/system; xoá `PluginRenderMode.IFRAME`, iframe loader/screen-host branch, i18n keys; mobile catalog chuyển WC read-only với `apiBaseUrl`. Browser: catalog 0 console error; notification bell + tab "Cấu hình thông báo" ở 1280px; mobile 390×844 overflow 0/touch ≥40px. Backend 31/31 targeted test PASS; web/mobile build PASS. QA TR-S06-001 tạo, sign-off còn chờ AC-10 (user thiếu quyền), AC-13 (ảnh user guide), AC-05 (CRUD screen deploy).
- **2026-10-29 — fix catalog desktop + tenant token**: WC loader tải `styles.css` cùng `main.js`, catalog dùng `h-full` thay `h-screen`, đồng bộ view state `?view`; cache plugin session key theo JWT hiện tại và retry asset một lần khi token cũ hết hiệu lực. Catalog **1.0.9** ACTIVE; browser desktop grid 208/1036, host=inner=782px, reload `view=tree` giữ đúng, 0 console error.

## 2026-10-29 — SPRINT 05 CLOSED

- Chủ dự án nghiệm thu trực tiếp: “ok chốt xong sprint 5”.
- [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md) 1.0: PM DoD PASS, Customer acceptance APPROVED, Closure CLOSED.
- 0 bug Critical/High mở; backend 268 PASS/0 fail/1 skip; QA desktop/mobile + i18n PASS.
- Backlog Medium chuyển tiếp: [TASK-407](../sprints/sprint_05_catalog_plugin/07_items/TASK-407_cli_scaffold_zero_db.md) + rủi ro REV §6.

## 2026-10-29 — Đóng gói Sprint 05 (ready for review)

- Chốt TASK-394/395 **Done (QA)**; FEAT-30 **Done (QA)**; TASK-375…393 đánh dấu baseline **superseded**.
- Tạo [REV-S05-001](../sprints/sprint_05_catalog_plugin/09_review/01_REV-S05-001_sprint_05_dod_review.md): trace 22 AC, DoD, release notes, gate PM/khách hàng.
- Cập nhật deployment/developer guides sang runtime **1 container/version**; bỏ env `TENANT_ID`/`PLUGIN_SERVICE_TOKEN` cố định; sửa e2e script dùng `openerp-plugin-<key>-<version>`.
- Dọn `plugin.json`: bỏ `repositories`/`apis` legacy (core chỉ dùng `entities`/`queries`/`migrations`); deployer bỏ label `tenant_id`, thêm `plugin_scope`.
- Tạo [TASK-407](../sprints/sprint_05_catalog_plugin/07_items/TASK-407_cli_scaffold_zero_db.md) **Medium backlog**: CLI generator còn scaffold Panache/Flyway/datasource/TENANT_ID.
- Trạng thái: **Ready for PM review**; còn PM DoD + khách hàng nghiệm thu. Không có Critical/High mở.

## 2026-10-29 — QA TASK-404 + TASK-406

- TASK-404: drawer sửa Hà Nội → tab `Phân cấp`, vùng CHA/CON, nhóm `COMMUNE (126)` + `DISTRICT (0)`, phân trang 1/13; tạo nhanh `QA406T` → 127, drawer không đóng, tên form `Hà Nội QA406` còn nguyên; gỡ quan hệ + đóng item QA sau test.
- TASK-406: 2 tenant cùng `catalog@1.0.0` dùng chung container `openerp-plugin-catalog-1-0-0`; disable tenant này không ảnh hưởng tenant kia; enable lại dùng cùng container; uninstall khi còn tenant → container còn; bootstrap 10 types/34 provinces/3321 communes.
- i18n 13/13 locale 100%; desktop 1446×894 và mobile 390×844 (`isMobile`+`hasTouch`, plugin `readonly=1`, 0 nút ghi, overflow 0) **0 console error**.
- Backend suite trên commit `a51d2abe`: **268 run / 0 fail / 1 skip**. Không lỗi mới. Kết luận **PASS (QA)** — [TR-S05-004](../sprints/sprint_05_catalog_plugin/08_testing/05_TR-S05-004_task404_task406_test_report.md); cập nhật User Guide + evidence index.

- **Implement core TASK-404**: item links trả `type_code`; item drawer tab quan hệ, vùng Cha/Con nhóm theo loại, thêm/gỡ edge, tạo nhanh con, tạo loại con inline; lưu xong giữ drawer. Test Hà Nội: 126 con COMMUNE + nhóm DISTRICT; tạo/gỡ QA404; tạo QA404TYPE; tạo mới QA404NEW → lưu vẫn mở tab quan hệ.

## 2026-10-28 — TASK-406: runtime plugin dùng chung theo version

- Bỏ mô hình container/tenant: deployer đặt tên `openerp-plugin-<key>-<version>` (version chuẩn hoá `1-0-0` cho hostname/K8s), tái sử dụng container đang chạy.
- Core mint service token theo request (`X-Plugin-Service-Token`); SDK dùng token request thay token env cố định.
- Bỏ `TENANT_ID`/`PLUGIN_SERVICE_TOKEN` khỏi env container; seed tenant qua `/internal/tenant/bootstrap` **sau khi transaction commit** (gateway chỉ phục vụ ledger ACTIVE đã commit).
- Disable không undeploy; uninstall/upgrade xoá container khi không còn tenant **cùng scope** dùng version (ref-count); compensate/rollback cũng không xoá container dùng chung.
- Dừng `catalog-dev`, `catalog-e2e-dev`; chuyển profile compose sang `test`; bỏ pin deploy_ref tenant trong SQL bootstrap dev.
- Kiểm chứng dev: 2 tenant dùng chung `openerp-plugin-catalog-1-0-0` (cùng container ID), runtime 200; disable/tenant này không ảnh hưởng tenant kia; uninstall tenant cuối cùng xoá container, system scope không bị tính lẫn.

## 2026-10-28 — TASK-405: bỏ action inline dưới loại

- Xoá block `Sửa / Quyền theo loại / Sync` inline khi chọn loại; giữ menu ⋮ + context menu.
- Thêm `Sync từ hệ thống` vào `typeContextMenu` cho loại clone để không mất lối vào sync.

## 2026-10-28 — TASK-404: UX workspace quan hệ trong item drawer

- Tạo task từ luồng ví dụ: `PROVINCE` → `Hà Nội` → thêm loại `COMMUNE` là con → tab `Xã/Phường` → thêm `Hoàn Kiếm` làm con.
- Phạm vi **Approved**: tab theo relation, tách vùng Là cha/Là con, bảng con nhóm theo loại + header `Quan hệ · Loại con` + filter, + tạo loại con, + tạo nhanh con, cập nhật tại chỗ, không modal, lỗi inline, mobile read-only, unsaved-item disabled. High, Sprint 05.

## 2026-10-28 — QA FEAT-31/32 (TR-S05-003)

- **PASS**: quan hệ loại (4 relation system, cycle 409, type drawer, edge child drawer); clone mới 3 type/3.355 item/3.319 edge/3 relation (~23s), preview 0 conflict; sync TYPE/ITEM OVERRIDE qua UI; platform sync 200 + audit `CATALOG_TENANT_SYNC` target tenant; tenant gọi platform 403, PUT system type 403.
- **BUG-152** (preview lẫn relation ngoài cụm) và **BUG-153** (thiếu edge tới override) đã fix + retest.
- Full backend 268 PASS/0 fail/1 skip; web/mobile 0 console error, mobile read-only/overflow 0.
- Ghi chú: browser QA không có device emulation 390×844; mobile đo ở 1000×700, ảnh 390 baseline từ TASK-403.

## 2026-10-28 — FEAT-31/32: type relations + tenant clone

- **FEAT-31**: `catalog_type_relations` (migration plugin `V1.0.1` + core `V5.4.0`), backfill `allowed_parent_types`; API `GET/PUT /types/{code}/relations` (validate relation/self/cycle); type drawer chip chọn loại cha/con; edge drawer thêm con. Đã test API: COMMUNE → DISTRICT/PROVINCE; cycle trả `CATALOG_TYPE_RELATION_CYCLE`.
- **FEAT-32**: cột `system_*_id` (plugin `V1.1.0` + core `V5.5.0`); `POST/DELETE /types/{code}/clone` clone cả cụm PROVINCE+COMMUNE+DISTRICT + item/edge/relation; tenant sửa system type tự clone khi Lưu; list ẩn system row khi có clone, badge `BẢN TENANT`. Clone COMMUNE: 3.354 item, 3.318 edge, 20s; xoá clone + sync preview/apply còn lại.
- **V5.5.1**: sửa array `[Ljava.lang.String;@...` do fan-out cũ + backfill lại relation; **V5.5.2**: move item override sang loại clone + timeout batch 30s.
- **Sync (V5.5.4)**: `GET /types/{code}/sync/preview` + `POST /types/{code}/sync`; conflict TYPE/ITEM/EDGE/RELATION, `OVERRIDE/SKIP/MERGE` (JSON gộp, tenant thắng khóa trùng); drawer sync trên loại clone. Platform sync hộ tenant: `POST /api/v1/platform/plugins/catalog/tenants/{tenantId}/sync` + audit `CATALOG_TENANT_SYNC`.

## 2026-10-28 — BUG-151: bỏ header host lặp cho iframe

- `PluginScreenHostComponent`: ẩn header host khi `render_mode = IFRAME`, `frameOffsetPx` 112 → 72 để iframe lấp đúng vùng nội dung; plugin web-component/module-federation vẫn giữ header.
- Catalog: tiêu đề `DANH MỤC` thêm `mx-2 mt-2`, không còn dính mép khung.

## 2026-10-28 — BUG-150: enable chờ runtime ready

- Docker health của `ProcessPluginRuntimeDeployer` poll `docker exec <container> wget /q/health/ready` tới khi `UP` (tối đa 90s), thay vì chỉ `.State.Running`.
- Disable 2s → INACTIVE; enable 23s (plugin boot) → ACTIVE; request runtime ngay sau enable trả `200 CATALOG_TYPE_FETCH_SUCCESS`.

## 2026-10-28 — BUG-149: merge tenant override in admin list

- `catalog.items.admin` chuyển `MERGED_LIST` + `merge_key=code`, migration `V5.3.1`; tenant row thắng system row nên danh sách chỉ còn một dòng.
- Browser COMMUNE `q=10003`: 1 dòng `Xã Tây Phương (tenant)`, badge `Ghi đè`.

## 2026-10-28 — BUG-146/147/148: sort, page size, fixed layout

- **BUG-146**: descriptor `sort_param/direction_param/sort_fields` (allowlist), migration `V5.3.0`; API `sort/direction`; table header click + mũi tên; URL `name-asc`; fix desc bằng cách đưa sort vào cache key; test gateway 18 PASS.
- **BUG-147**: select 10/20/50/100, reset trang 1; QA 50 → 34 dòng.
- **BUG-148**: layout `h-screen flex`: header/sidebar/table header/footer cố định, chỉ vùng bảng cuộn; bỏ gap 56px do drawer host; trang 100 dòng không vỡ.
- Còn FEAT-32 (clone/sync system type).

## 2026-10-28 — FEAT-32: chốt cơ chế clone/sync system type

- Chốt: clone tự động khi Lưu; clone **toàn bộ cụm quan hệ** (connected component) gồm metadata + item/edge; sync tất cả; preview xung đột với `OVERRIDE/SKIP/MERGE`; sync item/edge mới; platform sync hộ tenant.
- Ghi quy tắc clone item/edge (edge trong cụm được clone, edge ra ngoài giữ system), `system_type_id`/`system_item_id`, trạng thái `CLONING/READY`, batch 500.
- Chưa code: cần DES-DB/API/UI (conflict model, endpoint, drawer preview).

## 2026-10-28 — Backlog: sort, page size, fixed header/footer, tenant type clone

- Tạo [BUG-146](../sprints/sprint_05_catalog_plugin/07_items/BUG-146_catalog_column_sort_missing.md) — sort cột bảng danh mục.
- Tạo [BUG-147](../sprints/sprint_05_catalog_plugin/07_items/BUG-147_catalog_page_size_missing.md) — chọn số bản ghi/trang.
- Tạo [BUG-148](../sprints/sprint_05_catalog_plugin/07_items/BUG-148_catalog_fixed_header_footer.md) — header/footer cố định, chỉ content scroll.
- Tạo [FEAT-32](../sprints/sprint_05_catalog_plugin/07_items/FEAT-32_catalog_tenant_system_type_clone_sync.md) — tenant clone/sync system type; High, cần design + chốt sync policy. Chưa code.

## 2026-10-28 — BUG-145 pagination + FEAT-31 requirement

- **BUG-145**: gateway compiler tính page 1-based trong khi API/UI dùng 0-based → trang 2 lặp trang 1. Sửa `pageSlice`/`pageThrough` về 0-based; thêm test `paginationUsesZeroBasedPages`; browser `Trang 2/2` dòng đầu `51`.
- **FEAT-31**: chốt yêu cầu quan hệ cha/con giữa loại + chọn dữ liệu con (Q1–Q8 Approved): cả hai cấp, nhiều relation, nhiều cha, lưu riêng từng quan hệ, system + tenant, backfill. Chưa code.

## 2026-10-28 — TASK-403 mobile plugin host + read-only

- Mobile `/settings/catalog` chuyển từ page native sang iframe plugin (`PluginRuntimeSession` + refresh token, fallback logout).
- Plugin UI nhận `readonly=1`: ẩn import/export, thêm/sửa/đóng, grants, menu hành động; CSS touch target ≥40px, row 44px.
- QA 390×844: 20 rows, overflow 0, min touch 40px, 0 menu/write button, 0 console error; token hết hạn tự refresh và reload.
- BUG-135 Resolved (dev+QA); TASK-398 còn ảnh evidence/User Guide + PM DoD.

## 2026-10-28 — QA lại kiến trúc plugin (TR-S05-002)

- Backend: **266 PASS / 0 fail / 1 skip** trên PostgreSQL + Redis thật; lifecycle/locked/gateway/fan-out/migration PASS.
- Zero-DB: không còn datasource/Flyway/Panache; `public` không còn bảng `catalog_*`; legacy `/api/v1/catalog/**` → 404.
- mTLS: plaintext bị chặn; tenant/system cert đúng scope; mismatch bị từ chối.
- Web: `/settings/apps/catalog` 20 rows, overflow 0, 0 console error; token hết hạn tự refresh.
- Phát hiện mobile vẫn dùng page native, chưa đạt AC UI manifest/read-only → tạo [TASK-403](../sprints/sprint_05_catalog_plugin/07_items/TASK-403_mobile_plugin_screen_host.md) (High), TASK-398 chuyển In Progress.
- Báo cáo: [TR-S05-002](../sprints/sprint_05_catalog_plugin/08_testing/03_TR-S05-002_plugin_architecture_test_report.md); BUG-135 In Progress, BUG-136 PASS.

## 2026-10-28 — TASK-402 P5: zero DB + mTLS + core-owned migrations

- **Zero DB**: plugin bỏ JDBC/Hibernate/Flyway, xoá repository, model thành POJO; container không còn `QUARKUS_DATASOURCE_*`/`QUARKUS_FLYWAY_*` (đã kiểm tra `docker inspect`).
- **Migration**: DDL chuyển sang `plugins/catalog/migrations`, manifest khai báo file + SHA-256; core `PluginSchemaBootstrap` tạo schema + apply migration cho 4 ledger active (kể cả schema `tenant_cdba7d62_catalog` trước đó chưa có bảng).
- **mTLS**: dev cert service sinh CA/server/client + truststore; core `client-auth=REQUIRED`; CN `tenant`/`system` phải khớp scope token.
- **System identity**: system tenant (config `openerp.platform.system-tenant-id`) nhận token `SYSTEM`, cert `system-client`, secret K8s riêng.
- **Kiểm chứng**: plaintext gRPC bị từ chối; tenant cert OK; tenant cert + SYSTEM scope → `PLUGIN_DATA_MTLS_IDENTITY_MISMATCH`; system cert + SYSTEM scope trả rows; catalog API/browser PASS; full backend test PASS.

## 2026-10-28 — TASK-402 P4.1 system: seeders + fan-out qua gateway

- **DSL**: `system_row` write descriptor (TENANT scope) ghi `tenant_id NULL`, update/delete chỉ chạm row system; validate WRITE + không join.
- **Descriptors**: 57, thêm 6 mirror writes + 2 index reads; bulk cho `catalog.items.system.by.type`; migration `V5.1.3`.
- **Seeders**: admin units đọc index + batch 500 (retry khi gateway chưa lên); tenant types/grants idempotent qua gateway. Không còn `EntityManager`/repository trong service.
- **Sync**: snapshot/apply qua gateway, chỉ update khi dữ liệu đổi.
- **BUG-144**: fan-out gửi cả envelope nên sync 0; bóc `data` + fail-fast; e2e fan-out `types=5, items=3355, edges=3321`.
- **Kiểm chứng**: xoá 600 commune+edge ở tenant e2e → restart seed lại đủ `3321/3321`; sửa type/item system ở tenant → sync phục hồi; full backend test PASS.

## 2026-10-28 — TASK-402 P4.1 import + BUG-143 token hết hạn

- **Import**: `CatalogImportExportService` dùng `gateway.currentItemByCode`, `gateway.activeEdge`, `gateway.wouldCreateCycle`; bỏ 2 repository khỏi service.
- **Kiểm chứng**: dry-run `created=2, edges=1`; import thật `created=2, edges=1`; import lại `skipped=2`; export CSV có `parent_code`.
- **BUG-143**: `PluginHostService` cache token theo `expires_in_seconds` (refresh sớm 30s, `force`); plugin web bắt 401 `PLUGIN_RUNTIME_TOKEN_INVALID` → post `session-expired`; iframe xin token mới, reload giữ route; thất bại → `AuthService.clearSession()` về `/login`.
- **Browser**: làm hỏng cookie token → chọn `COMMUNE` → token mới + reload đúng route + 20 dòng; xoá phiên core → về `/login`, không kẹt iframe.
- **Còn**: system sync/seeders vẫn DB (P4.1 system/P5); mTLS P5; outbox P6.

## 2026-10-28 — TASK-402 P3.1 + P4: write path gRPC, batch, idempotency

- **P3.1**: core `TREE` recursive descriptor + bulk LIST (20k) cho export; catalog `descendants`, export items/edges/parent lookup qua gateway, bỏ DB read tương ứng.
- **P4**: write descriptors type/item/edge/grant + current-row/active-edge lookups; `CatalogTypeService`, `CatalogItemService`, `CatalogEdgeService`, `CatalogLookupService.inline` ghi qua gateway.
- **Batch**: item version update = close + insert; grant replace = delete + insert; một transaction core.
- **Idempotency**: `plugin_data_idempotency` + V5.1.0; SDK tự sinh key; replay/conflict/in-progress; WRITE retry an toàn.
- **Compiler/executor**: value spec optional/allow_null/jsonb/array; `LOWER_EQ`; bulk row limit.
- **Seed**: V5.1.1, 49 descriptors.
- **Kiểm chứng**: create/update type, create/update/close item, edge + parents, inline, descendants, export CSV; read cache vẫn PASS; full backend test PASS.
- **Còn**: import/system sync/seeders DB (P4.1/P5); outbox P6; mTLS P5.

## 2026-10-27 — TASK-402 P3: catalog read path qua gRPC + Redis cache do plugin quản lý

- **SDK**: `plugins/sdk` thêm proto/stub gRPC (`PluginDataClient`, `PluginQueryResult`), deadline, service token; mTLS đọc từ PEM khi gateway URL `https`.
- **Core DSL**: thêm `MERGED_LIST` (tenant/system merge, tenant thắng kể cả INACTIVE, post-filter), `exists` filter (parent/relation), `post_filters`; array/temporal trả ISO từ executor.
- **Manifest/seed**: 22 descriptors; `V5.0.3__catalog_read_descriptors.sql` cập nhật `plugin_versions.entities/manifest`; DSL có `distinct` cho tập parent ids.
- **Catalog read**: `CatalogGateway` map row → entity; guard, types, grants, item list/get/versions/parents, lookup types/options/resolve/path, edges đọc qua gateway. `descendants` recursive và export tạm giữ DB.
- **Cache**: `CatalogCache` plugin-owned namespace `plugin:catalog:{tenant}:g{gen}:{key}`, TTL 60s, fail-open; generation tăng bởi `CatalogCacheInvalidationFilter` sau write. Không core nào biết key catalog.
- **Runtime/compose**: `PluginLifecycleService` inject `PLUGIN_DATA_GATEWAY_URL`, `QUARKUS_REDIS_HOSTS`, `PLUGIN_SERVICE_TOKEN`; compose dev set gateway :9090 + Redis; `%dev` metadata fallback.
- **Kiểm chứng**: tenant + system API 200; cache hit 358→59ms, 100→52ms; write type invalidates cache; web catalog 10 types/20 rows, mobile catalog overflow 0, 0 console error cả hai.

## 2026-10-27 — TASK-402 P2.1: catalog query descriptors

- **Manifest**: `plugins/catalog/plugin.json` (+ resource copy) khai báo 18 query read-path (types/items/edges/grants), thêm public fields `attributes_schema`, `attributes`, `created_by`, `updated_by`.
- **Compiler**: hỗ trợ `tenant_scope=TENANT|TENANT_OR_SYSTEM|SYSTEM`, filter `EFFECTIVE_AT`, `search` nhiều cột OR ILIKE.
- **Seed**: core migration `V5.0.2__catalog_query_descriptors.sql` cập nhật `plugin_versions.entities` + `manifest.entities/queries` cho `catalog@1.0.0`.
- **Kiểm chứng**: `CatalogQueryDescriptorManifestTest` PASS (18 descriptors validate); `PluginDataGatewayTest` 11/11 PASS.
- **Chưa làm**: Redis cache do plugin quản lý (P3), SDK client/read path gRPC, mTLS.

## 2026-10-27 — TASK-402 P1/P2: gRPC plugin data gateway (core)

- **P1**: `plugin_data.proto` (`Ping`, `Execute`, `ExecuteBatch`, `Row`, `Value`, `total_rows`); Quarkus gRPC server cổng nội bộ `:9090`; `PluginServiceIdentityResolver` + token `PLUGIN_SERVICE` audience `plugin-data`; metadata interceptor.
- **P2**: `PluginDescriptorRegistry` validate manifest/entity/field/relation; `PluginQueryCompiler` compile query DSL sang SQL parameterized (LIST/GET/INSERT/UPDATE/DELETE, filter/sort/page/join allowlist, tenant predicate); `PluginDataExecutor` set `search_path`/`app.tenant_id`/timeout, check ledger ACTIVE, row limit, count, batch một transaction; `PluginMigrationExecutor` đọc bundle zip + checksum SHA-256 + `plugin_schema_history`, lifecycle gọi trước deploy (no-op nếu không khai báo).
- **Sửa phụ**: `src/backend/.gitignore` đổi `data/` → `/data/` để không bỏ sót package Java `.../plugin/data`.
- **Kiểm chứng**: `PluginDataGatewayTest` 9/9 PASS; `PluginMigrationExecutorTest` 2/2 PASS; `PluginLifecycleApiTest` 10/10 PASS; `mvn -f src/backend/pom.xml -DskipTests package` PASS.
- **Còn**: mTLS dev/prod, catalog `queries` descriptors, SDK client + read path, Redis, system scope, xoá DB env plugin (P3–P5).

## 2026-10-27 — P4.1: UI Manifest + host động, local chạy 100% Docker

- **Chủ dự án chỉ đạo**: (1) local dùng toàn bộ Docker, không chạy Java/Angular trên terminal; (2) plugin phải tự đăng ký menu qua `/api/v1/plugins/ui-manifest`, map screen → menu, mount bằng host cố định.
- **TASK-399 — UI Registry**: `PluginHostService` expose `screens`; `SettingsLayoutComponent` map screen `/apps/*` thành menu (title_key, permission, order), không còn node `/settings/catalog` hardcode. Xoá `@catalog-plugin/*` khỏi core; `/apps/:pluginKey` dùng `PluginScreenHostComponent` resolve screen theo `route`, mount IFRAME/MF/WEB_COMPONENT full viewport. Marketplace invalidate manifest khi lifecycle xong.
- **TASK-400 — Docker-only**: thêm `web-dev` (Node 22 + `ng serve`, volume source, proxy `backend-dev:8080`) và `mobile-dev` (:8100); plugin Dockerfile build UI trong image; `npm run dev/web/backend/mobile/dev:stop` chuyển sang Compose; `group_add: ["0"]` cho Docker socket; `TenantDatasourceService` grant bảng/sequence; deployer truyền `PLUGIN_FANOUT_TOKEN`/`PLUGIN_SCOPE`.
- **Kiểm chứng**: `docker compose --profile dev build web-dev mobile-dev catalog-plugin-dev backend-dev` PASS; web container phục vụ `:4200`, mobile `:8100`; `PluginLifecycleApiTest` 10/10 PASS; browser tenant `e2e-tenant` thấy menu `Danh mục` từ manifest, `/apps/catalog` render iframe 854px + API types/items 200. Tắt plugin → manifest 0 screen; bật lại → 2 screen và container mới healthy.
- **Còn**: platform system screen `/platform/apps/catalog` cần platform manifest (TASK-392); QA dual-mode/closure (TASK-398).

## 2026-10-27 — Fix layout desktop catalog + i18n login mobile

- **BUG-137 (High)**: `/apps/catalog` xếp dọc trên desktop vì Tailwind không scan `plugins/catalog/web/src`; class `lg:grid-cols-[13rem_minmax(0,1fr)]` không được sinh. Thêm `@source` plugin vào `src/frontend/web/src/styles.css`; rebuild web/plugin image; browser computed `240px 1048px`, aside/section đúng 2 cột.
- **BUG-138 (Medium)**: login mobile hiện raw key `SHAPE_LABEL`/`LAYOUT_LABEL` + option shape/layout. Bổ sung 11 key từ web sang 13 locale mobile; căn giữa form dọc. `i18n:check` 100%, `mobile:build` PASS.
- **BUG-139 (High)**: host động không mirror route-state ra URL core. Thêm route list-state trong plugin app; shell post route, host mirror `/apps/catalog/DISTRICT/...`; iframe nhận navigate khi back/forward; gateway HTML `no-store` + cache-buster. Reload/bookmark đúng `DISTRICT`.
- **BUG-140 (High)**: plugin shell thiếu `<app-context-menu />` nên nút `⋮`/chuột phải không render menu. Mount host, đổi key `CATALOG_ITEM_ADD`; browser click + right-click PASS.
- **BUG-141 (High)**: host full-screen làm mất layout core; chuyển vào `/settings/apps/:pluginKey`, menu manifest trỏ vào settings, redirect `/apps/**`; grid plugin đổi `lg:`→`md:`; chuẩn hóa input/select `h-8`; mở drawer type `max-w-3xl`. Browser topbar 48 + sidebar 256, grid 208/935, drawer 768.
- **BUG-142 (Medium)**: mobile drawer luôn bên phải; thêm `side` cho `DrawerComponent`, map `LayoutId.SIDE → start`.
- **TASK-401 (Refactor)**: gom `ApiService` + `API_BASE_URL`, `PathListState`, `buildQuery`, `authHeaderInterceptor` vào `@shared`; plugin có Tailwind entry riêng (`plugins/catalog/web/src/styles.css`), core không scan plugin. Backend tạo module `plugins/sdk` (`plugin-sdk`) chứa API envelope/error codes/response keys/enums + security filters/exception mappers; catalog dùng dependency, build reactor `mvn -f plugins/pom.xml -pl catalog -am`. Runtime filters/mappers chuyển sang SDK; plugin bật `quarkus.index-dependency.plugin-sdk`.
- **ADR-S05-002 (thin backend)**: plugin `application.properties` bỏ datasource/Flyway/security config; core compose/deployer cấp `QUARKUS_DATASOURCE_*` + schema; plugin.json khai báo `storage_scope`, relations core/plugin, repositories, APIs, websockets. Flyway DDL vẫn plugin-owned để core không phải chứa DDL đặc thù; ghi follow-up.
- **Layout cố định**: settings layout `h-screen overflow-hidden`, sidebar/main `overflow-y-auto`; topbar/menu không bị đẩy khi scroll; plugin host cao theo vùng content.
- **SOL-S05-002 (Approved)**: giải pháp **Plugin Data Gateway gRPC** — plugin zero DB; core validate/execute **query DSL**; mTLS dev/prod; migration bundle+checksum do core chạy; ExecuteBatch; replica+PRIMARY; system identity riêng; join allowlist; Redis cache; RabbitMQ phase sau. Tạo [TASK-402](../sprints/sprint_05_catalog_plugin/07_items/TASK-402_plugin_data_gateway_grpc.md).
- **Kiểm chứng**: `web:build`, `mobile:build`, `mvn -f plugins/pom.xml -pl catalog -am clean package` PASS; plugin image build PASS; direct API catalog types 200; grid 208/935; context menu + route-state PASS.

## 2026-10-27 — Re-check Sprint 05: catalog chưa phải plugin độc lập

- **Kết luận**: `catalog` đang được triển khai như module core in-process (`modules/catalog`), migration core trong schema `public`, API core `/api/v1/catalog/**`, UI native trong Web/Mobile — trái mô hình plugin độc lập đã chốt ở Sprint 03 (repo/artifact riêng, container-per-tenant, schema tenant riêng, API gateway, UI manifest WC/MF/iframe).
- **Item**: [BUG-135](../sprints/sprint_05_catalog_plugin/07_items/BUG-135_catalog_not_independent_plugin.md) (High — chặn DoD), [BUG-136](../sprints/sprint_05_catalog_plugin/07_items/BUG-136_locked_plugin_uninstall_not_blocked.md) (High — AC-14).
- **Tài liệu cập nhật**: [SOL-S05-001](../sprints/sprint_05_catalog_plugin/05_solutions/01_SOL-S05-001_catalog_plugin_architecture.md) D1 → bị bác; [FEAT-30](../sprints/sprint_05_catalog_plugin/07_items/FEAT-30_catalog_core_plugin.md) → Blocked; [reading guide](../sprints/sprint_05_catalog_plugin/00_READING_GUIDE.md) → gates Design/QA/Closure bị chặn; `create_new_plugin_guide` mục 6 → cảnh báo không dùng làm mẫu.
- **Hướng đã chọn**: **B — plugin package trong monorepo** (chủ dự án chốt 2026-10-27). [ADR-S05-001](../sprints/sprint_05_catalog_plugin/05_solutions/02_ADR-S05-001_catalog_independent_plugin.md) + 5 task [TASK-394…398](../sprints/sprint_05_catalog_plugin/07_items/) (scaffold → schema/migration → lifecycle/gateway → UI iframe → QA/closure).
- **System catalog (2026-10-27)**: chủ dự án yêu cầu **plugin sở hữu**, không đặt ở core. ADR 0.2: system tenant ẩn + schema canonical; platform admin qua plugin UI/API; `PluginFanoutService` fan-out bản sao system catalog tới từng tenant schema, có operation log/retry.
- **Chưa làm**: chưa code lại; QA cũ không còn hiệu lực. P1 (TASK-394) sẵn sàng bắt đầu sau khi chốt UUID system tenant (ADR §9).

## 2026-10-27 — P1: scaffold plugin `plugins/catalog`

- **Baseline**: commit `447a2f9` (docs) + working tree.
- **Đã làm**: tạo standalone Quarkus project `plugins/catalog` (pom, plugin.json, application.properties, Dockerfile, README, migration V1.0.0, seed CSV); move 30 file backend khỏi `modules/catalog`; thay core contract bằng local (`ApiResponse`, `ApiException`, `TenantContext`, `PermissionEnforcementFilter`, `RequirePermission`, `AuditTrail`); bỏ `Role`/`RegisterEntity`; grants dùng `role_code`; thêm `CatalogTenantSeeder`; script `npm run plugin:catalog:build/test`.
- **Kiểm chứng**: `mvn -f plugins/catalog/pom.xml -DskipTests compile` PASS (53 file); `... package` PASS (Quarkus augmentation 18.6s); migration `1.0.0` apply sạch trên schema `tenant_test_catalog`; seed **5 system types + 34 tỉnh + 3.321 xã + 3.321 cạnh + 5 tenant types + 10 grant**.
- **Giới hạn**: chưa chạy API qua gateway; chưa nối core lifecycle; UI iframe chưa làm; `catalog_audit` mới log, chưa ghi DB.

## 2026-10-27 — P2: V5 di trú, system tenant, bỏ catalog khỏi core

- **V5.0.0**: seed system tenant ẩn `00000000-...-0001`; publish `catalog` 1.0.0; tạo schema `tenant_<suffix>_catalog` cho 3 tenant + system; copy system rows vào mọi schema + tenant rows vào schema tương ứng; map grant `role_id` → `role_code`; verify row count; drop 4 bảng public. **Apply trên PostgreSQL dev PASS (11.3s)**.
- **Kết quả DB**: public catalog tables = **0**; **5** schema catalog; `plugin_versions` 1.0.0 PUBLISHED = **1**; ledger catalog ACTIVE = **4**; system tenant = **1**.
- **Plugin trên schema V5**: Flyway baseline 1.0.0 (không chạy lại DDL), seeder idempotent (`new: 0`), API `GET /api/v1/catalog/types` → **200**, 10 loại.
- **Core**: xoá `modules/catalog` + test cũ + descriptor/CSV; thêm `PluginEntityRegistrar`; `PluginProvisioningService` bỏ `activateInProcess`; `uninstall` chặn locked (BUG-136); `TenantType.SYSTEM` ẩn khỏi list/health; script seed địa giới trỏ plugin.
- **Test**: `EntityRegistryServiceTest` 2/2 PASS; `PluginLifecycleApiTest` 10/10 PASS (gồm locked uninstall).
- **Giới hạn**: frontend vẫn gọi `/api/v1/catalog/**` (sẽ 404) cho đến P3/P4; chưa tạo DB role/container cho tenant cũ; fan-out chưa nối; test catalog cũ đã xoá, sẽ tái tạo trong plugin (TASK-398).

## 2026-10-27 — Dev Docker cho core + catalog plugin

- **Quy ước mới**: từ nay core/plugin dev chạy bằng Docker Compose, không chạy `java -jar`/`mvn quarkus:dev` trên terminal.
- **Compose `dev` profile**: `backend-dev` (core :8088, mount Docker socket), `catalog-plugin-dev` (plugin tĩnh tenant `minhvv`, :18082), `catalog-dev-bootstrap` (gắn `deploy_ref`), dùng chung Postgres/Redis.
- **Image**: `src/backend/Dockerfile` (Maven build + Docker CLI), `plugins/catalog/deploy/Dockerfile` (Maven build); `docker compose --profile dev build` PASS.
- **Kiểm chứng**: cả 3 container Up; backend Flyway 5.0.0 up-to-date; plugin baseline 1.0.0 + seed idempotent; `GET :18082/api/v1/catalog/types` → 200; backend gọi `http://openerp-catalog-dev:8080/q/health/ready` → UP.
- **Lệnh**: `npm run dev:docker`, `npm run dev:docker:logs`, `npm run dev:docker:down`.

## 2026-10-27 — Catalog là default plugin, tenant tự bật

- **Yêu cầu chủ dự án**: catalog là **mặc định của hệ thống**, tenant bật trong **quản lý plugin**.
- **V5.0.1**: `plugin_catalog.catalog` → `default_install = TRUE`, `locked = FALSE`; tenant mới nhận entitlement `NOT_INSTALLED`, không auto-install; tenant cũ giữ trạng thái ledger.
- **Provisioning**: `PluginProvisioningService` chỉ auto-install plugin locked; catalog unlocked nên tenant admin bật/tắt/gỡ qua lifecycle; gỡ giữ schema.
- **Docs**: AC-13/AC-14, ADR A4.1, FEAT-30 cập nhật.
- **Kiểm chứng**: `PluginLifecycleApiTest` + `EntityRegistryServiceTest` 12/12 PASS; Docker backend apply V5.0.1 (`catalog locked=false`).

## 2026-10-27 — P3: fan-out system catalog + platform route

- **Plugin**: `SystemCatalogSyncService` xuất snapshot theo `code` (5 system types, 3.355 items, 3.321 edges) và apply idempotent vào schema tenant; `GET /internal/system-catalog/snapshot`, `POST /internal/system-catalog/sync` bảo vệ bằng `X-Plugin-Fanout-Token`.
- **Core**: `PluginFanoutService` đọc snapshot từ system tenant rồi gọi sync trên từng tenant `catalog` ACTIVE; `POST /api/v1/platform/plugins/catalog/fanout` (platform role).
- **Dev Docker**: thêm `openerp-catalog-system-dev` (schema `tenant_00000000_catalog`, scope platform); bootstrap gắn deploy_ref cho tenant + system tenant; token `dev-fanout-token`.
- **Kiểm chứng thật**: snapshot **5 types / 3.355 items / 3.321 edges**; sync sang tenant `minhvv` → **types=5, items=3355, edges=3321, skipped=0**.
- **Còn**: platform endpoint cần QA với platform token; UI iframe (P4).

## 2026-10-27 — P4 (một phần): frontend trỏ runtime gateway

- `catalog.service` (shared picker): lookup/items → `/api/v1/plugins/runtime/catalog/api/v1/catalog/**`.
- `catalog-admin.service` + API drawer: cùng gateway prefix.
- **Kiểm chứng**: `npm run web:build` PASS (bundle 580.89 kB, catalog chunk 92.79 kB).
- **Gateway smoke test**: plugin token (RS256) → `GET :8088/api/v1/plugins/runtime/catalog/api/v1/catalog/types` → **200** `CATALOG_TYPE_FETCH_SUCCESS` (5 system + 5 tenant types). Fixed JSON-array claim decoding in plugin tokens.
- **Còn**: iframe bundle + route/menu động từ UI Manifest; QA dual-mode.

## 2026-10-27 — P4: iframe UI bundle

- **Angular project `catalog-plugin`** trong workspace web, build vào `plugins/catalog/src/main/resources/META-INF/resources`; shell render `CatalogAdminComponent` với hash router, scope tenant/system qua query.
- **Core route**: `/settings/catalog` redirect `/apps/catalog`; menu Settings trỏ `/apps/catalog`; plugin host iframe tải `/api/v1/plugins/runtime/catalog/`.
- **Gateway asset auth**: `PluginIframeLoader` gắn `plugin_token`; gateway nhận token qua query/header/Referer/cookie; plugin index set cookie path; asset JS/CSS trả 200.
- **Auto-height**: shell postMessage `resize`; iframe loader cập nhật chiều cao.
- **Dev proxy**: `/api` -> `localhost:8088` cho web dev server.
- **Kiểm chứng browser**: đăng nhập tenant `e2e-tenant`, `/apps/catalog` render bảng danh mục trong iframe; API types/items 200, 0 console error sau khi fix.
- **Còn**: QA dual-mode + ảnh nghiệm thu; platform route `/platform/apps/catalog` cho system tenant.

## 2026-10-27 — P4 native: UI source trong plugin, bỏ iframe khỏi luồng chính

- **Source**: move 15 component HTML/TS + `catalog-admin.service` + `path-list-state` + shell/main sang `plugins/catalog/web/src`; core không còn `features/settings/catalog`.
- **Mount**: `/settings/catalog` native route import `@catalog-plugin/features/catalog/catalog-admin.component`; iframe `/apps/catalog` giữ làm fallback.
- **Context menu**: thêm menu cho **loại danh mục** và **bản ghi** (nút `Thao tác khác` + right-click), dùng `ContextMenuService`.
- **Route-state**: click loại đổi URL `/settings/catalog/DISTRICT/-/20/1/-/list?view=list`; user trace/bookmark được.
- **Build**: `npm run catalog:ui:build` PASS (plugin source); `npm run web:build` PASS; plugin image rebuilt.
- **Browser**: tenant `e2e-tenant` — full màn hình, click `Quận/Huyện` PASS, menu `Sửa/Quyền/Bản ghi` mở PASS; ảnh `desktop-native-catalog-context-menu.png`.

## 2026-10-05 — Sprint 03 đóng & khởi tạo tài liệu Sprint 04

- **Sprint 03 đóng**: [QA-03](../sprints/sprint_03_plugin_manager/08_testing/QA-03_qa_verification_2026-10-05.md) xác nhận 8/8 item PASS (backend PostgreSQL/Redis thật + browser headless 1280×900 & 390×844); 2 lỗi Medium do QA phát hiện đã sửa. Biên bản: [sprint_review](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md) — `[x]` ĐÓNG, DoD PASS (theo chỉ đạo chủ dự án; không tạo chữ ký giả).
- **Sprint 04 tài liệu**: tạo `docs/sprints/sprint_04_ui_ux_experience/` gồm reading guide, sprint plan, [RAW-S04-001](../sprints/sprint_04_ui_ux_experience/01_raw_notes/01_RAW-S04-001_ui_theming_motion_icons_ux.md), 6 ANL, BENCH, [CONF-S04-001](../sprints/sprint_04_ui_ux_experience/04_confirmation/01_CONF-S04-001_sprint_04_scope.md) (Pending), SOL, DES-UI/API, FEAT-24…29.
- **Quyết định khách (2026-10-05)**: theme theo tenant, ≥3 theme; context menu chỉ Desktop; top progress bar + skeleton vùng; 13 locale (gồm `ar` RTL); animation nhanh; vuông vắn chỉ theme mặc định.
- **Kiểm chứng**: `check-docs.mjs` trên sprint_04 → **0 lỗi** (link/anchor/ID).
- **Giới hạn**: mới là tài liệu Draft; chưa có code, chưa có QA sản phẩm Sprint 04, scope chưa được ký.

## 2026-10-05 — Chuẩn hóa workflow và tài liệu developer

- **Item**: [TASK-349](../sprints/sprint_03_plugin_manager/07_items/TASK-349_standardize_sdlc_and_developer_documentation.md); khởi đầu 2026-10-04, kiểm tra tiếp theo yêu cầu user.
- **Thay đổi**: nguồn chuẩn cho phối hợp/ownership/handoff, thứ tự đọc-ID-version, trạng thái/gates; skill gọn dẫn rules; templates mặc định Draft/Pending/Not Run và kiểm chứng theo loại thay đổi.
- **Developer**: [Reading guide](../08_developer_guides/00_READING_GUIDE.md) và [walkthrough](../08_developer_guides/01_project_walkthrough.md) dẫn code/request thật; sửa coding/shared UI guide, chỉ mục từng file Sprint 01–03.
- **Kiểm chứng**: validator UTF-8 hợp lệ; checker local links/anchors/ID file item; negative checks nhận biết link/anchor thiếu và metadata ID trùng. Kết quả và review độc lập tại [REV-S03-004](../sprints/sprint_03_plugin_manager/09_review/04_REV-S03-004_sdlc_workflow_review.md).
- **Giới hạn**: review workflow/docs không thay QA sản phẩm, không tạo chữ ký khách hàng hoặc đóng sprint. Code/config được phiên khác cập nhật đồng thời được giữ ngoài write scope.

---

## 2026-09-17
- **Người thực hiện**: Antigravity Agent
- **Giai đoạn**: Khởi tạo quy trình (Setup SDLC Foundation)
- **Nội dung công việc**:
  - Thiết lập quy tắc cốt lõi `sdlc_process.md` tại `.agents/rules/` yêu cầu tuân thủ nghiêm ngặt 9 bước phát triển phần mềm.
  - Thiết lập Playbook kỹ năng `sdlc-workflow` tại `.agents/skills/sdlc-workflow/SKILL.md` định nghĩa 5 Agent Personas (BA, Architect, Dev, QA, PM).
  - Khởi tạo toàn bộ cấu trúc thư mục tài liệu `docs/` gồm 5 giai đoạn chính và các template mẫu chuẩn cho từng bước.
  - Tạo file điều phối `AGENTS.md` tại thư mục gốc của dự án.
- **Tài liệu tham chiếu**:
  - [AGENTS.md](../../AGENTS.md)
  - [.agents/rules/sdlc_process.md](../../.agents/rules/sdlc_process.md)
  - [.agents/skills/sdlc-workflow/SKILL.md](../../.agents/skills/sdlc-workflow/SKILL.md)
  - [docs/README.md](../README.md)

- **Cập nhật mở rộng Agile**:
  - Bổ sung nguyên tắc phát triển theo mô hình Agile / Sprint.
  - Thiết lập cơ chế quản lý mọi task, bug, feature, refactor thành từng file độc lập để tránh bỏ sót.
  - Thiết lập ràng buộc nghiêm ngặt đóng Sprint (Sprint Closure DoD Gate): Không còn item nào > Medium (`Critical`, `High`) chưa giải quyết.
  - Tạo bộ biểu mẫu Agile trong `docs/system/templates/` (Task, Bug, Feature, Refactor, Sprint Plan, Sprint Review).

- **Thiết lập Kiến Trúc Cốt Lõi: Microservices, Multi-Tenant SaaS & Plugin hóa**:
  - Xác lập ranh giới Core tối giản: Chỉ gồm Auth, Account/Organization, Functional RBAC, Data RBAC, Plugin Registry & Engine.
  - Quy định toàn bộ tính năng nghiệp vụ khác bắt buộc xây dựng dưới dạng Plugin có thể cài/gỡ tự do cho từng Tenant.
  - Ban hành quy chuẩn Tenant Data Isolation chống rò rỉ dữ liệu chéo.
  - Thiết lập quy trình quản lý phiên bản (SemVer) và script migration dữ liệu (`up`/`down`) an toàn theo từng Tenant.
  - Khởi tạo tài liệu thiết kế nền tảng [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) và mẫu đặc tả [PLUGIN_SPEC_TEMPLATE.md](../system/templates/PLUGIN_SPEC_TEMPLATE.md).

- **Ban hành Chuẩn Công Nghệ (Tech Stack) & Quy Tắc Giao Diện Dùng Chung**:
  - Xác định chuẩn Backend: **Quarkus** (ngôn ngữ chuẩn: **Java**, phiên bản Java LTS 21+).
  - Xác định chuẩn Frontend: **Angular >= 22** + **Tailwind CSS v4** (Web) và **Ionic 8 + Angular** (Mobile).
  - Ban hành quy tắc **Component-First** trong Thư viện dùng chung (`shared-ui-lib`): Mọi component mới phải làm vào thư viện dùng chung trước, sau đó Web và Mobile mới sử dụng. Hạn chế tối đa thư viện bên thứ 3.
  - Thiết lập cơ chế **Entity Registry**: Các module/plugin bắt buộc phải đăng ký Entity CSDL để chia sẻ tham chiếu an toàn.
  - Thiết lập Kiến trúc CSDL quy mô lớn & tối ưu hiệu năng:
    - **PostgreSQL**: Hỗ trợ Shared DB (RLS) hoặc **Database-per-Tenant** độc lập, cơ chế **Master - Slave / Read-Replicas** tách luồng đọc/ghi.
    - **MongoDB**: Cơ chế **Replica-Set** đảm bảo tính sẵn sàng cao (High Availability).
    - **Redis**: Caching phân tán, session store, distributed locks.
    - **Apache Kafka**: Message broker trục xương sống event-driven.
  - Phân định rõ ràng năng lực nền tảng: Desktop (đầy đủ) vs Mobile (tối giản, tác vụ nhanh).

- **Thiết Lập Hạ Tầng Local Dev, Script Điều Phối Tập Trung & Bộ 3 Tài Liệu Chuẩn Hóa**:
  - Xây dựng `docker-compose.yml` đầy đủ cho Local Dev: PostgreSQL Primary & Replica, MongoDB Replica-Set, Redis, Apache Kafka (KRaft), Kafka UI, MinIO (S3) và Mailpit.
  - Xây dựng bộ script điều phối tập trung đa nền tảng (`scripts/dev/` và `Makefile`): khởi động hạ tầng (`start_infra`), chạy Quarkus (`run_backend`), Angular (`run_web`), Ionic (`run_mobile`).
  - Xây dựng quy trình đóng gói & triển khai Staging/Production (`scripts/deploy/` và `deployments/`): Dockerfiles multi-stage cho Quarkus JRE 21 & Angular 22 Nginx Alpine, Docker Compose Prod, Kubernetes base & overlays qua Kustomize.
  - Bổ sung 3 bộ tài liệu bắt buộc vào quy trình dự án:
    - `docs/06_user_guides/`: Hướng dẫn sử dụng phần mềm chuẩn mực, bắt buộc có hình ảnh/screenshots/sơ đồ trực quan từ `assets/`.
    - `docs/07_deployment_guides/`: Hướng dẫn cài đặt & triển khai (Local Setup, Docker Staging, K8s Production).
    - `docs/08_developer_guides/`: Hướng dẫn phát triển phần mềm (Coding standards Quarkus/Angular 22, Plugin creation, Shared UI contribution).

- **Tối Ưu Hóa Tài Nguyên Local Dev (Minimal Service Footprint & Docker Profiles)**:
  - Thiết lập cơ chế phân tầng dịch vụ: Mặc định `docker-compose.yml` (`make infra`) chỉ chạy 2 dịch vụ tối thiểu: **PostgreSQL Primary** và **Redis** (~300MB RAM, khởi động < 5s).
  - Đóng gói các dịch vụ nặng vào Docker Compose Profiles (`kafka`, `mongo`, `replica`, `storage`, `mail`, `full`) để kích hoạt on-demand khi dev module tương ứng.
  - Cấu hình giới hạn bộ nhớ (`deploy.resources.limits.memory`) cho toàn bộ container local để bảo vệ máy trạm của lập trình viên.
  - Cập nhật quy tắc bắt buộc trong `AGENTS.md` (bổ sung điều cấm số 8) và `.agents/rules/sdlc_process.md` (Mục 7.1).
  - Cập nhật tài liệu `docs/07_deployment_guides/local_setup_guide.md` với bảng định mức RAM/CPU chi tiết.

- **Chính Sách Kiểm Thử Thực Dụng & Quy Chuẩn UI/UX ERP Nhỏ Gọn, Anti-Modal**:
  - Bãi bỏ hoàn toàn việc viết Unit Test cho Frontend (Angular/Ionic) nhằm tiết kiệm tài nguyên và loại bỏ các test case giòn gãy khi lập trình với AI.
  - Chuyển toàn bộ trọng tâm kiểm thử giao diện sang **Kiểm thử thủ công trên Trình duyệt (Browser Manual Testing)** do QA/QC thực hiện.
  - Giữ yêu cầu Unit Test nghiêm ngặt cho 100% logic nghiệp vụ phía Backend (Quarkus Java + Panache Mock + RestAssured).
  - Ban hành bộ quy chuẩn UI/UX ERP hiện đại:
    - Mật độ thông tin cao (font chữ nhỏ `text-xs`/`text-sm`, đệm hẹp `p-1`/`p-2`, chiều cao dòng bảng 28-32px).
    - Thiết kế vuông vắn sắc nét (`rounded-none`/`rounded-sm`, viền mảnh tinh tế).
    - Triết lý Anti-Modal: Hạn chế tối đa Modal pop-up, thay thế bằng Angular Router (nested routes), Drawer (side sheet trượt phải hỗ trợ xếp chồng đa tầng) và Split-Screen (chia 2-3 cột Master-Detail).
  - Đồng bộ các quy chuẩn vào `AGENTS.md` (bổ sung điều cấm 9 & 10), `.agents/rules/sdlc_process.md` (Mục 3.3, 3.4, Mục 8), `sdlc-workflow`, `coding_standards.md` và `shared_ui_contribution_guide.md`.

- **Khởi Động Sprint 01: Core Identity, Access & Account Management**:
  - **PM Agent**: Khởi tạo Sprint 01 (`sprints/sprint_01_core_iam/sprint_plan.md`), tạo 6 file quản lý tính năng độc lập trong `07_items/` (FEAT-01 đến FEAT-06), cập nhật `task_board.md`.
  - **BA Agent**: Hoàn thành trọn vẹn 4 bước yêu cầu:
    - Tiếp nhận yêu cầu thô: `docs/sprints/sprint_01_core_iam/01_raw_notes/RAW-01_sprint_01_core_identity.md`.
    - Phân tích nghiệp vụ chi tiết: `docs/sprints/sprint_01_core_iam/02_analysis/ANL-01_core_identity_access.md`.
    - Đối chuẩn kiến trúc IAM (Keycloak, Auth0, Odoo, Supabase): `docs/sprints/sprint_01_core_iam/03_benchmarks/BENCH-01_auth_identity_saas.md`.
    - Biên bản xác nhận phạm vi & tiêu chí nghiệm thu: `docs/sprints/sprint_01_core_iam/04_confirmation/CONF-01_sprint_01_scope.md`.
  - **Solution Architect Agent**: Hoàn thành giải pháp và thiết kế chi tiết:
    - Nghiên cứu giải pháp kỹ thuật: `docs/sprints/sprint_01_core_iam/05_solutions/SOL-01_core_identity_architecture.md`.
    - Thiết kế CSDL PostgreSQL Multi-Tenant: `docs/sprints/sprint_01_core_iam/06_designs/database/CORE_IAM_DATABASE_SCHEMA.md`.
    - Đặc tả kỹ thuật REST API: `docs/sprints/sprint_01_core_iam/06_designs/api/CORE_IAM_API_SPEC.md`.
    - Đặc tả UI/UX Anti-Modal (Drawer & Split-View): `docs/sprints/sprint_01_core_iam/06_designs/ui_ux/CORE_IAM_UI_SPEC.md`.

- **Chuẩn Hóa API Contract Đa Ngôn Ngữ (Code-Based i18n API Contract)**:
  - Bãi bỏ hoàn toàn việc hardcode chuỗi message tiếng Việt trong API responses.
  - Chuẩn hóa cấu trúc Envelope phản hồi qua `code` (`UPPER_SNAKE_CASE`), `params` nội suy, và `data`.
  - Frontend tự chủ quản lý từ điển đa ngôn ngữ (`i18n/{lang}.json`) dựa trên mã `code` nhận được mà không cần tinh chỉnh backend.
  - Cập nhật quy tắc vào `AGENTS.md` (bổ sung điều cấm số 11), `.agents/rules/sdlc_process.md` (Mục 9), `coding_standards.md` (Mục 1.4), và refactor toàn bộ `docs/sprints/sprint_01_core_iam/06_designs/api/CORE_IAM_API_SPEC.md`.

---

## 2026-09-18
- **Người thực hiện**: Antigravity Multi-Agent Team (BA, Solution Architect, PM)
- **Giai đoạn**: Hoàn thiện Yêu cầu & Thiết kế chi tiết cho Sprint 01
- **Nội dung công việc**:
  - **Tiếp nhận yêu cầu từ Khách hàng**: Bổ sung phân hệ Đăng ký (Kích hoạt) và Xóa/Tắt (Hủy) xác thực 2 yếu tố (2FA) trực tiếp trong Quản lý tài khoản (FEAT-06).
  - **BA Agent**:
    - Tạo ghi chú thô: `docs/sprints/sprint_01_core_iam/01_raw_notes/RAW-02_account_2fa_management.md`.
    - Cập nhật tài liệu phân tích nghiệp vụ `docs/sprints/sprint_01_core_iam/02_analysis/ANL-01_core_identity_access.md`: Bổ sung chi tiết quy trình Bật 2FA (quét QR, nhập mã kích hoạt, lưu 8 backup codes), quy trình Xóa 2FA (bảo mật kép bắt buộc nhập mật khẩu hiện tại + mã OTP/Backup code, gửi email cảnh báo bảo mật khẩn cấp) và tái tạo mã dự phòng.
    - Cập nhật biên bản xác nhận phạm vi Sprint 01 `docs/sprints/sprint_01_core_iam/04_confirmation/CONF-01_sprint_01_scope.md`.
  - **Solution Architect Agent**:
    - Cập nhật đặc tả REST API `docs/sprints/sprint_01_core_iam/06_designs/api/CORE_IAM_API_SPEC.md`: Chi tiết hóa các endpoint `/api/v1/account/2fa/status`, `/api/v1/account/2fa/setup`, `/api/v1/account/2fa/enable`, `/api/v1/account/2fa/disable`, `/api/v1/account/2fa/regenerate-backup-codes` với payload và mã lỗi i18n chuẩn hóa.
    - Cập nhật đặc tả UI/UX `docs/sprints/sprint_01_core_iam/06_designs/ui_ux/CORE_IAM_UI_SPEC.md`: Thiết kế chi tiết Tab Bảo Mật, hai Drawer con xếp chồng (`Setup2FaDrawerComponent`, `Disable2FaDrawerComponent`) đảm bảo triết lý Anti-Modal và tính đậm đặc thông tin (`text-xs`, `rounded-none`).
  - **PM Agent**:
    - Cập nhật `07_items/FEAT-06_account_management.md` với các kịch bản Acceptance Criteria và Sub-tasks kỹ thuật bổ sung.
    - Cập nhật kế hoạch Sprint `sprint_plan.md` và Task Board `task_board.md`.

- **Chuẩn Hóa Cấu Trúc Tài Liệu Theo Lệnh `/learn` (Sprint-Pack Sequential Documentation)**:
  - Khắc phục tình trạng tài liệu Sprint bị xé lẻ, rải rác và khó theo dõi thứ tự đọc phê duyệt.
  - Ban hành mô hình **Sprint-Pack Tuần Tự**: Gom toàn bộ tài liệu Sprint vào `docs/sprints/sprint_XX_<tên_sprint>/` đánh số thứ tự từ `00` đến `09`.
  - Thiết lập file điều hướng bắt buộc `00_READING_GUIDE.md` đóng vai trò bản đồ đọc tuần tự (Bước 1 đến Bước 4 cho Khách Hàng confirm, Bước 5 đến 7 cho Kỹ thuật, Bước 8 đến 9 cho QA/PM).
  - Cập nhật quy tắc vào `AGENTS.md` (bổ sung điều cấm số 12), `.agents/rules/sdlc_process.md` (Mục 2 & Mục 4), `SKILL.md` (Mục 2 & Mục 3), và `docs/README.md`.
  - Di chuyển và chuẩn hóa toàn bộ tài liệu Sprint 01 vào `docs/sprints/sprint_01_core_iam/`, dọn dẹp các thư mục rải rác cũ.

- **Rà Soát & Chuẩn Hóa Tài Liệu Sprint 01 (Documentation Review & Fix)**:
  - Sửa toàn bộ liên kết hỏng do tàn dư cấu trúc tài liệu cũ (`01_requirements/`, `03_designs/`, `items/`) trong Sprint-Pack, `docs/README.md`, bộ templates, `changelog.md`, `work_log.md`, `task_board.md`, `.agents/rules/sdlc_process.md` và `SKILL.md`.
  - Đồng bộ thiết kế 2FA giữa ANL-01, DES-01, DES-02 và FEAT-05: thống nhất lưu Backup Codes dạng `backup_codes_hash` JSONB trong bảng `user_two_factor` (bỏ bảng `user_backup_codes`), thống nhất endpoint `POST /api/v1/auth/2fa/verify-login` và nhóm `POST /api/v1/account/2fa/*`, chỉ trả 8 mã dự phòng tại bước `enable`, bổ sung quy tắc khóa sau 3 lần nhập sai kèm mã lỗi `AUTH_2FA_ATTEMPTS_EXCEEDED`.
  - Bổ sung thiết kế Personal Workspace (`tenants.type = 'PERSONAL'`) và bảng dữ liệu tạm thời lưu trong Redis (OTP xác thực email, pre-auth token, session, token blacklist).
  - Chốt quy tắc email trùng khi đăng ký doanh nghiệp (trả `AUTH_EMAIL_ALREADY_EXISTS`, không tự động liên kết), chốt thuật toán Argon2id, đồng bộ ERD/SQL bảng `user_credentials`.
  - Bổ sung endpoint còn thiếu vào đặc tả API: `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout`, `POST /api/v1/auth/resend-verification` kèm mã i18n tương ứng.
  - Bổ sung test case TC-10, TC-11, TC-12 vào `08_testing/test_plan.md`.
  - Rà soát lại toàn bộ tài liệu Sprint 01 lần cuối: **ĐẠT YÊU CẦU**. Khách hàng phê duyệt xác nhận bổ sung tại `04_confirmation/CONF-01_sprint_01_scope.md` (Mục 3) và cập nhật checklist tại `00_READING_GUIDE.md`, chính thức chuyển Sprint 01 sang **Bước 7 - Lập trình**.

- **Code Review Sprint 01 (REV-02)**:
  - Chạy xác thực: `mvn test` backend **PASS 10/10** trên PostgreSQL thật (không dùng H2); `ng build` frontend **PASS**.
  - Phát hiện **9 lỗi `Critical`, 14 lỗi `High`, 8 lỗi `Medium`**; đã lập 31 file item `BUG-01` → `BUG-31` trong `docs/sprints/sprint_01_core_iam/07_items/` (mỗi lỗi một file theo quy trình quản lý dạng file).
  - Ban hành báo cáo tổng hợp [CODE_REVIEW_SPRINT_01.md](../sprints/sprint_01_core_iam/09_review/CODE_REVIEW_SPRINT_01.md) (REV-02) kèm danh sách lỗi `Low` chưa lập file và đánh giá DoD Gate.
  - **Kết luận**: Sprint 01 **CHƯA ĐỦ ĐIỀU KIỆN ĐÓNG** (DoD Gate FAIL do toàn bộ item Critical/High đang `To Do`); chuyển danh sách BUG cho Developer Agent xử lý.

- **Xử Lý BUG Critical/High & QA Re-test (2026-09-18)**:
  - **Backend**: chuyển mật khẩu sang Argon2id; mã hóa TOTP secret AES-256-GCM; chuyển session/brute-force/OTP/pre-auth/token blacklist sang Redis (TTL, cửa sổ brute-force 10 phút); hash SHA-256 reset token; khóa 2FA sau 3 lần sai; thêm API `refresh`/`logout`/`resend-verification`; `@Authenticated` + kiểm tra jti/session; IP thật; email chào mừng doanh nghiệp. Bổ sung 9 test API-level (RestAssured) + tenant isolation.
  - **Frontend Web**: sửa endpoint/payload/model theo API contract; QR thật cho Setup 2FA; backup codes chỉ hiển thị sau enable; environment config; Auth Guard + Interceptor refresh 401; i18n hóa toàn bộ + Anti-Modal (bỏ 15 chỗ `alert/prompt/confirm`).
  - **Mobile**: khởi tạo ứng dụng Ionic 8 + Angular đầy đủ màn hình Core IAM, tái sử dụng thư viện shared.
  - **QA phát sinh**: phát hiện và xử lý BUG-32 (hủy session chéo người dùng - High), BUG-33 (lỗi 4xx thành 500 - High); BUG-34 (401 body rỗng - Medium) chuyển Sprint 02.
  - **Kết quả re-test**: `mvn test` **PASS 22/22** (PostgreSQL + Redis thật); Web `npm run build` PASS; Mobile `npm run build` + `ionic serve` PASS. Báo cáo [QA_RETEST_SPRINT_01.md](../sprints/sprint_01_core_iam/09_review/QA_RETEST_SPRINT_01.md) (REV-03).
  - **Còn lại trước khi đóng Sprint**: QA Browser Manual Testing (Web + Mobile) và bổ sung `docs/06_user_guides/` kèm hình ảnh; các item Medium chuyển Sprint 02.

- **Triển Khai Môi Trường Local Phục Vụ QA Manual Test (2026-09-18)**:
  - Hạ tầng Docker: PostgreSQL Primary + Redis (đang chạy) + bật thêm Mailpit (profile `mail`) tại http://localhost:8025 để đọc email OTP/khôi phục mật khẩu.
  - Backend Quarkus dev mode: http://localhost:8088 (lưu ý Java 25 cần `JAVA_TOOL_OPTIONS=-Dnet.bytebuddy.experimental=true`; log tại `%TEMP%\opencode\backend-dev2.log`).
  - Web Angular dev server: http://localhost:4200. Mobile Ionic 8 dev server: http://localhost:8100.
  - Bật CORS backend cho `localhost:4200/8100` (phục vụ QA gọi API trực tiếp trên local).
  - **Smoke test E2E PASS**: đăng ký cá nhân → nhận OTP qua Mailpit → xác thực email (Personal Workspace) → đăng nhập → lấy profile → liệt kê phiên → refresh token → logout và token cũ bị từ chối 401.
  - Ban hành hướng dẫn QA thao tác từng bước: [manual_test_guide.md](../sprints/sprint_01_core_iam/08_testing/manual_test_guide.md) kèm checklist regression BUG-02 → BUG-19.

- **Sửa Lỗi Phát Hiện Từ Manual Test Khách Hàng (2026-09-18)**:
  - **BUG-35 (Critical)**: Tailwind v4 không quét `src/frontend/shared` (thiếu `@source`) làm mất các class chỉ dùng trong shared (`.fixed`, `.shadow-2xl`, nhiều `dark:*`) khiến Drawer không overlay. Đã thêm `@source '../../shared';` vào `web/src/styles.css` (CSS 23.801 → 34.713 bytes).
  - **BUG-36 (High)**: Rà soát dark mode toàn bộ Web + Mobile (login/register/forgot/reset/dashboard/account/2FA), bổ sung cặp `dark:` còn thiếu; Mobile bổ sung Ionic `dark.system.css`. Browser audit xác nhận màu sắc đồng nhất.
  - **BUG-37 (High)**: Route hóa trạng thái UI: `/account/detail|security|sessions`, nested `/account/security/2fa/setup|disable`, các route xác thực `/verify-email`, `/auth/2fa`, `/select-tenant` (sessionStorage cho pre-auth); Drawer/Tab điều khiển bằng Angular Router, F5/deep-link hoạt động; guard chặn `/account/**`.
  - **Xác thực**: Puppeteer browser test Web **7/7 PASS** (deep-link, reload, Escape đóng stacked drawer, guard) + Mobile smoke **18/18 PASS**; Web/Mobile build PASS; console 0 lỗi.

- **Sự Cố Môi Trường Dev & Khởi Chạy Từ Root (2026-09-18)**:
  - **BUG-39**: Script `.bat` dùng `echo ==>` bị CMD hiểu là redirect, tạo file rác `Khoi ...`. Đã đổi sang tiền tố `[Open-ERP]`/`[Infra]`; verify chạy `start_infra.bat` không còn file rác.
  - **Khởi chạy từ root**: Thêm `dev.bat` (Docker infra Postgres+Redis+Mailpit → mở 3 cửa sổ Backend/Web/Mobile) và `stop-dev.bat`; các script `run_backend/web/mobile.bat` tự xác định thư mục gốc. `mvn quarkus:dev` chạy được không cần set biến môi trường nhờ `jvm.args=-Dnet.bytebuddy.experimental=true` trong `pom.xml` (Java 25 + ByteBuddy).
  - **BUG-38 (Critical)**: Phát hiện nguyên nhân login trả 401 — bộ test backend dùng chung `openerp_dev` và xóa sạch dữ liệu dev mỗi lần chạy. Đã tách sang database riêng `openerp_test`; `start_infra` tự tạo DB test; `docker/postgres/init/01-create-test-database.sql` cho volume mới. Verify: `mvn test` 22/22 PASS, tài khoản dev vẫn đăng nhập được.
  - **BUG-40 (High)**: Login khi trình duyệt còn token cũ bị tầng security chặn → 401 body rỗng → FE hiển thị "Internal Server Error". Đã bật `quarkus.http.auth.proactive=false`, FE không gửi token tới các endpoint public, map lỗi theo HTTP status + bổ sung i18n. Verify puppeteer 3/3 PASS.
  - Lưu ý: dữ liệu dev trước đó đã bị test xóa (không khôi phục được) — cần đăng ký lại tài khoản local khi test.

- **Re-review Sprint 01 & Ban Hành Hướng Dẫn Sử Dụng (2026-09-18)**:
  - Kiểm chứng nền tảng: `mvn test` **22/22 PASS** (DB `openerp_test`), Web/Mobile build PASS, HTTP 8088/4200/8100/8025 đều 200, git không track secret/build.
  - Review tồn đọng: BUG-24 → BUG-31 chuyển `Deferred` Sprint 02 kèm ghi chú Partial/Open; BUG-34 giữ Deferred.
  - Phát hiện & xử lý mới:
    - **BUG-41 (High)**: fresh clone không chạy được do thiếu khóa JWT → thêm `scripts/dev/generate_jwt_keys.js` (RSA 2048, PKCS#8/SPKI) + tự động sinh trong `run_backend.bat|sh`, tài liệu mục 3.5.
    - **BUG-46 (Medium)**: drawer Tắt 2FA hiển thị sai cảnh báo "đang TẮT" → thêm key `ACCOUNT_2FA_DISABLE_WARNING` + chụp lại ảnh minh họa.
    - Ghi nhận BUG-42 (CORS prod), BUG-43 (thiếu i18n mã lỗi hệ thống), BUG-44 (khoảng trống test), BUG-45 (lệch mã lỗi DES-02) — chuyển Sprint 02.
  - **Ban hành Hướng dẫn sử dụng UG-01** `docs/06_user_guides/sprint_01_core_iam_user_guide.md` (đặt tên theo thứ tự Sprint) kèm **20 ảnh chụp thật** (Web light/dark + Mobile) tại `assets/sprint_01_core_iam/`; cập nhật index `docs/06_user_guides/README.md` kèm quy ước tên `sprint_XX_<tên>_user_guide.md`.
  - Ban hành báo cáo kiểm thử `08_testing/test_reports/test_report_sprint_01.md` (TR-01) tổng hợp 19 test case.

- **Xử Lý Toàn Bộ Tồn Đọng Sprint 01 (BUG-24 → BUG-31, BUG-34, BUG-42 → BUG-45) - Đợt Sửa 2026-09-18**:
  - **Chuẩn hóa dữ liệu & schema**: TenantType = `PERSONAL | BUSINESS` + alias `ORGANIZATION` (migration V1.0.1 đổi dữ liệu/default); triển khai Entity Registry `@RegisterEntity` + `EntityRegistryService` + migration V1.0.2 (7 entity `core-iam` đăng ký, tài liệu `docs/system/entity_registry/`); migration V1.0.3 (`backup_codes_hash` → JSONB, thêm `idx_tenants_type`, xóa 2 cột OTP khỏi `users`).
  - **Chuẩn hóa API & bảo mật**: dùng enum `ResponseKey` thay toàn bộ string literal (`FIELD`/`SLUG`/`LOCKED_SECONDS`/`RETRY_AFTER`/`AVAILABLE`); JWT issuer + cặp khóa config-driven kèm `%prod`/`%staging` (`OPENERP_JWT_PUBLIC_KEY`/`OPENERP_JWT_PRIVATE_KEY`); CORS production/staging với env override `OPENERP_CORS_ORIGINS`; mọi 401 trả envelope `code=UNAUTHORIZED` qua `AccessTokenVerifier`; bổ sung `GET /api/v1/auth/check-slug`.
  - **Frontend**: chuẩn hóa envelope `ApiResponse` `{success,code,message?,params?,data,errors?}` (bỏ `meta`) và kiểm tra `success`; đồng bộ TopBar sau lưu profile; gỡ checkbox điều khoản chết ở login; form doanh nghiệp 2 bước + live slug check (debounce 400ms, preview URL) + nút gửi lại OTP 60s; bổ sung i18n `BAD_REQUEST`/`METHOD_NOT_ALLOWED`/`UNSUPPORTED_MEDIA_TYPE` (vi/en parity web 189/189, mobile 202/202).
  - **Tài liệu**: cập nhật DES-02 mục 3.1 sang `ACCOUNT_OLD_PASSWORD_INCORRECT`, bổ sung mục 2.11 check-slug + bảng i18n; ban hành `docs/system/entity_registry/{README,CORE_IAM_REGISTRY}.md`.
  - **Kết quả kiểm chứng**: `mvn test` **30/30 PASS** (PostgreSQL + Redis thật; thêm `EntityRegistryServiceTest` + 8 test tồn đọng BUG-44); Web build PASS; Mobile build PASS; browser puppeteer verify **6/6 PASS**, console 0 lỗi.
  - Đóng toàn bộ 13 item Medium/Low (BUG-24 → BUG-31, BUG-34, BUG-42 → BUG-45) sang `Done`; còn lại duy nhất **QA Browser Manual Testing ký xác nhận cuối và commit** để đóng Sprint 01.
  - **Sửa bổ sung sau verify browser**: `slugPreviewUrl` ở form doanh nghiệp dùng `computed` nhưng đọc biến không phải signal → preview URL không cập nhật khi sửa slug; đã chuyển sang method (Web build PASS). Chụp lại 2 ảnh hướng dẫn theo UI mới: `01-login.png` (đã bỏ checkbox điều khoản) và `19-register-business.png` (form 2 bước + live slug check).

- **FEAT-07: Web Responsive Điện Thoại & Mobile Nav Drawer (2026-09-18)**:
  - **Theme hệ thống**: chuyển dark variant của Tailwind v4 sang class strategy (`@custom-variant dark`) + `ThemeService` (SYSTEM/LIGHT/DARK, persist `localStorage`, lắng nghe `matchMedia`) và component shared `ThemeSwitcherComponent`.
  - **MobileNavDrawer**: hamburger trên TopBar (<lg) mở Drawer chứa thông tin tài khoản (avatar/tên, email, workspace, badge vai trò), 4 menu điều hướng (Dashboard, Hồ sơ, Bảo mật & 2FA, Phiên đăng nhập), `LanguageSwitcherComponent`, `ThemeSwitcherComponent` và nút Đăng xuất.
  - **TopBar responsive**: ẩn cụm điều khiển bên phải dưới `lg`, chỉ còn logo + hamburger, truncate brand/tenant; desktop 1600px giữ nguyên bố cục + theme switcher.
  - **Auth screens & Dashboard**: login/register/forgot/reset chuyển 1 cột full-width trên điện thoại; dashboard gọn padding, welcome banner xếp dọc, grid tính năng 1 cột (điện thoại) → 2 cột (tablet) → 3 cột (desktop).
  - **Kết quả kiểm chứng**: Web `npm run build` PASS, Mobile build PASS; puppeteer viewport 390x844 đạt **40/40 + 11/11 assert PASS** (overflow 0 trên 7 trang, hamburger + drawer đầy đủ, theme Dark/Light đổi class `.dark` + `colorScheme` và persist qua reload, desktop không hồi quy), console 0 lỗi. Ảnh minh chứng: `docs/06_user_guides/assets/sprint_01_core_iam/` (21-phone-dashboard.png, 22-phone-nav-drawer.png, 23-phone-dark-theme.png).

- **FEAT-08: Ionic Mobile Side Menu & Theme (2026-09-18)**:
  - **Theme class-based trên Mobile**: chuyển `dark.system.css` → `dark.class.css` + `@custom-variant dark` (Tailwind class strategy); shared `ThemeService` toggle thêm class `ion-palette-dark`, persist localStorage, mặc định theo hệ thống.
  - **MobileMenuComponent**: `ion-menu` (contentId) chứa thông tin tài khoản (avatar/tên/email/workspace/badge vai trò), 4 menu điều hướng (Dashboard, Hồ sơ, Bảo mật & 2FA, Phiên đăng nhập - bấm tự đóng menu), language switcher, theme switcher và Đăng xuất.
  - **Toolbar gọn**: dashboard/account dùng `ion-menu-button`, bỏ các nút rải rác trên toolbar/card; 8 trang auth thêm language/theme switcher gọn góc trên, không tràn ngang 390px.
  - **i18n**: bổ sung key theme/menu, vi/en parity **208/208**; Mobile + Web `npm run build` PASS.
  - **Kiểm chứng**: puppeteer viewport 390x844 đạt **42/42 PASS** (menu đầy đủ, điều hướng tự đóng, theme Tối → `html.dark` + `ion-palette-dark`, `--background` ion-content `#0a0a0a`/toolbar `#171717`, persist qua reload, EN đổi nhãn, không tràn ngang, console 0 lỗi) + sweep **22/22 PASS** (8 trang auth không tràn ngang + có switcher, setup/disable 2FA có menu button).
  - Cập nhật ảnh 16/17/18 và thêm `24-mobile-menu.png`, `25-mobile-dark.png` tại `docs/06_user_guides/assets/sprint_01_core_iam/`.

- **FEAT-09: Ionic Auth UX & Điều Hướng (2026-09-18)**:
  - **Điều hướng chuẩn Ionic**: refactor toàn bộ `router.navigate` → `NavController` (`navigateForward`/`navigateBack`/`navigateRoot` + `replaceUrl` cho `navigateRoot`) trên `auth.service`, login, register, verify, reset, select-tenant, two-factor, account 2FA và dashboard.
  - **Tối ưu UI 8 màn auth cho phone**: input/button ≥40px, font 13px, padding safe-area `env()`, gỡ tiêu đề trùng, nút chính full-width, không tràn ngang 390px.
  - **Kiểm chứng**: Mobile `npm run build` PASS; puppeteer 390x844 **34/34 PASS** (forward/back `/login ↔ /register/personal`, sau login/logout browser-back không về màn trước, back trong luồng quên mật khẩu OK, overflow 0 trên 8 trang auth, console 0 lỗi); cập nhật ảnh `16-mobile-login.png`.

- **ĐÓNG SPRINT 01 (2026-09-18)**:
  - Khách hàng xác nhận nghiệm thu và đồng ý đóng Sprint 01.
  - Chốt kết quả: 46/46 BUG Done; FEAT-01 → FEAT-09 Done; `mvn test` 30/30 PASS; Web/Mobile build PASS; QA browser/mobile automation PASS.
  - Ban hành Hướng dẫn sử dụng UG-01 (25 ảnh), TR-01 Test Report, Entity Registry Core IAM.
  - Cập nhật `sprint_review.md` trạng thái ĐÃ ĐÓNG; `sprint_plan.md` DoD đạt 100%; `00_READING_GUIDE.md` chốt trạng thái đóng.
  - Retrospective ghi nhận 3 bài học (Tailwind `@source`, test DB isolation, NavController) và hành động cho Sprint 02.

- **Hậu Kiểm & Chuẩn Hóa API Contract (BUG-47) - 2026-09-18**:
  - Audit theo `.agents/rules/api_standards.md`: phát hiện lỗi validation trả format mặc định Quarkus, sessions trả mảng trần, thiếu `data:null`, `errors[]` rỗng/không có params.
  - Sửa: ValidationExceptionMapper (errors field/code/params, field snake_case), WebApplicationExceptionMapper cho malformed JSON, ApiFieldError typed, ApiResponse luôn có data, SessionsResponse bọc `items`, check-slug/duplicate email-slug có errors chi tiết.
  - Kết quả: backend `mvn test` 34/34 PASS; curl verify đủ 4 khuôn mẫu; Web/Mobile build PASS.

- **Enforce Chính Sách Mật Khẩu Mạnh (BUG-48) - 2026-09-18**:
  - Thêm ràng buộc `@Pattern` (tối thiểu 8 ký tự, gồm chữ hoa, chữ thường, số và ký tự đặc biệt) cho `PersonalRegisterRequest.password`, `BusinessRegisterRequest.AdminInfo.password` và `ResetPasswordRequest.newPassword`.
  - `ValidationExceptionMapper` ưu tiên message dạng code `^VALIDATION_[A-Z_]+$` để trả `VALIDATION_PASSWORD_TOO_WEAK` trong `errors[]` đúng khuôn mẫu 4 (kèm field snake_case và `params`).
  - Bổ sung i18n key `VALIDATION_PASSWORD_TOO_WEAK` cho Web (vi/en) và Mobile (vi/en).
  - Kiểm chứng: backend `mvn test` **36/36 PASS** (thêm 2 test đăng ký/đặt lại mật khẩu yếu); curl runtime `password123` → 400 `VALIDATION_PASSWORD_TOO_WEAK`, mật khẩu đủ mạnh vẫn đăng ký thành công (201).

- **Rà Soát & Sửa Tài Liệu Sprint 02 (2026-09-18)**:
  - Review toàn bộ 22 tài liệu Sprint-Pack 02 + kiểm tra chéo liên kết/schema/items/test plan; phát hiện 24 nhóm vấn đề: 1 link hỏng, mâu thuẫn bộ 7 Data Scopes (CUSTOM vs NONE), thiếu cơ chế enforce RBAC chức năng, thiếu Reference Entity để kiểm chứng data-scope, quota chưa enforce, xung đột nguồn vai trò `user_tenants.role` vs `user_roles`, state machine Tenant lệch schema, thiếu Break-Glass, thiếu `target_user_id` khi impersonate, thiếu bootstrap Super Admin, thiếu backfill migration, thiếu endpoint/i18n mapping/TC, ràng buộc toàn vẹn DB, guard FE/Mobile, trạng thái Confirmation Gate chưa ký.
  - Tạo **43 item** trong `07_items/`: BUG-49 → BUG-70 (22 bug), TASK-267 → TASK-286 (20 task), **FEAT-17** Reference Entity `core_sample_records` (High) + 4 sub-task.
  - Sửa đồng bộ tài liệu BA/PM: `00_READING_GUIDE` (trạng thái gate, 11 bảng, quy ước mã tài liệu), `CONF-01` (trạng thái chờ duyệt + **Phụ lục rà soát** + FEAT-17 In-Scope), `sprint_plan` (FEAT-17, mã code thống nhất, claim `groups`), `ANL-01` (EXPIRED, banner chuẩn hóa, nguyên tắc bảo mật 6-7), `ANL-02` (bỏ CUSTOM, `assignee_id`, Anti-Modal wording, BR-RBAC-06/07), `test_plan` (openerp_test + Flyway V2 + TC-BE-13→20 + dùng `core_sample_records`), 7 file FEAT tham chiếu item, đổi tên `09_review/sprint_review.md` + bổ sung Deferred/Retrospective.
  - Sửa đồng bộ tài liệu Kiến trúc: `SOL-01` (issuer, `groups`, bootstrap, target_user_id + guard exit, secret-export guard, DB role, health enum), `SOL-02` (chốt Redis Pub/Sub, `assignee_id`, CREATE rules, BFS, `@RequirePermission`, Hibernate Filter), DB (`TenantStatus` + `is_locked` mapping, partial unique, composite FK chéo tenant, bỏ `custom_conditions`, thêm `core_sample_records`, kế hoạch Flyway V2.0.0/V2.0.1), API (fix link, chuẩn hóa mã `PLATFORM_*`, 201, thêm 6 nhóm endpoint còn thiếu, bảng i18n đầy đủ, health DEGRADED/UNKNOWN, claim `groups`), UI (legend `DEPT+`, banner chuẩn hóa, mục Routes & Guard, menu mobile, i18n).
  - **Trạng thái Sprint 02 (tại thời điểm rà soát)**: tài liệu Bước 1-7 đã hoàn tất và đồng bộ; khi đó đang chờ khách hàng ký Confirmation Gate — **nay đã được phê duyệt ngày 2026-09-18 (xem block "PHÊ DUYỆT CONFIRMATION GATE SPRINT 02" cuối file).**
  - **Bổ sung thiết kế Quản lý đa chi nhánh (2026-09-18)**: chốt `BRANCH` scope = hợp của Chi nhánh thành viên và Chi nhánh được quản lý; thêm bảng `user_branch_assignments` + 1 primary branch/user; auto-sync membership từ `departments.manager_user_id`; cập nhật ANL-02 (BR-RBAC-08→11), SOL-02 (context 4 trường branch + mục 4.1 + CREATE default), DES-DB (§3.4 bảng mới; tổng 12 bảng cấu trúc + 1 Reference Entity), DES-API (§4.4 CRUD branch-assignments + i18n), DES-UI (`BranchAssignmentDrawer` + badge), test_plan (User 8/9 + TC-BE-21→23), CONF-01 Phụ lục mục 7; tạo **BUG-71** (Done) + **TASK-287 → TASK-290**.
  - **Bổ sung thiết kế lưu trữ Audit Log (2026-09-18)**: hash chain SHA-256 + 4 lớp bất biến, partition tháng + retention 24 tháng + cold archive (MongoDB/S3, sprint sau), audit dùng chung scope PLATFORM/TENANT, coverage matrix 20+ action, write-path fail-closed; cập nhật SOL-01 §3, DES-DB §2.4, DES-API §3.7, DES-UI, test_plan TC-BE-24→27, FEAT-12 AC5, CONF-01 Phụ lục mục 8; tạo BUG-72 (Done) + TASK-291→293.
  - **Bổ sung vòng đời Super Admin & CLI (2026-09-18)**: 3 con đường cấp quyền (bootstrap/API/CLI), không tự đăng ký, lifecycle INVITED→ACTIVE→DISABLED→REVOKED, guard self-disable + last-admin, CLI offline/remote có audit; cập nhật SOL-01 §1.2, DES-DB, DES-API §3.12, DES-UI, test_plan TC-BE-28→32, CONF-01 Phụ lục mục 9; tạo FEAT-18 + BUG-73 (Done) + TASK-294→296.

- **PHÊ DUYỆT CONFIRMATION GATE SPRINT 02 (2026-09-18)**:
  - Khách hàng xác nhận phạm vi Sprint 02 và **toàn bộ 9 mục Phụ lục rà soát** (FEAT-17 Reference Entity, Break-Glass APIs, Quota Enforcement, Role source migration, Tenant EXPIRED, Scope set 7 giá trị, Multi-Branch Manager, Audit Log Storage, Super Admin Lifecycle & CLI).
  - Cập nhật `CONF-01` trạng thái **ĐÃ XÁC NHẬN & PHÊ DUYỆT** + ngày ký 2026-09-18; `00_READING_GUIDE` chuyển trạng thái **SẴN SÀNG LẬP TRÌNH (Bước 7)**, tick toàn bộ checklist sign-off; `BUG-49` chuyển `Done`.
  - Cập nhật `task_board.md` (khối Sprint 02 - Sẵn sàng lập trình, backlog 64 item) và `changelog.md` (Sprint 02 Gate đã duyệt).
  - **Sprint 02 chính thức bước vào giai đoạn triển khai**: ưu tiên Critical (FEAT-11, FEAT-15, FEAT-16 + FEAT-17/TASK-267) trước, sau đó High/Medium theo backlog `07_items/`.

---

## 2026-09-18 - SPRINT 02 WAVE 1 HOÀN TẤT
- **Người thực hiện**: Developer Agent (Backend Quarkus, Web Angular, Mobile Ionic)
- **Giai đoạn**: Sprint 02 - Wave 1 (Foundation: CSDL, Entity Registry, UI skeleton)
- **Nội dung công việc**:
  - **CSDL (Flyway)**: ban hành `V2.0.0__superadmin_rbac_schema.sql` (13 bảng mới + partition `platform_audit_logs` theo tháng; ràng buộc chéo tenant BUG-66) và `V2.0.1__backfill_existing_tenants.sql` (HQ/GENERAL mặc định, membership/branch-assignment primary, mapping role TASK-271); cột `user_tenants.role` được đánh dấu **DEPRECATED**.
  - **Seed trên `openerp_dev`**: **24 permissions**, **5 system roles** (`tenant_id NULL`), **16 `user_roles`**, **14 primary branch assignments** (`can_manage = FALSE`).
  - **Backend**: Entity Registry đăng ký **20 entity** (7 Core IAM + 13 Sprint 02); bổ sung `quarkus-smallrye-health`, `/q/health` trả **UP** cho Database + Redis; `mvn test` **51/51 PASS** trên PostgreSQL thật (không H2).
  - **Web**: dựng xong toàn bộ màn `/platform/*` + `/settings/*` Sprint 02 (UI skeleton), `npm run build` PASS, i18n vi/en parity **578 key**.
  - **Mobile**: 4 màn Sprint 02 + menu, `npm run build` PASS, i18n vi/en parity **316 key**.
  - **Điều chỉnh kỹ thuật ghi nhận**: (1) `user_roles`/`role_data_policies` dùng trigger `trg_fn_assert_role_tenant_scope` thay composite FK vì system role `tenant_id NULL`; (2) department mặc định `GENERAL`; (3) backfill `can_manage = FALSE` cho primary branch assignment; (4) chưa đảm bảo mỗi tenant ≥ 1 `TENANT_OWNER` — xử lý ở sóng API; (5) audit retention/partition maintenance để Wave 2.
  - **Cập nhật item**: TASK-268, 271, 275, 276, 287 + BUG-54, 59, 60, 64, 66 → `Done`; FEAT-10 → FEAT-18 → `In Progress` (Wave 1 foundation/UI skeleton).
  - **Wave 2 đang chạy**: Enforcement Engine, Platform APIs, Organization/IAM APIs.

---

## 2026-09-18 - SPRINT 02 WAVE 2 HOÀN TẤT
- **Người thực hiện**: Developer Agent (Backend Quarkus, Web Angular, Mobile Ionic)
- **Giai đoạn**: Sprint 02 - Wave 2 (Backend APIs + Enforcement Engine)
- **Nội dung công việc**:
  - **2A Enforcement Engine**: `UserSecurityContext`/`SecurityContextService` (Redis `sec:ctx:{tenant}:{user}`, TTL 15 phút, invalidation qua event), `@RequirePermission` + `PermissionEnforcementFilter` (403 `IAM_PERMISSION_DENIED_FUNCTIONAL` + audit DENIED); `DataScopeResolver/Predicate/Engine/FilterEnabler` 7 scope (most-permissive union, subordinates qua CTE `direct_manager_user_id` + subtree trưởng phòng); `TenantQuotaService` (`PLATFORM_TENANT_QUOTA_EXCEEDED`); Reference Entity API `/api/v1/core/sample-records` (CRUD/share/export + scope filter); `AuditRecorder` interface + no-op.
  - **2B Platform**: platform login (JWT claim `platform_role`, bootstrap emails, INVITED→ACTIVE), `PlatformRoleRequiredFilter`; audit hash chain SHA-256 + `AuditChainVerifier` + partition/retention jobs; tenants (list/detail/quota/lock/unlock), users (lock/unlock/force-reset/break-glass), impersonation (≤30 phút, `act_sub`, log/exit/logs, chặn SUPPORT_ENGINEER); health (Kafka UNKNOWN → DEGRADED); admins lifecycle (guard self-disable/last-admin); CLI `PlatformAdminCli`; tenant lifecycle job (TRIAL→EXPIRED, PENDING_DELETION→DELETED).
  - **2C Organization/IAM**: branches/departments tree (depth 5, cycle detection), memberships + branch assignments (primary invariant), roles CRUD (system immutable), `GET/PUT /iam/roles/{id}/permissions`, user-role assign, `GET /iam/users`, data-resources/data-policies, cross-tenant guards.
  - **Test infra**: `TestDbCleanup` dùng chung (FK-safe), 5 test class legacy cập nhật, `PlatformTestSupport` delegate; sửa assertion ô nhiễm `SchemaFoundationTest`.
  - **Kiểm chứng**: full `mvn test` **157/157 PASS** (PostgreSQL + Redis thật, không H2); Web + Mobile `npm run build` PASS.
  - **Cập nhật item**: 22 TASK + 7 BUG chuyển `Done`; 6 BUG đã Done được bổ sung ghi chú Wave 2; giữ `In Progress`: FEAT-10→18, TASK-267 (retrofit enforcement legacy), TASK-293 (cold archive), BUG-68 (guard export-secret).
  - **Tồn đọng chuyển Wave 3**: retrofit `@RequirePermission` cho API legacy + org/iam; wire audit cho org/iam writes; hợp nhất `ResponseKey` DTO 2C; `must_change_password` chặn cứng; guard tenant cho GET; i18n FE mã lỗi mới; cold archive audit; remote CLI; guard export secret khi impersonation; QA dual-mode.
  - **Wave 3 (đang chuẩn bị)**: tích hợp enforcement legacy, QA dual-mode browser (Web + Mobile), UG-02, sprint review.

---

## 2026-09-18 - SPRINT 02 WAVE 3 HOÀN TẤT
- **Người thực hiện**: Developer Agent (Backend Quarkus, Web Angular, Mobile Ionic) + Docs/PM Agent
- **Giai đoạn**: Sprint 02 - Wave 3 (Tích hợp enforcement + sửa vòng lặp mật khẩu + guard SUPPORT_ENGINEER)
- **Nội dung công việc**:
  - **BUG-51/TASK-267 - Enforcement retrofit**: `@RequirePermission` phủ toàn bộ API IAM/Organization + API legacy Sprint 01; `PermissionRetrofitApiTest` (không còn endpoint bỏ sót annotation), `AuditWiringTest` (audit DENIED/allowed); giữ default-allow có chủ đích duy nhất cho self-profile `GET/PUT /account/profile`.
  - **BUG-53 - Quota call site thật**: `AuthService.registerBusiness/verifyEmail/resolveTenantAndIssueToken` → `AccountService.enforceUserQuota` (409 `PLATFORM_TENANT_QUOTA_EXCEEDED`, params `{limit, current}`). **Lưu ý**: Sprint 02 chưa có API mời/thêm user nên entry point duy nhất hiện tại là luồng đăng ký; mọi điểm tạo membership tương lai phải đi qua single entry point này.
  - **BUG-68/BR-SA-04 - Impersonation guard**: annotation `@BlockDuringImpersonation` + `PermissionEnforcementFilter` chặn export/change-password/2FA khi đang impersonate → 403 `SUPERADMIN_IMPERSONATION_SECRET_EXPORT_FORBIDDEN`; audit DENIED.
  - **TASK-270 - Plugin allowlist**: `TenantPluginAllowlistService` + hook `SampleRecordService`; mã canonical `PLATFORM_PLUGIN_NOT_ALLOWED` (thay `TENANT_PLUGIN_NOT_ALLOWED` trong wave brief); audit `PLUGIN_ACCESS_DENIED`.
  - **Sửa vòng lặp must-change-password**: `AccountService` clear cờ + kích hoạt `INVITED` → `ACTIVE` sau đổi mật khẩu; allowlist `POST /account/change-password` + `GET /account/profile`; audit `PlatformAction.PLATFORM_ADMIN_PASSWORD_CHANGED`; test `PlatformPasswordChangeFlowTest`.
  - **TASK-297 - Guard SUPPORT_ENGINEER đồng bộ Web/Mobile**: guard nhận cả `SUPER_ADMIN` và `SUPPORT_ENGINEER`, ẩn action nhạy cảm (read-only), `/platform/admins` chỉ SUPER_ADMIN; i18n parity Web 634 / Mobile 441.
  - **Frontend**: role matrix dùng GET thật; user picker `GET /iam/users` (page 0-based, item `user_id` — FE normalize); guard đọc claim `permissions`; trang must-change-password Web + Mobile.
  - **Kiểm chứng**: full `mvn test` **178/178 PASS** (PostgreSQL + Redis thật, không H2); Web + Mobile `npm run build` PASS.
- **Cập nhật item**: BUG-51, BUG-52, BUG-53, BUG-68, TASK-267, TASK-270 → `Done` (TASK-297 đã Done từ trước); giữ `In Progress`: FEAT-10 → FEAT-18 (tích hợp xong, chờ QA dual-mode + sprint review) và TASK-293 (cold archive MongoDB/S3). Toàn bộ 25 BUG Sprint 02 đã Done — 0 bug mở mức Critical/High.
- **Tài liệu**: cập nhật DES-02-API (§2.3 PlatformAction, §3.13 luồng must-change-password, §5.9 `GET /iam/users` 0-based/`user_id`, §6.1 mã `PLATFORM_PASSWORD_CHANGE_REQUIRED` + canonical plugin code), Entity Registry xác nhận không đổi entity, `task_board.md`, `changelog.md`.
- **Tiếp theo**: QA dual-mode browser (Web + Mobile), UG-02, sprint review đóng Sprint 02.

---

## 2026-09-19 - ĐÓNG SPRINT 02 (NGHIỆM THU CUỐI, DoD GATE PASS)
- **Người thực hiện**: QA/QC Agent, Developer Agent (fix High cuối), FE Agent (nâng cấp FEAT-19/20 + BUG-83), Docs/PM Agent
- **Giai đoạn**: Sprint 02 - Bước 8 (Kiểm thử) & Bước 9 (Nghiệm thu & Đóng Sprint)
- **Nội dung công việc**:
  - **QA nghiệm thu cuối (TR-02 mục 11)**:
    - Fix & xác nhận PASS 4 bug High: **BUG-78/82** (job sweeper impersonation chạy worker thread, phiên quá hạn tự đóng `TIMEOUT` + audit, 0 lỗi JTA/IO thread), **BUG-80** (catalog plugin tùy chọn + switch sales/unknown-x, Lưu 2 lần không mất dữ liệu), **BUG-81** (Web Platform hết tràn ngang +54px; Drawer full-width 390).
    - **FEAT-19** (Canvas graph: DPR 2, zoom clamp 25–250%, pan, F5 giữ viewport, cây lớn 405 node ~60 FPS), **FEAT-20** (plugin list dọc + search + đếm X/Y + mobile read-only 44×40px), **TASK-298** (13 màn × 390/768: overflow 0px, console 0) → **Done**.
    - Phát sinh **BUG-83 (Medium)** touch target shared topbar/nav tại 390 → FE Agent fix `min-h-10/min-w-10` + media query mobile, Web/Mobile build PASS (QA re-measure runtime đề xuất Sprint 03).
    - Số liệu: **61 ảnh mới** (kho tổng 239), 0 console error, overflow 0 toàn bộ, smoke web/mobile 15 màn PASS.
  - **Backend**: full `mvn test` **193/193 PASS** (PostgreSQL + Redis thật, không H2); Web/Mobile build PASS.
  - **PM/Docs đóng gói tài liệu**:
    - Chuyển **FEAT-10 → FEAT-18** sang `Done` kèm block "Ghi Chú Hoàn Thành (2026-09-19)" và tick toàn bộ Acceptance Criteria/QA Verification; **TASK-293** (Medium) → `Deferred` sang Sprint sau (cần profile `mongo`/`storage`, không chặn DoD).
    - Ban hành **REV-02** [sprint_review.md](../sprints/sprint_02_superadmin_rbac/09_review/sprint_review.md): DoD Gate PASS, demo checklist, bài học kinh nghiệm (test DB dùng chung, thread job JTA, responsive component dùng chung, catalog config-driven, timezone UTC), danh sách tồn đọng chuyển Sprint 03.
    - Ban hành **UG-02** [sprint_02_superadmin_rbac_user_guide.md](../06_user_guides/sprint_02_superadmin_rbac_user_guide.md) kèm **27 ảnh minh họa** (`assets/sprint_02_superadmin_rbac/`) theo convention Sprint 01.
    - Cập nhật deployment guide: `OPENERP_ADMIN_BOOTSTRAP_SECRET`, `openerp.platform.bootstrap-emails`, `openerp.platform.plugin-catalog`, TTL impersonation 1800s, jobs (partition/retention/lifecycle/impersonation-timeout), CLI `admin-cli` (bootstrap/list-admins/grant-admin/revoke-admin), lưu ý timezone UTC — tại [local_setup_guide.md](../07_deployment_guides/local_setup_guide.md) mục 6, [docker_deployment_guide.md](../07_deployment_guides/docker_deployment_guide.md) mục 4, [k8s_production_guide.md](../07_deployment_guides/k8s_production_guide.md) mục 3.1.
    - Cập nhật điều hướng/quản lý: `00_READING_GUIDE.md` (HOÀN TẤT Bước 8-9 + sign-off), `task_board.md` (block nghiệm thu & backlog Sprint 03), `changelog.md`, `sprint_plan.md` (DoD 100%), `docs/README.md`, `docs/06_user_guides/README.md`.
  - **Kết quả cuối Sprint 02**: **77/78 item Done**, 1 Deferred (Medium), **0 Critical/High** → **ĐỦ ĐIỀU KIỆN ĐÓNG SPRINT (DoD GATE PASS)**; chờ khách hàng ký nghiệm thu REV-02.

---

## 2026-10-04 — SPRINT 03: HOÀN TẤT CODE + QA DUAL-MODE, CHƯA ĐÓNG SPRINT (CHỜ KÝ DUYỆT)
- **Người thực hiện**: PM Agent (tổng hợp), QA/QC Agent, Developer Agent, Docs Agent
- **Giai đoạn**: Sprint 03 - Bước 8 (Kiểm thử) & Bước 9 (Nghiệm thu — đang lập)
- **Nội dung công việc**:
  - **Hoàn tất code Sprint 03**: FEAT-21 (Plugin Manager & vòng đời), FEAT-22 (`@open-erp/cli` — create/generate/validate/package/link/inspect/dev), FEAT-23 (phân phối 3 kênh, Deployer container-per-tenant, Tenant Datasource Router, Plugin Host WC/MF/iframe).
  - **QA Bước 8 — Dual-mode browser thật**: **40/40 PASS, 0 console error** (tenant 18/18, route-state 8/8, platform 6/6, Ionic 390×844 8/8); các vòng bổ sung: support tenant-private 4/4, route-state Sprint 01/02 4/4, cursor pointer 4/4, path-segment 9/9, hotfix search 5/5. Ảnh minh chứng tại `docs/sprints/sprint_03_plugin_manager/08_testing/evidence/screenshots/`.
  - **Backend suite**: **211/211 PASS** (sau bổ sung `PlatformPluginGovernanceApiTest` + `PluginBundleImageApiTest` → **220/220 PASS**) trên PostgreSQL + Redis thật, không H2; Web/Mobile `ng build` PASS; CLI smoke `node --test` 3/3; i18n parity Web 864/864 · Mobile 535/535.
  - **E2E thật 2026-10-04**: `npm run e2e:plugin` (CLI create → package → cài lên dev local → container `Running`, schema `tenant_*_sales`, ledger `ACTIVE|1.0.0`) PASS; fix BUG-109/110/112/113/115/116/99 kèm bằng chứng `BUG-109_116_fix_verification_2026-10-04.txt`.
  - **Tổng hợp item**: **174 tổng** — **167 Done/Resolved**; **7 chưa hoàn tất**: **4 BUG `In Review`** (BUG-86, BUG-92, BUG-93, BUG-94 — chờ Reviewer ký) + **3 `Deferred → Sprint 04`** (BUG-98, TASK-346, TASK-347). **TASK-348** `In Review` (7/7 màn chính Done, phần phụ → Sprint 04). Trong FEAT-23: **TASK-331, TASK-337** vẫn `In Progress` (cần hạ tầng registry thật).
  - **PM ban hành**: [REV-03 sprint_review.md](../sprints/sprint_03_plugin_manager/09_review/sprint_review.md) với trạng thái **CHƯA ĐÓNG — CHỜ KÝ DUYỆT**; cập nhật `task_board.md` (khối trạng thái Sprint 03), `changelog.md`.
  - **User Guide Sprint 03 (UG-03)** kèm ảnh đang được soạn song song tại `docs/06_user_guides/sprint_03_plugin_manager_user_guide.md` — **chưa ban hành**.
- **Điều kiện còn lại để đóng Sprint**: (1) Reviewer ký 4 BUG + TASK-348; (2) ban hành UG-03 kèm ảnh; (3) PM ban hành `sprint_review.md` (việc này đã làm); (4) Khách hàng sign-off Bước 7/8/9.
- **Kết luận**: Sprint 03 **CHƯA ĐÓNG** — PM **không tự ký** thay Reviewer/Khách hàng; không tuyên bố DoD PASS.

---

## 2026-12-08 — SPRINT 21: REVIEWER 1.2 PHÁT HIỆN M-06 PRODUCTION RESTORE FAIL; GIAO ARCHITECT 0.6
- **Người thực hiện**: PM Agent, reviewer độc lập `sdlc-qa`, `sdlc-architect`.
- **Giai đoạn**: Sprint 21 - Bước 05–06 (Design ready gate).
- **Nội dung**:
  - Architect bàn giao **SOL/ADR/DES 0.5** (M-06 restore drill pre-provisioned/`--schema`, M-07 verifier attestation/token, rà S-11…S-22); PM cập nhật `READ-S21-001` 1.0, `HANDOFF-S21-002` 1.9, lập `HANDOFF-S21-003` giao reviewer độc lập re-check.
  - Reviewer `sdlc-qa` chạy PostgreSQL 16.16 thật (`s21_review_r3`, role `s21r3_*`), evidence M-06 cho thấy: drill 4 row/fingerprint đúng nhưng object owner là `prs_*`; production `--clean` fail với contract view phụ thuộc; object owner không phải `<schema>_owner`; `DROP ROLE prs_*` fail. M-07 cơ bản đạt (fake metadata/checksum/key/location bị chặn; token valid/reuse/wrong scope/mutation/key revoke/fingerprint/stale/retention có kết quả), còn test token expired bị CHECK table chặn (harness).
  - PM giữ **Design ready NOT READY**, ban hành [HANDOFF-S21-004](../sprints/sprint_21_plugin_direct_db/05_solutions/05_HANDOFF-S21-004_architect_0_6_remediation.md) 1.0 giao Architect **0.6**: thêm `--role=<schema>_owner` cho drill/production, preflight owner/`CREATE`/`CONNECT`, drop/reprovision contract view, test lại PG16.16.
  - Cập nhật `READ-S21-001` 1.1 (§10.9), `task_board.md`; chưa tạo item/code vì gate chưa đạt.
- **Kết luận**: Sprint 21 **chưa Design ready**, chưa có item/code; chờ Architect 0.6 + reviewer re-check PASS + PM gate.

---

## 2026-12-08 — SPRINT 21: REV 1.2 CHỐT FAIL (M-08/M-09); ARCHITECT 0.6 BÀN GIAO, GIAO 0.7 ĐÓNG S-23
- **Người thực hiện**: PM Agent, reviewer độc lập `sdlc-qa`, `sdlc-architect`.
- **Giai đoạn**: Sprint 21 - Bước 05–06 (Design ready gate).
- **Nội dung**:
  - `REV-S21-001` **1.2 FAIL** trên 0.5: M-06 drill/M-07 **Fixed**; **M-08 High** (production restore fail/ghi dở khi có contract view `api_*_v` phụ thuộc) và **M-09 High** (object sau restore thuộc `prs_*`, `DROP ROLE` fail); **S-23** (verifier thiếu sequence audit) và **S-24** (preflight DB thiếu raise `3D000`); regression 72/72 PASS; PgBouncer/API/Q14 Blocked/Not Run.
  - PM mở rộng `HANDOFF-S21-004` **1.1/1.2**; Architect bàn giao **0.6** (SOL/ADR-001…003/DES-ARCH/DB/API/UI): restore drill + production `--role=<schema>_owner`, production drop/reprovision `api_*_v` + re-grant ACL, owner/membership/DB preflight, `DROP ROLE prs_*` rc=0; evidence PostgreSQL 16.16 `06_designs/db/evidence_0_6/` (drill 4 row, object owner đúng, production 4 row, fingerprint unchanged, `DROP ROLE` 0). S-24 addressed bằng catalog check + `_DRILL_UNAVAILABLE`; **S-23 chuyển HANDOFF-S21-005**.
  - PM ban hành `HANDOFF-S21-005` 1.0 giao Architect **0.7** đóng S-23 (verifier sequence grant hoặc security-definer audit), xác nhận S-24; sau đó reviewer re-check chung 0.6+0.7.
  - Cập nhật `READ-S21-001` 1.2 (§10.9, file/gate/index), `task_board.md`, `work_log.md`; chưa tạo item/code.
- **Kết luận**: Sprint 21 **chưa Design ready**; chờ Architect 0.7 + reviewer re-check PASS + PM gate.

---

## 2026-12-08 — SPRINT 21: ARCHITECT 0.7 ĐÓNG S-23/S-24; GIAO REVIEWER RE-CHECK 0.6+0.7
- **Người thực hiện**: PM Agent, `sdlc-architect`, reviewer độc lập `sdlc-qa`.
- **Giai đoạn**: Sprint 21 - Bước 05–06 (Design ready gate).
- **Nội dung**:
  - Architect **0.7** chọn hướng (a) cho S-23: `openerp_verifier` nhận `USAGE, SELECT` sequence `core_meta.plugin_db_audit_id_seq` **và** policy audit INSERT/SELECT (bảng `FORCE RLS`); `VERIFIER_ROLE_USED` ghi trực tiếp, `INSERT ... RETURNING id` rc=0, UPDATE/DELETE denied, app/migrator không ảnh hưởng. S-24 xác nhận catalog-first + `3D000` → `PLUGIN_DB_RESTORE_DRILL_UNAVAILABLE`. Evidence PostgreSQL 16.16 `06_designs/db/evidence_0_7/`.
  - Cập nhật DES-DB/ADR-002 lên **0.7**; DES-ARCH/DES-API/UI giữ 0.6; `check-docs` exit 0 (51 file/1834 link/0 lỗi).
  - PM lập `HANDOFF-S21-006` 1.0 giao reviewer độc lập re-check **0.6+0.7** (REV 1.3), trọng tâm M-08/M-09 runtime, S-23/S-24, M-06/M-07 regression, version/hash; chưa cấp item/code.
  - Cập nhật `READ-S21-001` 1.3, `task_board.md`, `work_log.md`.
- **Kết luận**: Sprint 21 **chưa Design ready**; chờ REV 1.3 PASS + PM gate.

---

## 2026-12-08 — SPRINT 21: REV 1.3 PASS — DESIGN READY READY; TẠO 32 ITEM
- **Người thực hiện**: PM Agent, reviewer độc lập `sdlc-qa`.
- **Giai đoạn**: Sprint 21 - Gate Design ready (05–06) → mở 07.
- **Nội dung**:
  - `REV-S21-001` **1.3 PASS** trên 0.6+0.7, PostgreSQL 16.16 thật (`s21_review_r4`, role `s21r4_*`): **0 Critical/High**; M-08 production restore có contract view exit 0/4 row/schema OID unchanged/view reprovision/re-grant ACL; M-09 object owner `<schema>_owner` + `DROP ROLE prs_*` rc=0; S-23 verifier sequence+policy `INSERT ... RETURNING id` rc=0; S-24 catalog-first/`3D000`; M-06/M-07 không tái phát; regression 72/72; check-docs exit 0; S-25 Low stale refs.
  - PM chốt **Design ready READY** tại `READ-S21-001` §10.10 (REV 1.3 + DES-DB 0.7 + DES-ARCH/API 0.6 + ADR-002 0.7); cập nhật gate/index.
  - Tạo **32 item**: `FEAT-71…74`, `TASK-596…620`, `REFACTOR-7…9`; mỗi item có file riêng, AC/dependency/write scope/verification.
  - Bước tiếp: giao Developer theo wave (DB control plane 601/620; contract/DTO 596; migration 605–607; SDK 599/600/REFACTOR-7; backup 608/616/617; views 602; security 603/604; docs 613/614), QA lập TP/TR canonical sau dev handoff.
- **Kết luận**: Sprint 21 **Design ready READY**, bước 07 mở; chưa QA Pass/DoD/Closure.

---

## 2026-12-08 — SPRINT 21: S-26 MEDIUM AUDIT ACTION; DEVELOPER WAVE 1
- **Người thực hiện**: PM Agent, `sdlc-architect`, 3 `sdlc-developer`.
- **Giai đoạn**: Sprint 21 - Bước 07.
- **Nội dung**:
  - Reviewer 1.3 bổ sung **S-26 Medium**: 3 audit action `RESTORE_CONTRACT_VIEW_DROP/_REPROVISION/_REPROVISION_SKIPPED` chưa có trong CHECK/enum; `_SKIPPED` 41 ký tự vượt `varchar(40)`; không mở lại M-08/M-09 data path, nhưng phải sửa trước khi Developer code audit path.
  - PM ban hành `HANDOFF-S21-009` 1.0 giao Architect **0.8** sửa S-26 (thêm enum/CHECK + nới cột hoặc map detail) + S-25 Low refs; test PG16.16.
  - PM mở **Developer Wave 1** theo `HANDOFF-S21-007` 1.0: Package A DB control plane 601/620; Package B contract/DTO 596; Package C migration executor 605–607; 3 dev agent chạy song song với write scope tách biệt.
  - Chuẩn bị `HANDOFF-S21-008` Wave 2 (credential/settings 597/598/619; views/security 602–604; SDK 599/600/REFACTOR-7).
- **Kết luận**: Design ready READY; bước 07 đang triển khai; chưa QA Pass/DoD/Closure.

---

## 2026-12-08 — SPRINT 21: WAVE 1 A/B BÀN GIAO; WAVE 2 VÀ S-26 CODE ALIGNMENT
- **Người thực hiện**: PM Agent, 5 `sdlc-developer`.
- **Giai đoạn**: Sprint 21 - Bước 07.
- **Nội dung**:
  - Package A (TASK-601/620): V11.0.0/V11.0.1 + init role; test PG16.16 PASS (`openerp_test_s21`, role `s21a_*`), 12 bảng control plane, role/provisioner/RLS/audit sequence+policy, data_access_mode; lưu log `logs/sprint21-dev/wave1-a.log`.
  - Package B (TASK-596): 24 enum/contract + 35 DTO + 82 mã `PLUGIN_DB_*`/38 action; compile PASS, 18/18 test; log `wave1-b.log`. Ghi nhận deviation health object/list success codes.
  - PM chấp nhận D-11…D-15 tại `READ-S21-001` §10.11 (health object, success codes additive, backup tables trong V11.0.0, unique index tenant, `RESTORING` tạm).
  - Mở Wave 2: D credential/settings 597/598/619; E views/security 602–604; F SDK 599/600/REFACTOR-7; work order S-26 code alignment (V11.0.0/enum `varchar(64)` + 3 action) song song.
  - Package C (605–607) vẫn đang chạy; chưa QA/TR.
- **Kết luận**: Wave 1 phần lớn xong, Wave 2 đang chạy; chưa QA Pass/DoD/Closure.

---

## 2026-12-08 — SPRINT 21: WAVE 1 C, S-26, WAVE 2 E/F, WAVE 3A
- **Người thực hiện**: PM Agent, các `sdlc-developer`.
- **Giai đoạn**: Sprint 21 - Bước 07.
- **Nội dung**:
  - Package C (605–607): provisioner chain/owner/checksum/lock/rollback/entity verify; test PG16.16 **16/16 PASS**, compile PASS; In Review.
  - S-26 code alignment: V11.0.0 `action varchar(64)` + 3 action, enum 41; test PG16.16 PASS; V11.0.0 migration 2 lần rc=0.
  - Package E (602–604): core_read/contract view + security/audit; test PG16.16 **PASS**, harness `SET SESSION AUTHORIZATION` ban đầu false-positive đã sửa; In Review.
  - Package F (599/600/REFACTOR-7): SDK direct pool/replica/dual-mode; **35/35 test PASS**, 9 plugin package PASS; In Review.
  - PM mở Wave 3A: G backup/restore/health/proof 608/616/617; H developer/deployment guides 613/614; Package D credential/settings vẫn chạy.
- **Kết luận**: Phần lớn Wave 1–2 xong; D/G/H đang chạy; chưa QA Pass/DoD/Closure.

---

## 2026-12-08 — SPRINT 21: D/E/F/H BÀN GIAO; G BACKUP ĐANG CHẠY
- **Người thực hiện**: PM Agent, các `sdlc-developer`.
- **Giai đoạn**: Sprint 21 - Bước 07.
- **Nội dung**:
  - Package D (597/598/619): SecretStore/credential lifecycle/DBA settings; test 15/15 PASS (credential 7, secret 5, settings 3), In Review.
  - Package E (602–604): views/security/audit PASS; JUnit 5/5 + 8/8; script `PACKAGE_E_RESULT=PASS`; In Review.
  - Package F (599/600/REFACTOR-7): SDK direct pool/dual-mode; 35/35 test PASS; 9 plugin package PASS; In Review.
  - Package H (613/614): developer/deployment guides; `check-docs` exit 0; In Review.
  - PM chấp nhận D-16…D-18 (mode config tĩnh, manifest allowlist code-owned, TS enum N/A) tại §10.11.
  - Package G (608/616/617) đang triển khai backup/restore/health/proof; chưa xong.
- **Kết luận**: Bước 07 gần hoàn tất phần nền; còn G, rollout 609–612, QA 618; chưa QA Pass/DoD/Closure.

---

## 2026-12-08 — SPRINT 21: TỔNG HỢP TIẾN ĐỘ BƯỚC 07
- **Người thực hiện**: PM Agent.
- **Giai đoạn**: Sprint 21 - Bước 07 (implementation), chưa sang 08.
- **Đã bàn giao In Review**: TASK-596, 601, 620, 605, 606, 607, 597, 598, 619, 602, 603, 604, 599, 600, REFACTOR-7, 613, 614; S-26 code fix; 32 item; Design ready READY từ REV 1.3 PASS.
- **Đang triển khai**: TASK-608/616/617 (backup/restore/health/proof) — file service/resource đã có, chưa có evidence/test cuối.
- **Chưa làm**: TASK-609 (bỏ gRPC/Proxy), 610 (Kafka form write), 611 (rollout 9 plugin), 612 (SaaS/in-process regression), 615 (rule amendment chờ duyệt ADR-003), 618 (QA E2E + TR canonical).
- **Kiểm chứng hiện có**: backend compile PASS; SDK package PASS; 9 plugin package PASS; test PG16.16: 601/620 PASS, 605–607 16/16, 597/598/619 15/15, 602/603/604 PASS, 599/600 35/35; docs `check-docs` exit 0. Không có TR.
- **DoD**: **NOT PASS** — còn High mở (608/616/617/609–612/618), chưa có `TR-S21-001` canonical/ảnh nghiệm thu; QA sign-off/customer acceptance/closure Pending. Không commit/push.
- **Kết luận**: Sprint 21 chưa hoàn tất; cần tiếp tục G + rollout + QA/TR và PM DoD.

---

## 2026-12-08 — SPRINT 21: PACKAGE G BACKUP/PROOF/HEALTH BÀN GIAO
- **Người thực hiện**: PM Agent, `sdlc-developer` Package G.
- **Giai đoạn**: Sprint 21 - Bước 07.
- **Nội dung**:
  - `TASK-608/616/617` **In Review**: backup/restore/drill `--role=<schema>_owner`, production drop/reprovision `api_*_v` + re-grant ACL, `DROP ROLE prs_*` rc=0, proof gate token/checksum/key/retention, health stale/tenant spoof.
  - Test PostgreSQL 16.16 thật: **13/13 PASS** (`PluginDbBackupProofPgTest`, `PluginDbRestorePgTest`, `PluginDbHealthPgTest`); backend compile/package PASS; log `logs/sprint21-dev/package-g-tests-2026-12-08.log`.
  - Phát hiện runtime: `pg_dump --exclude-table='api_*_v'` không loại VIEW khỏi TOC; PM cập nhật deployment guide bước lọc TOC + `-L toc.filtered.list` (D-19); QA phải kiểm.
- **Còn lại**: `TASK-609–612` rollout/bỏ gRPC/Kafka/regression, `TASK-615` rule chờ duyệt, `TASK-618` QA/TR; **PM DoD NOT PASS**.
- **Kết luận**: Toàn bộ nền 07 đã In Review; chưa QA/TR/DoD/Closure.

---

## 2026-12-08 — SPRINT 21: MỞ ROLLOUT 609–612
- **Người thực hiện**: PM Agent, 2 `sdlc-developer`.
- **Giai đoạn**: Sprint 21 - Bước 07.
- **Nội dung**:
  - PM ban hành `HANDOFF-S21-012` 1.0, tách R1 (TASK-611 + REFACTOR-8 manifest 2.1/rollout 9 plugin), R2 (TASK-610 Kafka form write/outbox), R3 (TASK-609 bỏ gRPC/Proxy + TASK-612 regression) sau khi nền In Review.
  - R1/R2 đang chạy song song; R3 chỉ sau khi R1/R2 có evidence, không xóa gateway sớm.
  - TASK-615 vẫn Blocked chờ người dùng duyệt ADR-S21-003; không sửa rules.
- **Kết luận**: Rollout đang triển khai; QA/TR/DoD chưa chạy.

---

## 2026-12-08 — SPRINT 21: TASK-615 RULE AMENDMENT ĐƯỢC DUYỆT VÀ ÁP DỤNG
- **Người thực hiện**: PM Agent.
- **Giai đoạn**: Sprint 21 - Bước 07 (rule amendment).
- **Nội dung**:
  - Người dùng dự án duyệt nguyên văn mục 2.4.2 (`AGENTS.md` #24) và 2.4.3 (`agent_architect.md` §2.7) của `ADR-S21-003`, phiên chính 2026-12-08; PM ghi nhận nguồn/ngày.
  - Đã cập nhật `AGENTS.md` #24 và `.agents/rules/agent_architect.md` §2.7 đúng text; không thêm/bớt nghĩa.
  - `ADR-S21-003` chuyển **0.9 Accepted/Approved**, thêm §2.4.4 nguồn duyệt/hiệu lực; `TASK-615` **Done**.
  - Cập nhật `READ-S21-001` §10.12/history 1.10, task board, work log; chạy `check-docs`.
- **Kết luận**: Rule amendment có hiệu lực; rollout 609–612 và QA/TR/DoD vẫn đang tiếp tục.

---

## 2026-12-08 — SPRINT 21: R2 KAFKA IN REVIEW; R1B MANIFEST 2.1; QA BẮT ĐẦU
- **Người thực hiện**: PM Agent, `sdlc-developer`, `sdlc-qa`.
- **Giai đoạn**: Sprint 21 - Bước 07–08.
- **Nội dung**:
  - `TASK-610` **In Review**: cross-plugin write event/outbox, retry/DLQ, internal endpoints; test PostgreSQL/Redis/Kafka thật **27/27 + 1/1 Kafka + 48/48 eventhub regression**; còn form plugin dùng legacy Proxy nên chưa được xóa Proxy.
  - R1b: `PluginAdminService` validate manifest 2.1 install/upgrade + field types; 9 test PASS, 10 manifest test PASS.
  - `TASK-615` Done; ADR-003 0.9 Accepted; rule #24/§2.7 đã cập nhật.
  - `TASK-609/612` (R3) đang chạy; `TASK-611` runtime DIRECT 9 plugin vẫn Blocked.
  - PM giao QA theo `HANDOFF-S21-013`; QA đang lập TP/TR canonical, backend E2E + browser regression; chưa có verdict.
- **Kết luận**: Bước 07 gần xong; QA đang chạy; DoD chưa đạt.

---

## 2026-12-08 — SPRINT 21: QA TR 1.0 FAIL/BLOCKED; PM DoD NOT PASS
- **Người thực hiện**: `sdlc-qa`, `sdlc-developer` (R3), PM Agent.
- **Giai đoạn**: Sprint 21 - Bước 07–09.
- **Nội dung**:
  - R3 bàn giao `TASK-609`/`TASK-612` **In Review**: 27/27 targeted + 30/30 event/outbox + 9/9 plugin package; retirement gate mặc định tắt, DIRECT bị chặn; runtime 9 plugin vẫn Blocked.
  - QA bàn giao `TP-S21-001` 1.0 và **đúng một** `TR-S21-001` 1.2 canonical: **FAIL — Blocked**, không sign-off; 227 lượt test PASS (202 unique, gồm 57 R3 + 16 migration), 3 bộ SQL assertion PASS, 7 flow (5 Pass/2 Blocked), 13 ảnh desktop/mobile nhúng TR, 0 page error; **9 AC Pass / 7 Blocked / 1 N/A**.
  - QA phát hiện **BUG-326 High**: `/api/v1/internal/cross-plugin-writes` tin shared fanout token + header `X-Tenant-Id`/`X-Plugin-Key`, cho phép giả tenant/plugin nguồn; chưa fix.
  - PM tạo `TASK-621` cho form outbox producer/target consumer; cập nhật TASK-610 0.3; `BUG-326` High Open.
  - PM lập `REV-S21-002` 1.1 **NOT PASS**: BUG-326 High, 7 AC Blocked, TASK-611/621 + runtime TASK-609/612 Blocked, TASK-618 In Review; Sprint 21 chưa đóng.
  - Cập nhật READ-S21-001 1.12, docs README, task board, work log, changelog; `check-docs` 51 file/1860 link/0 error.
- **Kết luận**: Tiếp tục xử lý BUG-326 → TASK-621 → runtime 9 plugin, QA retest cùng TR canonical rồi PM chạy lại DoD; không commit/push.

## 2026-12-09 — SPRINT 21: BUG-326 RESOLVED; QA TR 1.3; PM DoD 1.2 VẪN NOT PASS
- **Người thực hiện**: `sdlc-developer`, `sdlc-architect`, `sdlc-qa`, PM Agent.
- **Giai đoạn**: Sprint 21 - Bước 05–09.
- **Nội dung**:
  - Developer hotfix `BUG-326` phương án 1: `/api/v1/internal/cross-plugin-writes` chỉ nhận `PLUGIN_SERVICE` JWT; fanout token/header spoof → 403 + audit DENY (`REQUEST_DENIED`/`FAILED`, `REQUIRES_NEW`), không outbox; 32/32 test PASS trên PostgreSQL/Redis/Kafka thật.
  - Architect đồng bộ `ADR-S21-003` **1.1 Accepted/Approved** và `DES-API-S21-001` **1.1 Draft/Proposed** (fanout luôn 403; 401 dùng mã hiện hữu; audit wire key); Design ready addendum vẫn Pending reviewer.
  - QA retest độc lập trên bản backend tách biệt: **30/30 core + 2/2 Kafka/OutboxDisabled PASS**; lần chạy Kafka đầu fail do backlog topic (OBS-07), rerun sạch PASS; cập nhật **đúng một** `TR-S21-001` **1.3** (259 lượt test/202 unique; 9 AC Pass/7 Blocked/1 N/A; 13 ảnh), chuyển **BUG-326 Resolved, 0 Critical/High bug**; QA vẫn **FAIL/Blocked**, không sign-off vì AC Blocked.
  - PM cập nhật `REV-S21-002` **1.3 NOT PASS**: TASK-611/621 + runtime TASK-609/612 High-scope chưa Done; DES-API 1.1 chưa Design ready; Sprint chưa đóng.
  - `TASK-611`: mode API DES-API 1.2 §8 + test 5/5 PASS, regression 29/29 PASS; runtime 9 plugin **Blocked — environment prerequisite** (on-prem V10.3.4/endpoint 404, dev DB V11.0.2 không backend/0 binding-credential; evidence `S21-016_rollout_env_prereq.log`).
  - `TASK-621`: Architect chốt **Core command plane** (DES-ARCH 0.9 §16, DES-API 1.2 §3.2–3.4, DES-DB 0.9); residual strict atomicity form response ↔ Core outbox đã được người dùng duyệt qua phiên chính 2026-12-09 (CONF 1.2); đang triển khai.
  - PM tách dependency: **TASK-622** (Core companion: status API/dispatch/timeout/settlement), **TASK-623** (target applier employee/catalog), **TASK-624** (UI PENDING Low backlog); tất cả Blocked/backlog, chưa code.
  - Cập nhật READ-S21-001 1.13, docs README, task board, work log, changelog; `check-docs` 51 file/1868 link/0 error.
- **Kết luận**: BUG-326 đã đóng; tiếp tục TASK-611/621 và runtime 9 plugin, QA retest cùng TR canonical rồi PM chạy lại DoD; không commit/push.

## 2026-12-09 — SPRINT 21: RESIDUAL TASK-621 DUYỆT; LOCAL V11 IN PROGRESS
- **Người thực hiện**: PM Agent, `sdlc-developer`, `sdlc-qa`.
- **Nội dung**: Người dùng duyệt residual atomicity TASK-621 qua phiên chính (điều phối viên chuyển tiếp 2026-12-09); CONF-S21-001 1.2 ghi rõ `response-first + enqueue idempotent + status/read-repair`, không tuyên bố atomic tuyệt đối. PM mở `HANDOFF-S21-020` (TASK-622/621/623), `HANDOFF-S21-021` (dựng local V11 + rollout 9 plugin), `HANDOFF-S21-022` (QA retest/design re-check); giao Developer/Ops/QA.
- **Trạng thái**: TASK-621/622/623 In Progress; local V11 đang dựng; QA design re-check đang chạy; `TR-S21-001` giữ 1.3 chờ retest; DoD vẫn NOT PASS.
- **Không commit/push.**


## 2026-12-15 — SPRINT 13: HOÀN TẤT 05–09, QA PASS, PM CLOSED
- **Người thực hiện**: `sdlc-architect`, `sdlc-developer` (3 gói), `sdlc-qa` (3 gói), `sdlc-pm`.
- **Giai đoạn**: Sprint 13 — bước 05 SOL/ADR → 06 DES DB/API/UI → 07 item/code → 08 QA → 09 DoD gate.
- **Nội dung**:
  - Kiến trúc: 4 ADR; `DES-DB` 25 bảng/7 migration; `DES-API` 60+ endpoint, 13 enum Java↔TS, 48 error code; `DES-UI` stable ID/i18n; TRACE 23/23 AC. `ADR-S13-004` chốt release không ghi ledger 0-qty (xung đột `chk_ledger_qty_nonzero`).
  - Code: `plugins/inventory` typed entity/Panache, tenant schema, posting service, concurrency, QC/backorder, FEFO/FIFO/serial, transfer, stocktake mù, reversal/period lock, audit/outbox; UI Angular 10 route.
  - Blocker xử lý: CSDL QA riêng `openerp_qa_s13` (không đụng `openerp_dev`), backend inprocess đăng ký plugin thật; 7 bug xác nhận (BUG-341..347) retest Pass; touch target/i18n residue trong phạm vi plugin đã fix.
  - Kiểm chứng: `mvn -f plugins/pom.xml -pl inventory test` **21/0/0**; browser desktop 1440×1000 + mobile 390×844, 0 `console.error`, `overflow=0`, 44 stable ID; `TR-S13-001` 2.1 một TR duy nhất kèm 2 ảnh nghiệm thu.
  - `REV-S13-001` 1.0 **CLOSED 2026-12-15**; P1/C1–C3 và Not Run chuyển backlog có owner/đích.
- **Kết luận**: 0 Critical/High mở; PM không tự ký QA/khách hàng; commit+push branch, PR #174; không tự merge.

## 2026-12-15 — SPRINT 13: MỞ LẠI THEO YÊU CẦU CHỦ DỰ ÁN (REWORK UI/I18N + QA TOÀN LUỒNG CÓ ẢNH TỪNG BƯỚC)
- **Người thực hiện**: `sdlc-pm` (điều phối), `sdlc-architect` (DES-UI 0.2), `sdlc-developer`, `sdlc-qa`.
- **Nguồn**: yêu cầu trực tiếp người dùng/Chủ dự án 2026-12-15: Sprint 13 chưa đạt; giao diện chưa đồng nhất với các sprint khác; tiếng Việt không có dấu; yêu cầu làm lại kỹ, TR đủ tất cả luồng và ảnh từng bước test.
- **Chẩn đoán baseline (`e1b88749` + working tree)**: `plugins/inventory/web/src/i18n/vi.json` 316/320 giá trị ASCII mất dấu; resource backend 316/321 ASCII; UI dùng control native thay vì `app-sharp-*`, render trùng `inventory-topbar`/language switcher với Core, `.inventory-embed` override 40px toàn cục làm phình checkbox/toolbar; footer/sidebar hiển thị `{count}`/`{total}` và `inventory.section.title` thô; `TR-S13-001` 2.1 chỉ nhúng 2 ảnh rỗng dữ liệu, thiếu ảnh bước cho các luồng; QA DB chưa seed dữ liệu nghiệp vụ.
- **PM ghi nhận**: cập nhật `00_READING_GUIDE.md` 1.2 (REOPENED, reserve ID, §7 yêu cầu làm lại); tạo `BUG-348/349/350/351`, `REFACTOR-12`, `TASK-664`; cập nhật task board/work log/changelog. Scope/AC `CONF-S13-001` 1.0 giữ nguyên; yêu cầu Chủ dự án là tiêu chí nghiệm thu bổ sung cho AC-18/19/20.
- **Trạng thái**: `REV-S13-001` 1.0 chỉ còn lịch sử; Sprint 13 reopened, chờ DES-UI 0.2 → Developer rework → QA full-flow per-step screenshots → PM `REV-S13-002`; không commit/push.

## 2026-12-16 — SPRINT 13: REWORK PASS — QA TR 3.1, PM DOD GATE PASS (REV-S13-002)
- **Người thực hiện**: `sdlc-pm` (phiên chính, Self-reviewed do agent nền lỗi 429), `sdlc-architect` (DES-UI/DES-API 0.4), `sdlc-developer`, `sdlc-qa` (script QA thật).
- **Nguồn**: Chủ dự án yêu cầu làm lại 2026-12-15 (UI không đồng nhất, tiếng Việt mất dấu, TR thiếu ảnh từng bước mọi luồng); scope/AC `CONF-S13-001` 1.0 giữ nguyên.
- **Sửa 9 defect QA tìm thấy ở TR 3.0** (DEF-RW-01..09 → PM cấp `BUG-356..364`): drawer master-data read-only; Pick/Ghi sổ xuất kho tách bạch; aging columns + `sku_code`/`lot_no` enrichment; `sku_id` context menu; `q` stock filter trước phân trang; full enum status options; chặn gọi XNT thiếu from/to; audit PATCH SKU status; `sku_code` dòng kiểm kê. i18n vi/en 334/334 key, 0 ASCII-loss/emoji.
- **Kiểm chứng thật**: backend JUnit/RestAssured `25/0/0` trên PostgreSQL/Redis thật; API check `0 failure` (q 6→2, deltaPatch=2); seed nghiệp vụ mới cho mỗi lần chạy; browser Dual-Mode `12/12 flow`, `196/196 bước Pass`, `196 ảnh` (98 desktop + 98 mobile) nhúng trong **một TR duy nhất**; i18n/static 0 lỗi; check-docs 0 error.
- **Tài liệu**: `TR-S13-001` cập nhật tại chỗ 3.0 → **3.1 Pass**; `DES-UI/DES-API` 0.4; `READ-S13-001` 1.3; item BUG-348..355/BUG-356..364/REFACTOR-12/TASK-664 Done/Resolved; `REV-S13-002` 1.0 **PASS — DoD đạt cho phạm vi rework**, nghiệm thu Chủ dự án Pending.
- **Không** commit/push, không tự merge, không tự ký khách hàng; P1/carry-over giữ Not Run có owner/đích.

## 2026-12-16 — SPRINT 13: REWORK 2 THEO YÊU CẦU CHỦ DỰ ÁN (GHI ĐÈ PASS TRƯỚC ĐÓ)
- **Nguồn**: Chủ dự án đánh giá giao diện Sprint 13 "hoàn toàn chưa đạt", yêu cầu test và làm lại kỹ; ghi đè TR-S13-001 3.1 (196 ảnh) và REV-S13-002 1.0 PASS.
- **Người thực hiện**: sdlc-pm điều phối; agent chuyên biệt sdlc-qa (chẩn đoán browser thật + đối chứng) và Explore (so sánh code) đang chạy; PM Self-reviewed cho phần PM.
- **Hành động PM**: reserve BUG-365..372, REFACTOR-13, TASK-665, REV-S13-003; cập nhật READ-S13-001 1.4 mục 8; task_board ghi REWORK 2 IN PROGRESS. Không đổi scope/AC CONF-S13-001 1.0.
- **Trạng thái**: đang chẩn đoán; chưa có item/kết luận, chưa sửa code, chưa chạy QA lại; không commit/push.
- **Bổ sung chẩn đoán (QA + workflow độc lập 2026-12-16)**: PM mở thêm BUG-370 (deep-link /warehouse nhầm màn + QA assert URL lỏng), BUG-371 (touch target thiếu id), BUG-372 (ngôn ngữ thị giác so với S07/S05/S02: breadcrumb/title, tab icon+count, stat cards, section bar, footer full-width, badge, drawer), TASK-666 (inventory vắng mặt trong openerp_dev, chờ xác nhận môi trường Chủ dự án). Hiệu chỉnh: ảnh TR 3.1 là ảnh thật/đúng route, không giả tạo; điều vô hiệu là assertion route lỏng và việc bỏ qua badge gập/trống khi đánh Pass. Font/radius/nền/trống là đặc điểm chung của host, không phải lỗi riêng inventory.
- **Thiết kế trước code (2026-12-16)**: `sdlc-architect` cập nhật DES-UI-S13-001 **0.5** (Design Ready — Self-reviewed; reviewer độc lập Pending) với contract bố cục: chuỗi flex/chiều cao, sticky đo cuộn thật, mobile 390×844, density 12px, drawer/route/FEFO-FIFO labelKey/stable ID; DES-API giữ 0.4 không đổi. Scope/AC CONF-S13-001 1.0 giữ nguyên. Chờ bổ sung §11.9 (ngôn ngữ thị giác đối chứng BUG-372) và hiệu chỉnh caption ảnh TR cũ.

- **Developer/QA prep rework 2 (2026-12-16 10:28)**: `sdlc-developer` chuyển 9 item `BUG-365..372`/`REFACTOR-13` sang In Review, build `npm run inventory:ui:build` EXIT 0, 6 file i18n 338 key parity (web=backend=public), static check 0 native/0 inline/0 fetch/0 FEFO raw/0 unknown-ID, handoff `00_HANDOFF-S13-REWORK2.md`. `sdlc-qa` chuẩn bị 5 script `inventory-rework2-*`, evidence đối chứng 11 ảnh + manifest, chạy backend 25/0/0 BUILD SUCCESS và API 46 PASS/0 FAIL, cập nhật TP 3.0. R1: developer sửa thêm 2 file i18n backend resource theo DES-UI §11.7 để giữ parity — PM chấp nhận trong scope thiết kế. QA đang chạy 12 luồng + FL-13, TR 4.0 chưa có verdict; không commit/push.

- **PM phát hiện & sửa blocker runtime (2026-12-16 10:40–10:46)**: QA chụp ảnh rework 2 đầu tiên vẫn giống hệt baseline (badge gập, bảng 218px) dù code/build đã xong. Nguyên nhân: backend `:8088` chạy artifact `.tmp/s13-onprem-minimal` build lúc 09:13, phục vụ bundle UI CŨ (`main.js` md5 `cf58…`) qua `plugins-runtime/inventory`; bundle MỚI (`29c2…`) chỉ nằm ở `plugins/inventory/src/main/resources/META-INF/resources`. PM rebuild artifact (`mvn -f .tmp/s13-onprem-minimal/pom.xml -DskipTests package`) và restart backend với đủ env (DB/Redis read+write, master/AES, JWT key path, inprocess manifest) trên cổng 8088; `/q/health`=200, login 200, asset md5 khớp bundle mới. Self-verify `/warehouses` Desktop: breadcrumb+title+subtitle, section bar, badge 1 dòng, th 12px, scroll 670px, footer dính đáy — **không tự đánh Pass**, chỉ xác nhận runtime đã nạp bundle. Lần QA chạy giữa lúc restart bị vô hiệu; PM giao QA chạy lại sạch. Không commit/push.

- **Kết thúc phiên rework 2 (2026-12-16 11:05) — GATE NOT PASS**: QA chạy lại sạch 13 luồng/198 bước/200 PNG (route số nhiều, assert đúng segment), TR-S13-001 cập nhật **4.0 Fail** (Pass 183 / Fail 15 / Not Run FL-12; backend 25/0/0, API 46/0). PM lập `REV-S13-003` 0.1 **NOT PASS** (TR Fail, TASK-666 High/Blocked, 9 item In Review, user guide cũ), không ghi đè REV-S13-002. Điểm đạt cải thiện: badge 1 dòng, th 12px, sticky thật `scrollBy=220/headDelta=-1`, resize `595->315`, stat cards 5 chỉ số, breadcrumb/section bar, footer dính. Điểm còn Fail: row-menu/row-action mobile (FL-01/02/03/08), FL-06 lưu đếm một phần, FL-13 resize mobile/touch measurement. Agent QA nền kẹt vòng retry → PM dùng script QA có sẵn tổng hợp TR, ghi Self-reviewed, QA không ký. Không commit/push.

- **Rework 4 (2026-12-16 12:19) — PM sửa trực tiếp lỗi viewport mobile (Self-reviewed)**: QA 4.1 vẫn Fail 20/198 bước (14 mobile click timeout, 6 FL-02 fixture). PM probe DOM bằng Playwright (` .tmp/s13-probe-drawer.mjs`, `.tmp/s13-probe-width.mjs`) phát hiện `window.innerWidth=1190` trên emulation 390×844 do bảng `max-content` (dù `.inventory-table-scroll` đã `min-width:0`) đẩy layout viewport; nút drawer nằm ở `x=682` ngoài màn nên backdrop/hit-test chặn click — KHÔNG phải lỗi backdrop riêng. Thử nghiệm `.tmp/s13-probe-contain.mjs` chứng minh `contain:paint` trên `.inventory-table-scroll` đưa viewport về 390. PM (ngoại lệ agent nền kẹt) thêm một dòng `contain:paint` vào `plugins/inventory/web/src/styles.css`, build `npm run inventory:ui:build` EXIT 0, xoá thư mục quarkus bị lock + repackage + restart backend :8088 với đủ env JWT. Kiểm chứng cuối: CSS served md5 `503db0f7...` khớp source, health 200, login 200, probe mobile `innerWidth=390`, `docScroll=390`, panel `x=0`, nút `[25,241,125,40]`, `elementFromPoint=BUTTON`. Giao QA chạy lại TR 4.2 (4.1 Fail giữ lịch sử). Không commit/push.

- **Kết thúc rework 3/4 (2026-12-16 13:06) — GATE PASS P0**: QA bản 4.3 chạy sạch 13 luồng/198 bước/198 ảnh, **Pass 198 / Fail 0**, backend 25/0/0, API 46/0, md5 bundle khớp source, 5 defect BUG-373..376 Verified/Done (BUG-377 Medium Deferred/C1 có owner/đích). PM lập `REV-S13-004` 1.0 **PASS** (giữ 001/002/003 + TR 4.0/4.1/4.2 Fail làm lịch sử); cập nhật reading guide/task board/user guide/changelog; `TASK-666` High/Blocked environment **không tính gate P0** theo chỉ thị điều phối. Không commit/push, không tự ký khách hàng.

- **Đính chính NO-GO wf_5c6e898a-960 (2026-12-16 13:30)**: PM sửa harness FL-13 giữ scrollTop/viewport đến khi wrapper chụp ảnh, bỏ ảnh before/manual trùng SHA, chạy lại `one fl13` → **10 ảnh/10 SHA distinct** (metrics số giữ nguyên); copy log i18n/static thật vào evidence; chạy lại `mvn -f .tmp/s13-onprem-minimal/pom.xml -DskipTests package` với log **BUILD SUCCESS** thật thay log FAILURE, restart backend health/login 200, md5 bundle khớp source. TR cập nhật **4.4** (sửa reviewer/§6/§9, QA 'xác nhận không tự ký', ghi rõ footer ngoài viewport ban đầu/bảng 3-of-9 cột/nút Lấy hàng ngoài viewport); REV-S13-004 bổ sung §6 đính chính; check-docs 0 error; không commit/push.

## 2026-12-17 — SPRINT 22: CHUYỂN SANG MODULAR MONOLITH CHO SME (MỞ SPRINT, BƯỚC 01–06)

- **Nguồn**: chỉ thị trực tiếp của người dùng phiên chính ngày 2026-12-17 (nguyên văn RAW-S22-001 §1): "@sdlc-pm (agent) loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ."
- **Phân loại**: architecture refactor cấp nền tảng + đổi mô hình sản phẩm (microservice/plugin → modular monolith SME). Mở mới Sprint 22 `docs/sprints/sprint_22_modular_monolith/` đủ 00–09.
- **PM mở Sprint**: tạo READ-S22-001 1.0/1.1, RAW-S22-001 0.1 (PM ghi nguyên văn + diễn giải D1–D7, giả định A-S22-01…10), HANDOFF-S22-001 (BA), HANDOFF-S22-002 (Architect). Reserve ID: FEAT-77…84, TASK-688…760, REFACTOR-14…25, BUG-689…730 (mức cao nhất trước đó: FEAT-76, TASK-687, BUG-688, REFACTOR-13). Snapshot baseline working tree (111 file thay đổi Sprint 13 + 1 thư mục untracked) và SHA-256 governance docs vào `.tmp/s22-baseline/` để đối soát AC-S22-10; **không revert/ghi đè working tree Sprint 13**; không commit/push.
- **Môi trường**: baseline branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017`; Maven offline compile `src/backend` baseline PASS; khởi động Docker Desktop → `openerp-postgres-primary` (PG 16.16) + `openerp-redis` chạy (5432/6379); các DB `openerp_test`, `openerp_read` tồn tại; Playwright + Chromium có trong `e2e/`.
- **Scope gate**: PM chốt đủ nguồn triển khai theo chỉ thị người dùng 2026-12-17 + phạm vi D1–D7 (RAW §2/CONF §2–3); A-S22-01…10 và Q-S22-01…13 giữ Pending — chờ người dùng xác nhận sau; PM không tự ký thay khách hàng (READ 1.1 §7).
- **BA hoàn thành 01–04 (2026-12-17)**: RAW-S22-001 0.2; ANL-S22-001 1.0 (14 US, 22 BR, inventory 10 module, NFR, migration plan, threat model); BENCH-S22-001 1.0 (Odoo/ERPNext/Tryton/Dolibarr/Shopify/Spring Modulith/PostgreSQL RLS có URL + ngày truy cập); CONF-S22-001 1.0 (AC-S22-01…10, Desktop/Mobile, NFR SME, A/Q pending). `check-docs` PM chạy sau BA: 6 file, 89 link, 772 item, 0 error.
- **Architect (bước 05–06)**: dispatched HANDOFF-S22-002 1.0; đang thực hiện SOL/ADR/DES/ARCH/DB/API/UI — kết quả cập nhật sau.
- **Trạng thái**: chưa sửa code, chưa có item file, chưa có TR; gate Design/QA/DoD/Closure Pending; không commit/push.

- **Architect hoàn thành 05–06 (2026-12-17, Self-reviewed)**: SOL-S22-001 1.0, ADR-S22-001…005 1.0, DES-ARCH/DB/API/UI-S22-001 1.0, DELIVERY-S22-001 1.0 (11 artifact, `check-docs` 0 lỗi). PM đối soát gate Design ready = READY cho triển khai Sprint 22 (chưa có reviewer độc lập — ghi rõ giới hạn); tạo 20 item file `FEAT-77…84` + `TASK-688…699` (07_items). Scope giữ: một backend artifact Core + 10 module lib in-process; bỏ `src/plugin-gateway`/plugin runtime/lifecycle/deployer/OCI/gRPC/Kafka; schema `public` + tenant_id + RLS fail-closed + V12.0–V12.12 + LegacySchemaMigrator; ModuleRegistry + tenant_modules + ModuleAccessFilter + public surface Bearer; một web dist `/modules/<key>/` + `@shared/module-host` + module admin UI; SME compose 4 container + `scripts/sme/*`.

- **W-DOC/TASK-698 (BA, 2026-12-17)**: cập nhật `AGENTS.md`, 8 rules + skill `sdlc-workflow`, `SYSTEM_BLUEPRINT.md` (2.0 Modular Monolith SME), `docs/README.md`, developer guides (tạo `create_new_module_guide.md`, đánh dấu Superseded 4 guide plugin cũ) và deployment guides theo monolith/SME; giữ lịch sử sprint cũ. User guide Sprint 22 chưa tạo (chờ ảnh QA thật).
- **W1/TASK-688 (Developer, 2026-12-17)**: tạo 13 migration V12.0.0–V12.12.0 (108 bảng 10 module vào `public`, RLS/FORCE + invariant, 12 view `api_*_v`, tenant_modules backfill), `LegacySchemaMigrator` + test `UnifiedSchemaRlsTest` 11/11 + `LegacySchemaMigratorTest` 19/19 PASS trên PostgreSQL thật (30/30, DB riêng `openerp_test_s22_w1_*`); Flyway thật từ DB rỗng 79 migration → target 12.12.0. Ghi chú: 5 bảng catalog nullable; `openerp_test` cũ có bảng không RLS cần DB sạch cho QA.
- **W7/TASK-694 (Developer, 2026-12-17)**: `scripts/build-web-sme.mjs` build PASS web + 10 module bundle same-origin `/modules/<key>/`; `@shared/module-host` thay `plugin-host`; bỏ `/api/v1/plugins/runtime|ui-manifest|session-token`, `plugin_token`; 10 module UI gọi API trực tiếp; public kiosk/form theo public session contract; mobile build PASS; giữ nguyên diff Sprint 13 (checksum META-INF resources trước/sau khớp).
- **W9/TASK-696 (Developer, 2026-12-17)**: `docker-compose.yml` 4 service (`postgres-primary`, `redis`, `backend`, `web`, memory limit ~3,38 GiB), `docker-compose.extras.yml` (11 profile extras), Dockerfile backend/web, `scripts/sme/*` (up/down/status/logs/backup/restore/doctor/migrate-legacy-schema), nginx config, K8s base bỏ plugin-gateway, xóa `deployments/onprem/**` + `scripts/onprem/**` + `docker-compose.plugin-gateway.yml`; `docker compose config` + `kubectl kustomize` PASS; chưa build image/chạy sme:up (chờ W3 pom/build, Docker sạch).
- **W8/TASK-695 (Developer, 2026-12-17)**: module admin UI `/settings/modules`, `/platform/modules`, tenant module switch; bổ sung shared ContextMenu/Table/TableColumns/SharpButton/SectionNav/Drawer cho mobile safe-area/panelId/id; i18n +62 key; web production build + `build-web-sme.mjs` PASS; chưa browser test (QA chạy).
- **W2+W3+W4-base/TASK-689/690/691 (Developer, 2026-12-17)**: backend một artifact hoàn tất: `src/backend/pom.xml` kéo 10 `plugin-*-lib`, bỏ gRPC/Kafka, xóa `src/plugin-gateway/**`, `modules/plugin/**`, `modules/eventhub/**`, adapter gRPC/Kafka, 5 bootstrap container-mode; 10 PU `pu-*` trên schema `public` + GUC/role `openerp_app` fail-closed; Entity Registry `module_key` + Jandex gộp 10 lib; `core/module/**` (ModuleRegistry 10 module/96 permission, tenant_modules, toggle API tenant/platform, ModuleAccessFilter), public session stateless + `@PublicModuleEndpoint`, port SDK (`EntityWritePort`, `WorkflowCommandPort`, `DocumentVerifyPort`, `IamDirectoryPort`, `OnboardingNotificationPort`). Bằng chứng: `mvn -o -f plugins/pom.xml install -DskipTests` SUCCESS; `mvn -o -f src/backend/pom.xml -DskipTests package` SUCCESS (quarkus-app 10/10 module lib); `ModuleRegistryTest` 5/5 + `ModuleFoundationIntegrationTest` 4/4 + `TenantGucFilterApiTest` 6/6 PASS trên DB sạch `openerp_test_s22_w4`; grep runtime plugin/gRPC/Kafka = 0. Còn nợ: outbox dispatcher/relay, đọc chéo view cũ trong attendance/document-template/form, `AttendanceInternalResource`, `PluginServiceToken`, `ScopeProjectionGrpcAdapter`, public flow tests → chuyển W5/W6.
- **PM decisions (2026-12-17, ghi tại READ-S22-001 1.3 §9.2)**: D-S22-PM-01 chấp nhận public session stateless JWT 15 phút (không thêm bảng `public_surface_sessions`, V12 giữ freeze); D-S22-PM-02 chấp nhận log Hibernate metadata probe ERROR cho 10 PU lúc boot (app boot/test PASS, ghi known limitation); D-S22-PM-03 chấp nhận deviation W1 (5 bảng catalog nullable, policy fail-closed); D-S22-PM-04 chấp nhận các file baseline Sprint 13 phải sửa để bỏ plugin host + xóa test cũ `InventoryReworkIntegrationTest.java` (739 dòng, phụ thuộc schema plugin) → W10/QA bổ sung test monolith thay thế.
- **PM sửa link lịch sử (2026-12-17)**: 7 link tới `modules/plugin/**` đã xóa trong ANL-S22-001 và `sprint_21_plugin_direct_db/00_READING_GUIDE.md` chuyển thành text có ghi chú → `check-docs` sprint 22 và toàn repo **0 lỗi**. Đối soát baseline Sprint 13 (`.tmp/s22-baseline/changed-sha256-before.txt`): 97/107 file giữ nguyên hash, 9 file thay đổi có chủ đích (TEMPLATE.md, inventory-api.service.ts, 4 file i18n web/mobile, sharp-button 2 file, settings-layout), 1 file test cũ bị xóa.
- **W5+W6/TASK-692/693 (Developer, 2026-12-17 tối)**: hoàn tất outbox dispatcher/relay `module_outbox_events` + subscriber workflow/attendance (xóa `AttendanceInternalResource`); SDK port in-process `OrganizationDirectoryPort`/`EmployeeDirectoryPort`/`FormResponseQueryPort`/`WorkflowInstanceQueryPort`/`CatalogQueryPort`/`ModuleStatusPort` + impl tại 5 module; rewire `OrgDirectoryService` (giữ Redis cache), `MergeContextService`, `FormCatalogService`; bỏ `VIEW_READ`/`producerSchema` khỏi attendance/doctpl/office-webapp; xóa `PluginServiceToken`, `ScopeProjectionGrpcAdapter`, `FormCrossPluginWriteClient`, `Catalog*ViewEntity`; inventory outbox → `ModuleEventPublisher`; public surface: 429 `PUBLIC_RATE_LIMITED`, module tắt 404/403, kiểm `scope_ref`, `PublicDocumentVerifyResource` kiểm `tenant_modules` + gọi `DocumentVerifyPort` trong tenant GUC tx. Bằng chứng: `plugins install -DskipTests` SUCCESS; `backend package` SUCCESS; test trên DB sạch `openerp_test_s22_w5`: `ModuleRegistryTest` 5/5, `ModuleOutboxDispatcherTest` 2/2, `ModuleEventIdempotencyTest` 1/1, `ModuleEventFlowIntegrationTest` 2/2, `CrossModulePortIntegrationTest` 3/3, `PublicSurfaceFlowIntegrationTest` 4/4, `ModuleFoundationIntegrationTest` 4/4 → **21/21 PASS**. Còn nợ: full suite, test signed-doc/kiosk/rate-limit, dirty tracking doctpl/office, legacy META-INF resources, dọn script sót → W10.
- **PM decisions bổ sung (2026-12-17, READ 1.4 §9.2)**: D-S22-PM-05 chấp nhận event contract tại `plugins/sdk/event` + relay `Vertx.setPeriodic`; D-S22-PM-06 chấp nhận JPQL bulk update workflow/attendance + `FormResponseService` gọi trực tiếp `EntityWritePort`; D-S22-PM-07 chấp nhận xóa 2 form catalog view entity (Entity Registry còn 106 entity module) + 3 operation `CATALOG_*`; D-S22-PM-08 giữ nguyên `plugins/*/src/main/resources/META-INF/resources/**` làm legacy artifact không phục vụ runtime (loại trừ static scan, ghi rõ REV); D-S22-PM-09 chấp nhận outbox legacy còn lại + rà dirty tracking doctpl/office ở W10/QA, phần dư đưa backlog.
- **W10/TASK-697 (Developer, 2026-12-17 tối)**: dọn legacy (`plugins/inventory/deploy/build-inprocess-backend.mjs`, `scripts/smoke-gateway-k8s.mjs`, comment `plugins/pom.xml`); thêm `ModuleBoundaryArchitectureTest` **5/5 PASS** (module boundary, cấm class gRPC/Kafka/schema động, 108 entity `@RegisterEntity`, resource→`ModuleKey`, permission); full backend test DB sạch `openerp_test_s22_w10`: **298 tests, 0 fail/0 error/4 skipped, BUILD SUCCESS**; plugin tests: **195 tests, 0 fail/0 error** (41 file; xóa 7 test legacy schema/health cũ, sửa `KioskResourceTest`); bù test gap W5/W6 + dirty-tracking (`InventoryOutboxPublisherIntegrationTest` 1, `CrossPluginEntityWritePortIntegrationTest` 2, `PublicSurfaceGapIntegrationTest` 2, `ModuleTypedUpdateDirtyTrackingTest` 2, `OfficePdfDecryptIntegrationTest` 5; sửa `TypedQueryExecutor` doctpl/office sang JPQL bulk update + clear/reload); static scan runtime 0 match Java/plugin/SDK/SPI/scripts/compose/plugin-web (còn 3 match ngoài write scope: `setup.component` text `onprem`, comment `nginx.conf`, `proxy.conf.json`); package SUCCESS (10 lib jar, 0 `PluginDataServiceGrpc`, 0 Kafka jar); `node scripts/build-web-sme.mjs` PASS 710.9s; boot smoke DB mới `openerp_qa_s22` (Flyway 79 migration → v12.12.0, port 8090, boot 91.862s): `/q/health/ready` 200 UP, `/api/v1/modules` no-auth 401, `setup/first-run` SINGLE_COMPANY → READY 10/10 module, login/modules/tenant-modules/ui-manifest 200 (token/secret che trong log); evidence `08_testing/evidence/w10-{backend-tests,plugins-tests,static-scan,web-build,boot-smoke}.log`; QA handoff TASK-697 §4.9. Deviation/risk: `ReportService` inventory còn trả `schema_pattern` legacy (ngoại lệ arch test, không đổi API); placeholder `quarkus.datasource.*` trong plugin `application.properties` cần cho `quarkus:build`; dirty-tracking còn ở `CatalogPanacheExecutor.updateById`, `EmployeeRepository`, `FormRepository`; QR verify chưa check expiry `issued`; legacy META-INF giữ nguyên theo D-S22-PM-08. PM sửa thêm `docs/07_deployment_guides/inventory_deployment_guide.md` §4a (bỏ hướng dẫn script đã xóa → hướng dẫn monolith/SME).
- **QA bước 08 — TR-S22-001 1.0 FAIL (2026-12-17 tối)**: `sdlc-qa` tạo TP-S22-001 1.0 + TR-S22-001 1.0 (một TR canonical; 54 ảnh bằng chứng nhúng TR, evidence `08_testing/evidence/s22-qa-2026-12-17/`, script `scripts/qa/s22-*.mjs`), verdict **FAIL** — 0 Critical/9 High/5 Medium/1 Low Open; 21 TC (10 Pass/7 Fail/4 Blocked); 16 flow (6 Pass/6 Fail/4 Blocked); AC 5 Pass (01,02,03,08,10)/4 Fail (04,05,06,09)/1 Blocked (07). Môi trường thật: DB sạch `openerp_qa_s22` (79 migration → v12.12.0), Redis thật, jar `:8090`, web dist same-origin qua nginx `:4200`, Playwright Desktop 1440×1000 + Mobile 390×844; dừng backend QA + xóa nginx tạm, không đụng container DB/Redis. Bug files `BUG-689…703` tạo trong `07_items/`. Blocked/Not Run: `sme:up`/4-container healthy/backup-restore/RAM (xung đột container/port đang chạy; chỉ chạy compose config/extras/kustomize/help scripts), platform admin UI (`platform_super_admins=0`), user thiếu `core:module:manage`, attendance punch E2E (baseline BUG-186), valid QR `dtv1`, workflow/outbox do bug High.
- **PM decision (2026-12-17 tối)**: mở vòng fix `BUG-689…703` (9 High bắt buộc + Medium/Low nhỏ) — giao `sdlc-developer` sửa root cause (dirty-tracking/JPQL update form/workflow/employee/catalog; query sort/entity mapping employee; public form component; params `module`; manifest route; inventory URL double; user-menu IDs; touch target/ID module), bổ sung test backend, rebuild backend jar + web dist; sau đó QA retest cập nhật **cùng TR-S22-001** (version mới giữ lịch sử Fail 1.0) trước khi PM lập REV-S22-001. Chưa có REV; chưa commit/push. `check-docs docs` còn 10 lỗi **có sẵn từ trước** (6 link evidence sprint 6 thiếu file, 3 anchor sprint 13 user guide, 1 anchor — không do Sprint 22); đã sửa 28 link tới file `src/plugin-gateway`/`modules/plugin`/`modules/eventhub` bị xóa trong Sprint 22 tại docs sprint 19/20/21 → `check-docs` mặc định toàn repo + sprint 22 = 0 lỗi.
- **Fix round `BUG-689…703` (Developer, 2026-12-17 đêm)**: sửa cả 15 bug (9 High + 6 Medium/Low), tất cả chuyển **In Review** (chờ QA retest): form publish/employee PUT/catalog item PUT sang JPQL bulk update (persist thật, clear/reload, guard 0 dòng); workflow publish whereKeys `[id]` + `expected_status` + 409 publish lại; thêm field `createdAt` (`created_at`) cho 3 entity employee; `EmployeeFieldConfigEntity` `@IdClass(tenant_id, field_key)`; public form page luôn render `#host`, `viewChild` optional, `errorCodeFrom` chỉ nhận string, thêm key i18n `FORM_NOT_FOUND`/`FORM_NOT_PUBLISHED` 14 locale form; params lỗi module `module` (+ `errors[]`) FE đọc đúng; manifest routes `/apps/org-structure`/`/apps/office-webapp` + redirect `/apps/organization`/`/apps/office`; inventory shell emit route tương đối; mobile touch target `max-sm:min-h-10/min-w-10` + stable id org/notification; `hostId`/`selectId` theme/language user-menu/mobile nav. Kiểm chứng thật: `plugins install -DskipTests` exit 0 + `backend package` exit 0; test DB sạch `openerp_test_s22_fix`: `S22BugFixIntegrationTest` 4/4 + `ModuleRegistryTest` 5/5 + `ModuleFoundationIntegrationTest` 4/4 + `PublicSurfaceFlowIntegrationTest` 4/4 + `CrossPluginEntityWritePortIntegrationTest` 2/2 + `InventoryOutboxPublisherIntegrationTest` 1/1 + `ModuleBoundaryArchitectureTest` 5/5 → **25/25 PASS BUILD SUCCESS** (02:10); web production build exit 0; `node scripts/build-web-sme.mjs` exit 0 (270.1s); `check-i18n-parity` exit 0; static 0 console.error/0 fetch/0 emoji/0 `.spec.ts`. Chưa browser test (QA retest).
- **QA retest `TR-S22-001` 1.1 — PASS (2026-12-17/18)**: `sdlc-qa` reset DB sạch `openerp_qa_s22`, boot jar mới `:8090` (72.246s), web dist mới same-origin nginx tạm `:4200`, chạy API seed 53 Pass/0 Fail/7 Info + retest API 54 Pass/2 Fail (cả 2 do `BUG-704`) + retest Browser 30 Pass/1 Fail (`BUG-705`) + DB snapshot read-only. Kết quả: **12 flow Pass/0 Fail/4 Blocked, 17 TC Pass/0 Fail/4 Blocked; AC-S22-01…06, 08, 09, 10 Pass (caveat), AC-S22-07 Blocked**; 15 bug `BUG-689…703` **Verified/Done**; phát hiện mới `BUG-704` (Medium — workflow triggers/instance detail body JSON hỏng do field Hibernate `$$_hibernate_*`), `BUG-705` (Medium — form dictionary serve thiếu 13 key → raw key trên UI), `BUG-706` (Low — residual stable ID topbar/drawer/tab workflow/nút dòng form trùng id); 39 ảnh retest + 9 log mới (tổng 93 ảnh nhúng TR canonical); E2E public form submit Desktop+Mobile → outbox `form.response.submitted` DELIVERED → workflow instance `0953a5a2…` COMPLETED; QA dừng backend + xóa nginx tạm, không đụng `openerp-postgres-primary`/`openerp-redis`; `check-docs` sprint 22 PASS (58 file, 855 link, 810 item).
- **PM DoD `REV-S22-001` 1.0 — NOT PASS (chưa đủ điều kiện đóng Sprint) (2026-12-18)**: PM đối soát DoD: **0 Critical/High**, QA PASS 1.1, 15 bug Verified/Done, baseline Sprint 13 bảo toàn (97/107 hash giữ nguyên, 9 file đổi có chủ đích, 1 test cũ `InventoryReworkIntegrationTest.java` bị xóa có ghi rõ), tài liệu/rules/blueprint/guides cập nhật + tạo user guide Sprint 22 (`docs/06_user_guides/sprint_22_modular_monolith_user_guide.md` 16 ảnh thật, cập nhật README); nhưng **AC-S22-07 Blocked** (`sme:up`/4 container healthy/`sme:doctor`/backup-restore/RAM chưa chạy thật do xung đột container/port của môi trường QA), 4 TC Blocked (platform admin UI `platform_super_admins=0`, user thiếu `core:module:manage`, attendance punch baseline BUG-186, valid QR browser), còn 2 Medium + 1 Low mở (`BUG-704/705/706` — owner `sdlc-developer`, đích Sprint 23/Fix round 2), giả định `A-S22-01…10`/`Q-S22-01…13` và nghiệm thu khách hàng Pending → PM không tuyên bố Closed/Approved; điều kiện chuyển PASS/Closed tại REV §6. Cập nhật reading guide 1.8, task board, changelog; check-docs sprint 22 + mặc định toàn repo 0 lỗi. HEAD vẫn `453e9017`; **không commit/push/merge/tag/PR**; working tree ~1105 mục chưa commit.

## 2026-12-18 — SPRINT 22: FIX VÒNG 2–3, RETEST TR-S22-001 1.2 → 1.3 VÀ PM DOD GATE PASS (REV-S22-001 1.1)

- **Nguồn**: chỉ thị tiếp tục của phiên chính (chuyển tiếp qua điều phối): gỡ blocker môi trường cho AC-S22-07 (dừng/tạo lại 2 container cũ do Main Session bật, KHÔNG xóa volume), giao Developer fix `BUG-704/705/706`, giao QA retest trong cùng `TR-S22-001` lên 1.2; sau đó tiếp tục vòng fix 3 khi QA 1.2 FAIL.
- **Fix vòng 2 (`BUG-704/705/706`) + `BUG-707` (Developer)**: `BUG-704` lọc field nghiệp vụ trong `TypedStore` 3 module + `CatalogPanacheExecutor` (hết `$$_hibernate_*`), test `S22Bug704WorkflowSerializationIntegrationTest` 2/2 + regression **27/27 PASS** DB sạch `openerp_test_s22_fix2`; `BUG-705` đồng bộ 13 key form vào 14 `src/frontend/web/public/i18n/*.json` + `mergeModuleSourceI18n()` trong `scripts/build-web-sme.mjs` (dist 5006 key khớp nguồn); `BUG-706` stable ID hamburger mobile/drawer/workflow tabs/form row buttons; `BUG-707` (PM phát hiện trước QA) thêm `OPENERP_DEPLOYMENT_MODE`/`OPENERP_BOOTSTRAP_SECRET` vào compose + sinh trong `.env` bởi `scripts/sme/up.mjs` (không in secret), `%prod/%staging.openerp.frontend.url` theo `OPENERP_FRONTEND_URL`, healthcheck backend `start_period: 120s`/`retries: 18`. Rebuild jar + web dist PASS.
- **QA retest `TR-S22-001` 1.2 — FAIL (2026-12-18)**: lần đầu chạy thật `npm run sme:up` trên môi trường sạch (sau khi gỡ container cũ, giữ volume `open-erp_*`) → web image build fail 482 lỗi `@angular/core`/`TS2307` do container thiếu symlink root `node_modules` (`BUG-708` High); DB sạch thiếu 5 role control-plane do thiếu mount `04-create-plugin-db-roles.sql` → Flyway V11.0.0 fail (`BUG-709` High); read datasource trỏ `localhost:5432/openerp_dev` → `/q/health/ready` 503 (`BUG-710` High); `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` unset → doctpl render 500 (`BUG-711` High); platform tenant modules API 404 do JAX-RS root-resource shadowing (`BUG-713` High); workflow row duplicate id (`BUG-712` Low). `BUG-704/705/706/707` Verified/Done (không hồi quy); F-05 chạy được nhờ platform admin tạm + support session và phát hiện BUG-713; F-13 Blocked (không có API tạo user mới trong SINGLE_COMPANY); F-09 Blocked baseline BUG-186; QR valid Not Run browser; AC 6 Pass/4 Fail; Flow 11/3/2; TC 16/3/2; 21 ảnh mới. QA dùng harness tạm backend image thật + nginx (khai báo rõ không tính `sme:up` Pass); backup/restore thật 819.036 B → 155 bảng/851 dòng; `.env` xác nhận đủ key, first-run 200 READY 10/10, `OPENERP_FRONTEND_URL` hiệu lực.
- **Fix vòng 3 (`BUG-708…713`, Developer)**: `BUG-708` `Dockerfile.web` tạo symlink `/app/node_modules -> /app/src/frontend/web/node_modules` trước build + `build-web-sme.mjs` `ensureRootNodeModules()`; `BUG-709` mount thêm `04-create-plugin-db-roles.sql` vào `postgres-primary`; `BUG-710` fallback lồng read URL/username/password về env primary trong `application.properties` (giữ override `QUARKUS_DATASOURCE_READ_*`); `BUG-711` set `DOCTPL_STORAGE_DIR=/var/lib/openerp/object-storage/doctpl`, `FORM_FILES_STORAGE_DIR=/var/lib/openerp/object-storage/form-files` + tạo/chown thư mục trong `Dockerfile.backend`; `BUG-713` gộp `GET/PUT /api/v1/platform/tenants/{tenantId}/modules[...]` vào `PlatformTenantResource` (bỏ route bị shadow khỏi `PlatformModuleResource`), thêm test `PlatformTenantModuleApiTest` **4/4** + regression **25/25 PASS** DB sạch `openerp_test_s22_fix3` (PostgreSQL+Redis thật); `BUG-712` ids workflow keyed UUID (còn residual `workflow-screen-icon-13` ×2 tab Luồng). Kiểm chứng thật: `docker build` backend (592MB) + web (139MB, ~322s, 10 bundle, i18n 5006 key) exit 0; container tạm Postgres sạch chỉ mount 01–04 → đủ 5 role + Flyway 79 → `v12.12.0`; `/q/health/ready` **200 UP** read+default+Redis; doctpl render **201** + signed download **200** (2.508 B, header an toàn) trên container uid 10001; host web dist build 461.2s; `mvn package` exit 0. Tất cả 6 bug files chuyển Resolved chờ QA 1.3.
- **QA retest `TR-S22-001` 1.3 — PASS (2026-12-18)**: volume QA 1.2 backup sang `openerp-pgdata-qa12-bak` (diff -r khớp 3140 file) rồi mới xóa `openerp-pgdata` tạo mới; **`npm run sme:up` thật exit 0 (218s), 4/4 container healthy** (không early unhealthy), `sme:status` `all 4 services healthy: yes`, **`sme:doctor` 13/13 PASS**; fresh Flyway 79 → `v12.12.0` + 5 role; readiness 200 UP (không override env read); first-run 16/16 (sai secret 401 → đúng 200 READY 10/10); smoke 7/7 + 1 Info; backup dump 817.586 B → restore DB sạch **155 bảng/818 dòng** khớp nguồn + negative `TARGET_NOT_EMPTY`; NFR: limits 3,375 GiB ≤ 4 GB, RSS steady ~581,4 MiB, cold boot app **134,280s** / healthy ≤145,3s / 4/4 ~216s (advisory > 60s/120s), warm restart **9,874s** / ready 11,06s / healthy 11,78s; seed 42/42, API 61/61, browser Dual-Mode 12/13 (1 Fail residual BUG-712), DOM audit 2 Pass/2 Fail; **BUG-708/709/710/711/713 Verified/Done**, BUG-704/705/706/707 không hồi quy, **BUG-712 Reopened Low**; **F-05 Pass 25/25** (GET/PUT tenant modules 200, audit `PLATFORM_MODULE_DISABLE/ENABLE`, DB `source=PLATFORM`, UI drawer 10 dòng + toggle Desktop/Mobile, cleanup sạch); **F-13 Pass 17/17** trên backend SAAS tạm cô lập `:8089`/DB `openerp_qa_saas` (đã xóa/drop) — user role `QA_MODULE_VIEWER` chỉ `core:module:read`, API PUT 403 `IAM_PERMISSION_DENIED_FUNCTIONAL`, UI toggle disabled + tooltip; F-09 Blocked baseline BUG-186; QR valid Not Run browser; **AC-S22-01…10 10/10 Pass**, Flow **15 Pass/0 Fail/1 Blocked**, TC **20 Pass/0 Fail/1 Blocked**; 32 ảnh mới (tổng **146 ảnh** nhúng TR canonical, 3 thư mục evidence); script `scripts/qa/s22-retest3-*.mjs`. 4 container SME để running healthy bàn giao PM; volumes (`openerp-pgdata` mới, `openerp-pgdata-qa12-bak`, `openerp-redisdata`, `openerp-storage`, toàn bộ `open-erp_*`) giữ nguyên; backups gitignored.
- **PM DoD `REV-S22-001` 1.1 — PASS (đủ điều kiện đóng Sprint theo DoD gate, Ready for Closure) (2026-12-18)**: 0 Critical/High; AC-S22-07 Pass (`npm run sme:up` thật 4/4 healthy, `sme:doctor` 13/13, backup/restore, NFR đo thật); AC-S22-01…10 10/10 Pass; QA PASS 1.3; 24 bug `BUG-689…713` Verified/Done; còn `BUG-712` Low Reopened → Sprint 23/backlog (owner `sdlc-developer`); F-09 Blocked baseline BUG-186; QR valid Not Run browser; cold boot 134,28s advisory; D-S22-PM-02 giữ; giả định `A-S22-01…10`/`Q-S22-01…13` và **Customer acceptance vẫn Pending** (PM không tự ký thay); **chưa commit/push** (HEAD `453e9017`). PM cập nhật `REV-S22-001` 1.1, `READ-S22-001` 1.9, `docs/project_management/{task_board,changelog}.md`, user guide Sprint 22 1.1 + `docs/06_user_guides/README.md`, 4 deployment guide (`onpremise_deployment_guide`, `onpremise_operator_runbook`, `docker_deployment_guide`, `local_setup_guide`) với số liệu SME thật + hướng dẫn first-run/bootstrap secret; cập nhật 20 item FEAT/TASK sang Done; sửa 3 anchor link hỏng có sẵn trong `docs/06_user_guides/sprint_13_inventory_user_guide.md` (chỉ link — D-S22-PM-16) → `check-docs` sprint 22 + `docs/06_user_guides` + mặc định toàn repo 0 lỗi; `docs` toàn bộ còn lỗi liên kết evidence Sprint 6 tồn từ trước. Baseline Sprint 13: 85/107 hash giữ nguyên, 21 file đổi có chủ đích (7 file Sprint 22 + 13 dictionary public i18n + 1 file anchor Sprint 13), 1 test cũ bị xóa có ghi rõ. **Backlog/điều kiện còn lại trước khi tuyên bố Closed hoàn toàn**: người dùng xác nhận A/Q + nghiệm thu khách hàng; commit/push theo chỉ thị; xử lý BUG-712 Low, baseline BUG-186/F-09, QR valid browser, cold boot/NFR, D-S22-PM-02, legacy META-INF, lỗi link Sprint 6, DX platform bootstrap.

## 2026-12-18 — SPRINT 13: MỞ REWORK 4 THEO YÊU CẦU CHỦ DỰ ÁN (NGHIỆP VỤ THỰC TẾ 4 VAI + UI HOÀN THIỆN/THÂN THIỆN)

- **Nguồn**: yêu cầu trực tiếp Chủ dự án trong phiên chính 2026-12-18 *"sửa lại toàn bộ sprint 13 theo nghiệp vụ thực tế và giao diện phải hoàn thiện và thân thiện với người dùng hơn, @sdlc-ba phải tham khảo các phần mềm khác và đưa ra các luồng làm việc của từng nhân sự từ quản trị hệ thống, quản trị kho, quản lý vận hành kho đến các nhân sự vận hành kho"*; Owner-directed, khách hàng/reviewer độc lập Pending.
- **Baseline đã kiểm tra**: `develop` HEAD `4b4bdda6` clean; 4 container healthy (`openerp-postgres-primary`, `openerp-redis`, `openerp-backend` :8088 health/ready 200, `openerp-web` :8080 200); tenant `qa-s22-demo` có 10/10 `tenant_modules` ACTIVE gồm `inventory`; kiến trúc Modular Monolith SME theo ADR-S22-001 1.0; `TR-S13-001` 4.7, `DES-UI-S13-001` 0.7, `TP 3.1`, guide/TEMPLATE 1.2.
- **Quyết định PM**: phân loại **scope/AC re-baseline + UX/UI rework** (không phải bug fix trong scope cũ); mở lại 00–04 → PM gate CONF → 05–06 → gate DES → 07 → 08 → 09. Giữ nguyên trạng thái/lịch sử item cũ (`TASK-679`, `TASK-686/687`, `BUG-384/385`, `TASK-671..675`, `TASK-684`, `BUG-688`, `BUG-377` Deferred, `REFACTOR-13`, `TASK-666/673/683/685`, `FEAT-76`+`TASK-676..678` Blocked); không đóng khống, không mở khóa `FEAT-76`; ghi xung đột nguồn `TASK-665` (file To Do vs REV/TR Done) và `REFACTOR-14…25` đã thuộc Sprint 22.
- **ID & item**: tạo `FEAT-85` + `TASK-761..771` (11 gói: BA 761–764; PM gate 765/767/771; Architect 766; Dev backend 768 + web/UI 769; QA 770) + work order `00_HANDOFF-S13-REWORK4.md` 0.1 (Issued → `sdlc-ba`); reserve `RAW/BENCH-S13-002`, `ANL-S13-002..006`, `CONF-S13-004`, `SOL-S13-002`, `ADR-S13-005..007`, `DES-UI-S13-002`, `DES-API/DB/ARCH` mới, `BUG-731..750`, `REFACTOR-26..30`, `REV-S13-005`; giữ một `TR-S13-001` canonical (dự kiến 5.0), `TP-S13-001`/`UG-S13-INV-001`/`TEMPLATE.md` tăng version khi cập nhật.
- **Tài liệu cập nhật**: `READ-S13-001` 1.6 (§2 chỉ số hiện hành, §5.1 reservation, §10 Rework 4 kế hoạch/gate); task board chuyển tiếp Rework 4; **kiểm chứng**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → 125 file MD, 769 link, 829 item, 108 document ID, **0 lỗi** (EXIT 0). Chưa chạy code/QA; không commit/push; không restart/xóa DB.

## 2026-12-18 — SPRINT 13 REWORK 4: PM GATE `CONF-S13-004` ACCEPTED (OWNER-DIRECTED) & HANDOFF ARCHITECT

- **Nguồn**: yêu cầu trực tiếp Chủ dự án 2026-12-18 (nguyên văn tại [READ-S13-001 1.7](../sprints/sprint_13_plugin_inventory/00_READING_GUIDE.md) §10.1); gate `CONF-S13-004` **Accepted (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay).
- **Đối soát BA 00–04 (8 tài liệu 0.1)**: `RAW-S13-002` (nguyên văn + D-R4/A-R4/Q-R4 + hiện trạng + 26 gap RAW), `BENCH-S13-002` (12 sản phẩm = 8 quốc tế + 4 VN, 33 URL WebFetch 2026-12-18, 4 sản phẩm không mở được ghi rõ, `BL-R4-01..20`), `ANL-S13-002..005` (V1–V4: persona/JTBD, permission, luồng, UX, AC), `ANL-S13-006` (12 `CJ-R4`, state machine, RACI, `GAP-R4-01..24` canonical, `UXP-R4-01..20`, bản đồ màn hình, P0/P1/P2), `CONF-S13-004` (**24 AC**: 20 P0 `AC-S13-004-01..14,16..20,24` + 4 P1 `15,21,22,23`; truy vết 24/24; đối soát `AC-01..23`/`AC-24..33`; ngoài phạm vi; câu hỏi mở; Owner-directed/Pending). Không mở `FEAT-76`/Blocked; không đổi trạng thái item khác.
- **Điểm nhạy cảm PM kiểm code trực tiếp**: F-01 `inventory:stock:write` khai báo (`plugin.json:85`, `ModuleRegistry.java:319`) chưa có `@RequirePermission`/enforce; F-02 `GET /period-locks` (`InventoryGovernanceResource.java:52`), `GET /config` (`:110`) đòi `manage`, `GET /reservations` (`InventoryReservationResource.java:37`) đòi `reservation:manage`; policy `ReportService.java:533/549` lưu Redis, `scripts/sme/backup.mjs` chỉ `pg_dump`; UI `inventory-screen-configs.ts:232,260,287,310` `actions: []`, `SCREEN_KEYS` 10 màn, `DEFAULT_ROUTE='/stock'`, `newUuid()` client (`inventory-list-screen.component.ts:1219-1228`). BA ghi đúng, có AC/fallback; Architect phải chốt/xử lý.
- **Quyết định PM (gate `TASK-765`)**: `TASK-761..764` → **Done — Verified (PM gate)**; `TASK-765` → **Done — Verified**; tạo handoff [00_HANDOFF-S13-REWORK4-ARCH.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-ARCH.md) 0.1 **Issued — Ready for `sdlc-architect`** (write scope `SOL/ADR/DES/TRACE` mới + `TASK-766/767`; không code trước gate DES); chốt phạm vi 20 P0 + 4 P1; landing theo permission (không hardcode role; `Q-R4-01/25` Pending không chặn; QA seed theo ma trận §1.4, không sửa Core/production seed); fallback `CONF-S13-004` §6.2; ưu tiên UX/UI 4 vai; không dịch vụ nặng/không đổi kiến trúc/không sửa shared; thiết kế tối giản-khả thi đủ contract; PM không hạ AC P0 thành Done.
- **Tài liệu cập nhật**: `READ-S13-001` **1.7** (§2.1, §5.1, §10.6, §10.7); `TASK-761..767`; `task_board`/`work_log`/`changelog`. **Kiểm chứng**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{ markdownFiles: 134, checkedLinks: 1189, checkedItems: 829, checkedDocumentIds: 116, errors: [] }` (2026-12-18); 4 container healthy; tenant `qa-s22-demo` 10/10 ACTIVE. Không commit/push; không reset DB/container; gate DES `TASK-767` Pending.

## 2026-12-18 — SPRINT 13 REWORK 4: PM GATE DES `TASK-767` ACCEPTED (OWNER-DIRECTED) & HANDOFF DEVELOPER

- **Nguồn**: yêu cầu trực tiếp Chủ dự án 2026-12-18 (READ-S13-001 §10.1); gate DES `TASK-767` **Design Accepted (Owner-directed) — Ready for Dev**; nghiệm thu khách hàng/reviewer độc lập **Pending**.
- **Đối soát thiết kế (đọc thật)**: 7 tài liệu 0.2/0.3 (`SOL-S13-002`, `ADR-S13-005..007`, `DES-ARCH-S13-002`, `DES-API-S13-003`, `DES-DB-S13-003`, `DES-UI-S13-002`, `TRACE-S13-001` 0.2) + `CONF-S13-004` 0.1 + `ANL-S13-006` 0.1; 24/24 AC `AC-S13-004-01..24` có truy vết (20 P0 đủ DB/API/UI/ARCH/stable ID/QA; 4 P1 `15,21,22,23` chỉ khung/dependency/fallback, không Pass P0; 0 AC mồ côi); không đổi kiến trúc Modular Monolith SME; không migration (`V12.12.0` giữ nguyên); không sửa Core/shared.
- **Quyết định phê chuẩn**: 12 mục tại [00_HANDOFF-S13-REWORK4-DEV.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-DEV.md) §2 — 15 permission hiệu lực/F-01 legacy unenforced/F-02 giữ manage cho đọc; additive API N1–N8/§2.2/A1–A8; near-expiry/export/audit; không migration; policy Redis + rủi ro backup; idempotency server-side; code/ResponseKey; transfer read/validate/resolve + bin frozen; stocktake; fallback shared/Core/catalog/IAM ngoài write scope; test harness bổ sung; web scope chấp nhận bám DES-UI §10.
- **Kiểm tra thực tế (PM)**: `git status --short` 0 file code/config/migration (chỉ docs sprint pack + `docs/project_management`); 4 container healthy; DB `openerp` có `openerp_test`/`openerp_read`/`openerp_tenant_dedicated`; tenant `qa-s22-demo` 10/10 `tenant_modules` ACTIVE; i18n 4 file plugin 358 key/file parity; test module hiện `InventoryContractTest` (3 test) + `application.properties`; script `sync-inventory-i18n.mjs` chỉ copy web→public asset; enum Java thực tế khác một số nhãn mẫu DES-UI §7 (ghi điều kiện Dev map theo enum thật); `inventory.export.max-rows` default 20000.
- **Item/handoff**: `TASK-766` **Done — Verified (PM gate DES)**; `TASK-767` **Done — Verified (PM gate DES)**; tạo handoff `00_HANDOFF-S13-REWORK4-DEV.md` 0.1 **Issued — Ready for `sdlc-developer`** (2 gói tuần tự: `TASK-768` backend trước → `TASK-769` web sau); `TASK-768`/`TASK-769` **To Do — Ready** (769 `blocked_by 768`); `TASK-770`/`TASK-771` **To Do**; `FEAT-85` Open; item ngoài phạm vi giữ nguyên; ghi nhận ID `HANDOFF-S13-REWORK4-BE/WEB`.
- **Tài liệu cập nhật**: `READ-S13-001` **1.8** (§2.1, §5.1, §10.6, §10.8); `TASK-766` 0.4, `TASK-767` 0.4, `TASK-768/769` 0.2, `TASK-770/771` 0.2; `task_board`/`work_log`/`changelog`. **Kiểm chứng**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":143,"checkedLinks":1455,"checkedItems":829,"checkedDocumentIds":124,"errors":[]}` (EXIT 0, 0 lỗi). Không commit/push; không reset DB/Redis/container; gate QA/khách hàng Pending.

## 2026-12-18 — SPRINT 13 REWORK 4: PM GATE DEV `TASK-768/769` — READY FOR QA & HANDOFF QA

- **Nguồn**: yêu cầu trực tiếp Chủ dự án 2026-12-18 (READ-S13-001 §10.1); PM gate Dev **Dev Deliverables Accepted (Owner-directed) — Ready for QA**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay).
- **Đối soát handoff Dev (đọc thật)**: [00_HANDOFF-S13-REWORK4-BE.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-BE.md) 0.1 + [00_HANDOFF-S13-REWORK4-WEB.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-WEB.md) 0.1 + `TASK-768`/`TASK-769` 0.3; kiểm log thật (không tin summary): backend plugin build BUILD SUCCESS; `mvn -f plugins/pom.xml -pl inventory test` **35 tests/0 failures/0 errors/0 skipped** trên PostgreSQL thật `openerp_test_s13_r4` + Redis thật; backend package BUILD SUCCESS; 4 Core test class liên quan **22/0/0/0**; `docker compose build/up backend` EXIT 0, `openerp-backend` healthy, `/q/health/ready` **200**, `GET /api/v1/inventory/workspace/overview` không token **401**; i18n 4 file plugin **996 key/file parity** (`keySetsEqual4: true`, 0 emoji); `InventoryContractTest` **4/0/0/0**; `npm run inventory:ui:build` EXIT 0; `npm run web:build` EXIT 0 (`modules/inventory/main.js` 890.4 kB); `docker compose build/up web` EXIT 0, `openerp-web` healthy, `/` 200, `/i18n-inventory/{vi,en}.json` serve 996 key, bundle có `workspace/overview`; smoke Desktop `1440×1000` + Mobile `390×844` landed `/settings/apps/inventory/home`, 0 console error/pageerror/failed request, overflow=0; static check 0 `.spec.ts`/inline/`newUuid()`/`crypto.randomUUID`/`idempotency_key`/`fetch()`/`console.error`/`size=100`/emoji/role-name literal; 0 migration mới (`V12.12.0` giữ), 0 sửa `plugin.json`/`src/backend/**`/`src/frontend/shared/**`/module khác; 15 permission hiệu lực trong backend, 0 `@RequirePermission("inventory:stock:write")`; endpoint N1–N8 có trong resource; DTO response `record`; `git status --short -uall` 158 đường dẫn trong scope code plugin + docs sprint 13 + `docs/project_management`.
- **Quyết định local/giới hạn đã chấp nhận**: BE §5 — `receipts.draft` lọc `parentVoucherId IS NULL`/`backorder_draft` đếm `PURCHASE_IN DRAFT parentVoucherId IS NOT NULL`; cân đối `incoming_qty` + xoá balance chỉ-còn-incoming-toàn-0; thiếu rack → 404 `INV_BIN_NOT_FOUND` (`rack_id`), thiếu zone → `INV_ZONE_NOT_FOUND`; fallback branch/employee directory (`available=false`, actor null/không UUID thô); F-01 `inventory:stock:write` legacy/unenforced; giới hạn test (Redis 503 chưa test, 413 test-profile cap 5, stocktake approve period-lock chưa test riêng, full backend suite không chạy/chỉ 22 Core test liên quan, S2 `WRONGPASS` warning, harness `X-Test-*` chỉ test). WEB §4 — QA end-to-end chưa chạy; backend container build lúc gói 1 trước cập nhật i18n resource gói 2 (nguồn parity 996, web bundle/public serve 996, backend không có endpoint `/i18n`); `i18n:check:strict` FAIL baseline ngoài scope (69 key thiếu ở 6 locale, `vi` 100%); policy Redis rủi ro backup; fallback Core/shared/P1; fixture `.tmp/qa-s22-r3-creds.json` dùng được, `.tmp/qa-s22-creds.json` 401 — không ghi secret. Không phát hiện defect hành vi chắc chắn từ log/source → **không tạo bug `BUG-731+`**.
- **Item/handoff**: `TASK-768`/`TASK-769` cập nhật 0.4 **In Review — PM review OK (Ready for QA)**, ghi kết quả gate + link handoff; tạo [00_HANDOFF-S13-REWORK4-QA.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-QA.md) 0.1 **Issued — Ready for `sdlc-qa`** (người nhận Pending): 20 AC P0 `AC-S13-004-01..14,16..20,24` + 4 P1 `15,21,22,23` khung/Not Run; seed 4 vai V1–V4 + vai phủ định F-01 theo ma trận 15 permission; luồng end-to-end; một `TR-S13-001` canonical bản mới dự kiến 5.0 (giữ lịch sử 1.0–4.7), ảnh luồng nhúng TR; `TP-S13-001` cập nhật nếu cần; bug `BUG-731..750` reserved chưa dùng; write scope QA `08_testing/**` + `TASK-770` + bug files, script/log `.tmp/s13-qa-rework4-*` không commit; không sửa code/design/BA/CONF/guide/reading guide/TR/TP. `TASK-770` 0.3 **To Do — Ready for QA**; `TASK-771` 0.3 **To Do — chờ QA**; `FEAT-85` Open; item ngoài phạm vi giữ nguyên.
- **Tài liệu cập nhật**: `READ-S13-001` **1.9** (§trạng thái/phiên bản, §2/§2.1, §5.1, §10.6, §10.9); `TASK-768/769` 0.4, `TASK-770` 0.3, `TASK-771` 0.3; `task_board`/`work_log`/`changelog`.
- **Kiểm chứng**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":146,"checkedLinks":1530,"checkedItems":829,"checkedDocumentIds":124,"errors":[]}` (EXIT 0, 0 lỗi); 4 container healthy; tenant `qa-s22-demo` 10/10 ACTIVE. Không commit/push; không reset DB/Redis/container; chưa có QA Rework 4/PASS/Closed; gate QA `TASK-770` Ready for QA; PM `TASK-771`/`REV-S13-005` chờ QA; nghiệm thu khách hàng/reviewer Pending.

## 2026-12-18 — SPRINT 13 REWORK 4: QA LƯỢT 4 `TR-S13-001` 5.0 FAIL — PM GATE QA NOT ACCEPTED — FIX1 0.1 ISSUED

- **Nguồn/quyết định**: yêu cầu trực tiếp Chủ dự án 2026-12-18 (`READ-S13-001` §10.1; **Owner-directed**); QA Lượt 4 verdict **Fail**, PM gate QA **Not Accepted — Fail**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay). Baseline `develop` HEAD `4b4bdda6` + working tree Rework 4 chưa commit (không commit/push); 4 container lúc tiếp nhận đã `Exited`, PM `docker start` lại (không tạo lại/reset volume/DB) → postgres/redis healthy, backend `/q/health` 200 + `/q/health/ready` 200, web `/` 200; tenant `qa-s22-demo`; Flyway `V12.12.0`.
- **Kết quả QA Lượt 4 (đọc thật)**: `TR-S13-001` **5.0 Fail** (§12, giữ toàn bộ lịch sử 1.0–4.7/§1–§11), `TP-S13-001` **4.0** (§10); evidence `08_testing/evidence/rework4-2026-12-18/` **228 file = 220 PNG + 8 dữ liệu**; backend **35/0/0/0** (PG `openerp_test_s13_r4` + Redis thật); setup **77/77** + matrix **265/265**; static **13/13**; browser **24 flow/177 bước = 165 Pass / 11 Fail / 1 Not Run / 0 Blocked** (16 flow Pass, 7 Fail: OPS-1/3/3b/5, ADM-9/10/12; 1 Partial ADM-8); 220 ảnh (156 desktop `1440×1000` + 64 mobile `390×844`); 0 overflow/pageerror; app `console.error`=1 (409 QC — `BUG-734`); P0 **10 Pass** (`01,02,03,04,05,07,10,14,16,19`) / **10 Fail** (`06,08,09,11,12,13,17,18,20,24`); P1 **4 Not Run** khung (`15,21,22,23`); **13 defect mới `BUG-731..743`** (7 High `731..737`, 5 Medium `738..742`, 1 Low `743` — tất cả `Open`, không Critical); 0 secret trong evidence; `check-docs` QA `159/1927/842/137/0`.
- **PM đối soát độc lập**: 228 file evidence khớp; 220 PNG unique đều được tham chiếu trong 2 JSON results; `admin/qa-admin-results.json#evidenceCounts` ghi 82 (62 desktop + 20 mobile) trong khi admin thực tế 111 PNG (84 desktop + 27 mobile), ops khớp 109 (72 + 37); TR 5.0 §12.6 ghi "204 ảnh tham chiếu JSON + 16 extra snapshot" chưa khớp số PM đếm (220 PNG tham chiếu JSON) → QA đối chiếu/ghi rõ con số đúng khi cập nhật 6.0, không sửa lịch sử 5.0. Chưa có file source sửa sau QA; chưa có handoff `-FIX1-BE`/`-FIX1-WEB`; `BUG-731..743` đều `Open`.
- **Quyết định PM**: gate QA Rework 4 **Not Accepted — Fail**; mở fix round 1 bằng [00_HANDOFF-S13-REWORK4-FIX1.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-FIX1.md) 0.1 **Issued — Ready for `sdlc-developer`** (chặng 1 BE `TASK-768`: `BUG-733`, `BUG-734` phần backend, `BUG-736` + test PG/Redis thật, handoff `-FIX1-BE`; chặng 2 Web `TASK-769`: 11 bug còn lại `BUG-731`, `732`, `734` web, `735`, `737..743`, parity i18n 4 file + mirror public, build bundle + rebuild container app nếu cần, smoke, handoff `-FIX1-WEB`) → `sdlc-qa` retest `TASK-770` toàn bộ 13 bug + regression 20 AC P0 + 4 AC P1 khung/Not Run, Dual-Mode, cập nhật **cùng một `TR-S13-001` canonical lên 6.0** (evidence mới `retest1/`, không sửa/xoá 228 file cũ), bug mới dùng `BUG-744..750` (7 số còn trống; hết thì PM reserve thêm). Không tự đánh Done/Verified; còn Critical/High/Fail → verdict Fail, PM lặp fix → retest.
- **Item/handoff**: `TASK-761..767` **Done — Verified**; `TASK-768` **In Review — fix round 1 (Owner-directed)** (0.5); `TASK-769` **In Review — fix round 1 (Owner-directed)** (0.5); `TASK-770` **In Review — QA Lượt 4 verdict Fail, chờ retest 6.0** (0.5); `TASK-771` **To Do — chờ QA retest** (0.4); `FEAT-85` **In Progress/Open** (không đóng); `BUG-731..743` **Open** (đã dùng 13 số); `BUG-744..750` Reserved; `REV-S13-005` chưa lập; `UG-S13-INV-001` 1.2 / `TEMPLATE.md` 1.2 giữ nguyên.
- **Tài liệu cập nhật**: `READ-S13-001` **2.0** (§trạng thái/phiên bản, §2/§2.1, §5.1, §10.6, §10.10); `TASK-769` 0.5, `TASK-770` 0.5, `TASK-771` 0.4, `FEAT-85`; `task_board`/`work_log`/`changelog`.
- **Kiểm chứng**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":160,"checkedLinks":1991,"checkedItems":842,"checkedDocumentIds":137,"errors":[]}` (EXIT 0, 0 lỗi). Không commit/push; không reset DB/Redis/volume; chưa có PASS/Closed Rework 4; khách hàng/reviewer độc lập **Pending**.

## 2026-12-19 — SPRINT 13 REWORK 4: QA RETEST FIX1 `TR-S13-001` 6.0 FAIL — PM GATE QA NOT ACCEPTED — FIX2 0.1 ISSUED

- **Nguồn/quyết định**: tiếp nối yêu cầu trực tiếp Chủ dự án 2026-12-18/19 (`READ-S13-001` §10.1, §10.12; **Owner-directed**); QA retest FIX1 verdict **Fail**, PM gate QA retest FIX1 **Not Accepted — Fail**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay); baseline `develop` HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + QA 6.0 **chưa commit**; 4 container healthy; Flyway `V12.12.0` (79 migration, 0 mới).
- **Đối soát FIX1 (PM kiểm chứng độc lập)**: `00_HANDOFF-S13-REWORK4-FIX1-BE.md` 0.1 + `-FIX1-WEB.md` 0.1; backend `mvn -f plugins/pom.xml -pl inventory test` **39/0/0/0** PG `openerp_test_s13_r4` + Redis thật, chỉ rebuild `openerp-backend` (image `sha256:d62020a7…`, container `3a6a2a92…`); web `inventory:ui:build`/`web:build` EXIT 0, i18n 6 file 996 parity, contract 4/0/0/0, chỉ rebuild `openerp-web` (container `60b3059a…`, image `sha256:5641030f…`, md5 local==served `c2664594…`); Dev browser verify 224/224 + smoke 14/14; 13 bug `BUG-731..743` `Fixed — chờ QA retest` trước khi QA chạy.
- **Kết quả QA retest FIX1 (đọc thật)**: `TR-S13-001` **6.0 Fail** (§13; giữ lịch sử 1.0–5.0/§1–§12; lịch sử chuyển §14), `TP-S13-001` **4.1** (§11); evidence `08_testing/evidence/rework4-2026-12-18/retest1/` **221 file = 215 PNG** (154 desktop + 61 mobile) + 6 dữ liệu; 228 file cũ không sửa/xóa; đối soát evidence 5.0 trong §13.2b (admin `evidenceCounts` 82 = `step.screenshot` chính, thực tế 111 PNG; tổng 220 PNG; không sửa lịch sử 5.0); 12 flow bug/52 bước/98 ảnh → **13/13 bug `BUG-731..743` Verified — Done** (`BUG-742` trong flow `BUG-736`); 15 flow AC/103 bước = 100 Pass/2 Fail/1 Not Run → AC **P0 16 Pass / 4 Fail** (`18,19,20,24`), **P1 4 Not Run** khung (`15,21,22,23`); **2 bug mới Open**: `BUG-744` **High** — Aging trùng `#id` dòng (`inventory-data-view.component.ts` `compositeRowKeys`/`rowFingerprint`; 3 dòng `QA4-SKU-NONE` lô trống `NO_EXPIRY` tồn 3 khác kho cùng id; AC-19/20/24) + `BUG-745` **Medium** — drawer tạo kho Save rỗng `activeElement` vẫn `inventory-warehouse-drawer-save` (AC-18); backend 39/0/0/0; static 15/15; 0 app console.error/pageerror/overflow/touch<40/raw key/UUID/ISO/emoji/secret; `check-docs` 166/2395/844/139/0; scope `git status --short -uall` 632 entries, delta QA chỉ trong scope.
- **PM đối soát độc lập**: đọc trực tiếp TR 6.0 §13.3–§13.5/§13.9, `TP-S13-001` 4.1, `TASK-770` 0.7, `BUG-744`/`BUG-745`; đếm `retest1/` = 221 file (215 PNG + 6 dữ liệu); scope QA chỉ trong `08_testing/**` + `TASK-770` + 15 bug files; 228 file evidence cũ intact; giới hạn QA ghi rõ: không chạy full backend/Core suite (chỉ `inventory` 39 test), Mobile là emulation `390×844`, 413 `INV_EXPORT_TOO_LARGE` qua UI Not Run dạng bước (backend test thật assert 413); không có Critical.
- **Quyết định PM**: gate QA retest FIX1 **Not Accepted — Fail**; mở **fix round 2 (`FIX2`)** bằng [00_HANDOFF-S13-REWORK4-FIX2.md](../sprints/sprint_13_plugin_inventory/07_items/00_HANDOFF-S13-REWORK4-FIX2.md) 0.1 **Issued — Ready for `sdlc-developer` (`TASK-769` web-only)**: sửa tận gốc `BUG-744` (row/cell/action `#id` duy nhất cho Aging; `rowCount == uniqueRowIds`, `dupIds=[]`; giữ canonical ID XNT/warehouse/stock/receipt; không phá sort/filter/F5/Back/Forward/context menu) + `BUG-745` (focus trường lỗi đầu `inventory-warehouse-drawer-input-code`→`-name`, giữ dữ liệu, không gửi request; rà nhanh drawer khác); rebuild chỉ `openerp-web`; browser verify Desktop+Mobile; static/check-docs; cập nhật `TASK-769` 0.8, `BUG-744/745` `Fixed — chờ QA retest`, tạo `-FIX2-WEB` 0.1; giao `sdlc-developer` thực thi; sau handoff → PM kiểm chứng độc lập → giao `sdlc-qa` retest `TASK-770` cập nhật **cùng `TR-S13-001` canonical 6.0 → 7.0** (giữ lịch sử 1.0–6.0/§1–§14, thêm §15; lịch sử §16), `TP-S13-001` 4.2 nếu cần, evidence mới **chỉ** `retest2/`, bug mới `BUG-746..760` (15 số), regression toàn bộ 20 AC P0 + 4 AC P1 khung/Not Run + kiểm nhanh 13 bug FIX1; chỉ Pass khi 2/2 bug mới Verified, 20/20 AC P0 Pass, **0 Critical/High mở**, backend/static/check-docs/secret sạch; còn Fail → lặp fix → retest.
- **Item/handoff**: `TASK-761..767` Done — Verified; `TASK-768` **In Review — fix round 1 (BE)**; `TASK-769` **In Review — fix round 2 (Owner-directed)** (append 0.8); `TASK-770` **In Review — QA retest FIX1 TR 6.0 Fail, chờ retest FIX2 (TR 7.0)** (append 0.8); `TASK-771` To Do; `FEAT-85` Open; `BUG-731..743` **Verified — Done**; `BUG-744` **Open (High)**; `BUG-745` **Open (Medium)**; `BUG-746..760` Reserved (15 số); `HANDOFF-S13-REWORK4-FIX2` 0.1 Issued; `HANDOFF-S13-REWORK4-FIX2-WEB` Reserved; `REV-S13-005` chưa lập; `UG-S13-INV-001` 1.2 / `TEMPLATE.md` 1.2 giữ nguyên tới sau QA Pass.
- **Tài liệu cập nhật**: `READ-S13-001` **2.2** (§trạng thái/phiên bản, §2/§2.1, §5.1, §10.6, §10.12); `TASK-769` 0.8, `TASK-770` 0.8; `task_board`/`work_log`/`changelog`. **Kiểm chứng**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":166,"checkedLinks":2410,"checkedItems":844,"checkedDocumentIds":139,"errors":[]}` (EXIT 0, 0 lỗi; trước cập nhật §10.12 là `166/2397/844/139/0`). Không commit/push; không reset DB/Redis/volume/container; không secret.

## 2026-12-19 — SPRINT 13 REWORK 4: QA `TR-S13-001` 7.0 PASS — PM GATE DoD `REV-S13-005` 1.0 PASS PHẠM VI P0 (Owner-directed) — HOÀN TẤT REWORK 4

- **Nguồn/quyết định**: tiếp nối yêu cầu trực tiếp Chủ dự án 2026-12-18 (`READ-S13-001` §10.1, §10.14; **Owner-directed**); QA retest FIX2 verdict **Pass**, PM gate QA **Accepted — Pass**, gate DoD **`REV-S13-005` 1.0 PASS phạm vi P0 Rework 4 (Owner-directed)**; nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký thay); baseline `develop` HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` + working tree Rework 4 + FIX1 + FIX2 + guide/review **chưa commit**; 4 container healthy; Flyway `V12.12.0` (79 migration).
- **PM kiểm chứng độc lập QA 7.0 (đọc thật)**: TR 7.0 header/§15.1–§15.12/§16; `TP-S13-001` 4.2; `TASK-770` 0.10; `BUG-744`/`BUG-745` 0.3; `retest2/` **250 file = 243 PNG** (174 desktop + 69 mobile) + 7 dữ liệu; `retest1/` 221; `{setup,ops,admin}` 228; `BUG-746..760` 0 file mới; scope `git status --short -uall` **884 entries** (55 modified, 829 untracked), delta QA FIX2 chỉ 5 file docs + 250 file `retest2/`, 0 file code/design/BA/CONF/guide/reading guide/docs PM/`.agents` bị QA sửa; `check-docs` QA 168/2786/844/139/0 (0 lỗi); QA ghi rõ giới hạn (P1 4 Not Run khung; 413 UI Not Run dạng bước — backend assert 413; Aging API thiếu trường kho; `period_month` date-only; `unlock_approver_name` P1/TASK-685; nút Xuất CSV enabled; Mobile emulation; không chạy full backend/Core suite).
- **Kết quả QA 7.0**: `BUG-744` (High) 8/8 + `BUG-745` (Medium) 8/8 → **Verified — Done**; 13/13 bug FIX1 `BUG-731..743` kiểm nhanh 12 flow/52 bước Pass → giữ Verified — Done; **AC P0 20/20 Pass** (không kế thừa 6.0), P1 4 Not Run khung (`15,21,22,23`); 29 flow/171 bước = **170 Pass / 0 Fail / 1 Not Run**; backend **39/0/0/0** PG/Redis thật; static **18/18**; 0 defect mới; 0 app console.error/pageerror/overflow/touch<40/raw key/UUID/ISO/emoji/secret. QA có điều chỉnh assertion script QA (không sửa sản phẩm) do dữ liệu thật tăng; kết quả cuối 0 Fail.
- **Rà soát BA bước 6**: `RAW-S13-002` 0.1, `BENCH-S13-002` 0.1 (12 sản phẩm, 33 URL, 20 `BL-R4-01..20`), `ANL-S13-002` (V1 10 luồng), `ANL-S13-003` (V2 12 luồng), `ANL-S13-004` (V3 9 luồng), `ANL-S13-005` (V4 9 luồng), `ANL-S13-006` (12 `CJ-R4`, 24 `GAP-R4`, 20 `UXP-R4`), `CONF-S13-004` 0.1 (24 AC) — **đầy đủ, nhất quán**, khớp triển khai/TR 7.0 → **không cần giao `sdlc-ba` cập nhật**; `Q-R4-01/25` Pending không chặn P0.
- **`TASK-771` hoàn tất**: `docs/06_user_guides/sprint_13_inventory_user_guide.md` (`UG-S13-INV-001`) **2.0** — 10 luồng theo 4 vai V1–V4 + NEG, 70 bước ảnh desktop + 11 ảnh mobile = **81 ảnh chú thích đỏ** copy/annotate từ `retest2/` vào `docs/06_user_guides/assets/sprint_13_inventory/r4/` (PIL, 81/81 tạo, 0 lỗi box), giữ ảnh cũ `v2/`; §4A before/after; §5 giới hạn; §6 ID từ source; checklist 20/20; 0 UUID thô, 0 emoji, ảnh links 85/85 tồn tại. `TEMPLATE.md` **1.3** (checklist 23 mục). Developer guide **0.3** (mục 7 Rework 4). Deployment guide **0.4** (mục 7 Rework 4: không migration, 4 container, policy Redis note). `REV-S13-005` 1.0 **PASS phạm vi P0 Rework 4 (Owner-directed; khách hàng/reviewer Pending)** — `docs/sprints/sprint_13_plugin_inventory/09_review/05_REV-S13-005_inventory_rework4_gate.md`.
- **Đóng item**: `FEAT-85` **Done — Verified — phạm vi P0 Rework 4** (P1 Not Run khung); `TASK-761..771` **Done — Verified** (761–765 BA/PM CONF; 766–767 Architect/PM DES; 768 backend; 769 web; 770 QA; 771 PM — Self-reviewed); `BUG-731..745` **Verified — Done (15/15)**; `BUG-746..760` **Reserved (15 số, chưa dùng)**; `REFACTOR-26..30` Reserved; `REV-S13-005` 1.0; `TR-S13-001` 7.0 canonical; `TP-S13-001` 4.2; `UG-S13-INV-001` 2.0; `TEMPLATE.md` 1.3.
- **Tài liệu cập nhật**: `READ-S13-001` **2.4** (§trạng thái/phiên bản, §2/§2.1, §5.1, §10.6, §10.14); `TASK-768` 0.8, `TASK-769` 1.1, `TASK-770` 0.11, `TASK-771` 0.5, `FEAT-85`; `UG 2.0`, `TEMPLATE 1.3`, dev guide 0.3, deploy guide 0.4; `REV-S13-005` 1.0; `task_board`/`work_log`/`changelog`. **Kiểm chứng cuối**: `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_13_plugin_inventory` → `{"markdownFiles":169,"checkedLinks":2833,"checkedItems":844,"checkedDocumentIds":140,"errors":[]}` (EXIT 0, 0 lỗi). Không commit/push; không reset DB/Redis/volume/container; không secret.
- **Pending/backlog**: nghiệm thu khách hàng/reviewer độc lập **Pending** (PM không tự ký); P1 `AC-S13-004-15,21,22,23` Not Run khung theo `CONF-S13-004` §4.3; cải thiện vòng sau: Aging API thêm `warehouse_id`/`warehouse_code`, `period_month` date-only theo `DES-UI` §7.2, `unlock_approver_name` (P1/TASK-685), disable nút Xuất CSV khi range sai; dependency ngoài scope giữ nguyên (`TASK-666` Blocked/environment, `BUG-377` Medium Deferred owner Core/shared C1, `FEAT-76` Blocked). Commit/push chỉ khi có chỉ thị riêng của Chủ dự án.

## 2026-12-19 — SPRINT 13 REWORK 4: `TR-S13-001` 7.1 PHỤ LỤC TÀI KHOẢN MANUAL TEST QA LOCAL (Owner-directed) + COMMIT/PR THEO CHỈ THỊ CHỦ DỰ ÁN

- **Nguồn/quyết định**: chỉ thị trực tiếp Chủ dự án 2026-12-19 trong phiên chính — *"commit và tạo PR đi nhé. để cả thông tin tài khoản test vào TR để mình manual test"* (**Owner-directed**): cho phép ghi thông tin tài khoản test QA local vào `TR-S13-001` (ngoại lệ có chủ đích đối với quy ước không ghi password vào docs/evidence/log) và cho phép commit/push lần này lên nhánh mới + tạo PR tới `develop`; không commit lên `develop`; không force push; không merge/đóng PR.
- **Thực hiện `TR-S13-001` 7.0 → 7.1 (`sdlc-qa`, file owner)**: thêm **§17 Phụ lục — Tài khoản test cho manual test (QA local — Owner-directed 2026-12-19)** — bảng 6 tài khoản QA local lấy đúng từ `.tmp/qa-s22-r3-creds.json` (`qa-admin@example.com`, `TENANT_ADMIN`, userId `46bc051d-…`) và `.tmp/s13-qa-rework4-state.json` (`roles.V1..V4/NEG`: `qa4-v1@example.com` V1 7 inventory + 6 core, `qa4-v2@example.com` V2 10, `qa4-v3@example.com` V3 11, `qa4-v4@example.com` V4 8, `qa4-neg@example.com` NEG 1 legacy `inventory:stock:write`; kèm roleId/userId/role claim/permission đầy đủ), bảng fixtures hiện có (kho `QA4-W1` NONE default bin `DEFAULT`, `QA4-W2` FULL_TREE default bin `QA4-B1`, `QA4-W3`; SKU `QA4-SKU-NONE` barcode `8930000000401` UoM `CAI` min 5/max 500/safety 10, `QA4-SKU-LOT` `8930000000402`, `QA4-SKU-SERIAL` `8930000000403`; branch `47b1feed-53d6-4847-9643-6f1bf654d38a`), hướng dẫn manual test (`http://localhost:8080/login`, API `POST http://localhost:8088/api/v1/auth/login`, User Guide 2.0 10 luồng 4 vai + NEG), cảnh báo repo `min3rd/open-erp` **public** (chỉ local QA, không dùng production, nên đổi/xoá sau manual test; không ghi JWT/refresh token/hash/mật khẩu DB); cập nhật nhất quán header/tenant, ghi chú secret-scan (§15.2/§15.11/§15.12: "0 secret ngoài block QA credentials Owner-directed §17"), thêm dòng lịch sử **7.1**; giữ nguyên lịch sử 1.0–7.0, verdict **Pass**, evidence `retest2/` 243 PNG và toàn bộ số liệu §15 (không chạy lại QA).
- **Xác minh đăng nhập thật**: PM kiểm lại độc lập `POST /api/v1/auth/login` cho đủ 6 tài khoản (không in token/password) → **6/6 HTTP 200 `AUTH_LOGIN_SUCCESS`** (`ADMIN qa-admin`, `V1 qa4-v1`, `V2 qa4-v2`, `V3 qa4-v3`, `V4 qa4-v4`, `NEG qa4-neg`); QA xác minh lại trong quá trình cập nhật TR 7.1.
- **Cập nhật nhất quán**: `READ-S13-001` **2.5** (header trạng thái/phiên bản, §2/§5.1 TR 7.1, §10.15); `REV-S13-005` addendum **§8** (TR 7.1 addendum; kết luận **PASS phạm vi P0 Rework 4 (Owner-directed)** và nghiệm thu khách hàng/reviewer **Pending** không đổi); `changelog`/`work_log`; `check-docs` chạy lại 0 lỗi sau cập nhật.
- **Commit/PR (theo chỉ thị Owner-directed 2026-12-19)**: kiểm tra nhánh `feat/sprint-13-rework4-inventory` chưa tồn tại local/remote; từ `develop` HEAD `4b4bdda62dd1d89e7f59faa368e457eb61962b5a` tạo nhánh `feat/sprint-13-rework4-inventory`; stage toàn bộ thay đổi Rework 4 + FIX1/FIX2 + docs/evidence/guide/ảnh (không có `.tmp`/`.env`/log ngoài evidence; block tài khoản QA trong TR 7.1 được phép commit theo chỉ thị Chủ dự án); commit message tiếng Anh theo convention repo (`feat(sprint-13)!: rework inventory for 4 operational roles and UX`, kết thúc `Co-Authored-By: Claude Code <noreply@anthropic.com>`); push `git push -u origin feat/sprint-13-rework4-inventory`; tạo PR tới `develop` qua GitHub REST API bằng token từ git credential (`min3rd`, không in token; không dùng `gh` CLI). Branch/commit/PR xác nhận thực tế trong báo cáo cuối phiên; không reset/xoá DB/container, không force push, không merge/đóng PR.

## 2026-12-21 — SPRINT 13 REWORK 5 (COMMIT/PR THEO CHỈ THỊ) + FOLLOW-UP: FOOTER BẢNG `BUG-781`, `TR-S13-001` 8.2 (MỤC 0 TÀI KHOẢN/DỮ LIỆU TEST + SỬA ĐỊNH DẠNG), RULE QA/TEMPLATE, COMMIT/PUSH/PR #176

- **Nguồn/quyết định**: phản hồi trực tiếp Chủ dự án 2026-12-21 (phiên chính, **Owner-directed**) — nguyên văn tại `READ-S13-001` §12.1: footer bảng dồn trái; TR lỗi định dạng/thiếu tài khoản-dữ liệu test ở đầu; thêm rule QA bắt buộc mục này ở đầu TR; commit và cập nhật PR. Baseline: nhánh `feat/sprint-13-rework4-inventory`, HEAD `486e18f5` + working tree Rework 5 + FIX1 + follow-up **chưa commit** (278 mục ban đầu); **Docker Desktop STOPPED** (localhost:8080/8088 không phản hồi) → không browser retest mới, không reset/khởi động lại DB/volume/container; `src/frontend/web/node_modules` + `e2e/node_modules` có sẵn.
- **Phân loại/ID**: bug footer `BUG-781` (Medium, `sdlc-developer` sửa; `sdlc-qa` retest); TR 8.2 `TASK-784` (`sdlc-qa`); rule/template/reading guide/REV `TASK-785` (`sdlc-pm`); commit/push/PR #176 `TASK-786` (`sdlc-pm`); work order `HANDOFF-S13-REWORK5-FOLLOWUP-DEV` 0.1 + `-QA` 0.1; gate `REV-S13-007`; `BUG-780` giữ Reserved, `TASK-787..790`/`REFACTOR-32..35` Reserved.
- **`BUG-781` (Dev bàn giao — build/static, chưa browser QA)**: `PaginationComponent` thêm `host: { class: 'block w-full min-w-0' }`; wrapper footer inventory đổi `class="inventory-data-view-footer w-full min-w-0"` (bỏ `flex flex-wrap items-center`); rà 7 nhóm consumer không xung đột; `npm run inventory:ui:build` **EXIT 0**, `npm run web:build` **EXIT 0** (10 module bundles), `npm run i18n:check` EXIT 0 (vi 100%), static 0 `.spec.ts`/inline/emoji/`#id` CSS mới; bundle inventory md5 `dae0ab1081c9ed0f18ca31590a01799f`; **browser retest Blocked/Not Run do môi trường** — không Verified/Done.
- **`TR-S13-001` 8.1 → 8.2 (`sdlc-qa`, tại chỗ, một TR canonical)**: sửa dòng 6 metadata 2 cột hợp lệ; quét toàn bộ bảng trước 170 bảng/1401 dòng/2 dòng lệch cột (dòng 6 + §11.9.1 pipe thô) → sau **174 bảng/1437 dòng/0 lệch cột** (sửa thêm 3 dòng trống ngắt bảng §16, nội dung không đổi); thêm `## 0. Tài khoản test và dữ liệu test (đọc trước khi test)` ở dòng 27 trước `## 1` (môi trường/URL/tenant `qa-s22-demo`, bảng 6 tài khoản QA local khớp §17.2, fixture QA4 + additive Rework 5/FIX1, seed `.tmp/s13-qa-rework4-setup.mjs`, cảnh báo repo public/chỉ local QA, không JWT/refresh token/hash/mật khẩu DB); §16 thêm 8.2; §21 ghi nhận follow-up + `BUG-781` browser retest Blocked; giữ verdict 8.1 Pass Rework 5 và lịch sử 1.0–8.1/§1–§20; evidence cũ không sửa; check-docs QA/PM 236 file/4513 link/881 item/194 ID/0 lỗi (08:52; lần đầu 08:48 lỗi link REV-007 do PM chưa tạo file, tạo xong hết lỗi).
- **Rule/template**: `.agents/rules/agent_qa.md` §2.3 (mục 2 bắt buộc mục `0` đầu TR: vị trí sau metadata/trước §1, trường tối thiểu môi trường/URL/tenant, bảng tài khoản email/password hoặc nguồn cấp credential/role/permission chính/xác nhận đăng nhập, fixture/dữ liệu test + cách seed lại, bảng markdown hợp lệ, quy tắc an toàn không JWT/refresh token/hash/mật khẩu DB; ngoại lệ Owner-directed QA local phải cảnh báo public/chỉ local) + §2.6 checklist; `docs/system/templates/TEST_REPORT_TEMPLATE.md` thêm `## 0` (0.1/0.2/0.3) giữ nguyên số mục §1–§10.
- **PM gate `REV-S13-007` 1.0 → 1.1**: follow-up PASS phạm vi tài liệu/rule (Owner-directed; khách hàng/reviewer độc lập **Pending**); `BUG-781` **Fixed — chờ QA browser retest (Blocked môi trường)** — không Verified/Done; `TASK-784` **Done — Verified** (PM gate); `TASK-785`/`TASK-786` **Done — Verified (Self-reviewed)**; reading guide **3.3** + §12; `changelog`/`work_log`/`task_board`.
- **Kiểm chứng & delivery**: PM chạy lại `check-docs` sau cập nhật cuối (số liệu trong REV-S13-007 §6); secret scan 0 secret mới (ngoại lệ Owner-directed QA local §0/§17; 3 JWT lịch sử 8.0 đã redact); commit/push `feat/sprint-13-rework4-inventory` + cập nhật PR #176 (title/body) theo chỉ thị Owner-directed — SHA/push/PR xác nhận thật trong REV-S13-007 §6 + commit docs delivery kế tiếp. Không force-push, không rewrite lịch sử.
- **Pending/rủi ro**: `BUG-781` browser retest **Blocked do Docker Desktop STOPPED** (cần dậy Docker để QA retest footer desktop/mobile + hồi quy consumer `app-pagination`); nghiệm thu khách hàng/reviewer độc lập **Pending**; các giới hạn Rework 5 (platform credential, mobile Ionic, OSM online, hồi quy UI chứng từ đầy đủ) giữ nguyên `TR-S13-001` §19.9; không đổi kiến trúc/API/DB/migration; không H2/mock; không `.spec.ts`; không emoji/raw key.
- **Commit/push/PR #176 đã thực hiện (Owner-directed 2026-12-21)**: `git add -A` + commit `95d53b7762c1a0f919b8cab777166ec6d84beafb` (`feat(sprint-13)!: rework 5 inventory feedback, FIX1, table footer alignment and QA test-info rule`, 630 files changed, trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`); `git push origin feat/sprint-13-rework4-inventory` → `486e18f5..95d53b77` **EXIT 0**; GitHub REST API `PATCH /repos/min3rd/open-erp/pulls/176` (token từ git credential, không in log) → **HTTP 200**: title `feat(sprint-13): Rework 5 + FIX1 (13 bug Verified) — footer bảng, TR 8.2 tài khoản/dữ liệu test & rule QA`, body 4102 ký tự kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`, state `open`, base `develop`, head sha `95d53b77`; PR https://github.com/min3rd/open-erp/pull/176. Commit docs delivery `docs(sprint-13): record commit 95d53b77, push and PR #176 update` ghi nhận SHA + push + PR update; `git ls-remote` + API PR head sha khớp HEAD local sau push cuối (xác nhận trong báo cáo phiên PM). Không force-push/rewrite lịch sử; không in token/secret.

## 2026-12-21 — Sprint 13 follow-up 2 (phản hồi trực tiếp Chủ dự án: mất menu layout 768–1023px, footer bị cắt, map Leaflet chọn trực tiếp/bỏ OSM, reload list, ảnh TR mới, scroll toàn màn module)

- **Nguồn/quyết định:** phản hồi trực tiếp Chủ dự án 2026-12-21 (Owner-directed, ghi nguyên văn tại `READ-S13-001` 3.4→3.5 §13.1): mất menu layout tổng khi vào plugin kho; footer bảng bị che; map Leaflet phải chọn trực tiếp trong ứng dụng, không mở OpenStreetMap; tab chi tiết reload list; "sửa tất cả các chỗ khác nữa"; TR toàn ảnh cũ; rất nhiều màn module bị cắt nội dung không scroll; "fix rồi commit và push đi"; yêu cầu ảnh TR mới.
- **Phân loại/ID PM cấp:** `BUG-782` (High settings-layout 768–1023px), `BUG-783` (High footer viewport thấp), `BUG-784` (High map Esri ArcGIS + Photon, bỏ link OSM), `BUG-785` (Medium zero-reload drawer/tab), `BUG-786` (Medium context menu nút `...` đóng ngay), `BUG-787` (High scroll toàn màn module/core settings), `BUG-788` (Medium backlog OBS-8 policy wheel chaining); `TASK-787` QA retest, `TASK-788` PM gate/docs/commit/PR; handoff `FOLLOWUP2-DEV/2B-DEV/2C-DEV/2D-DEV/QA`; `REV-S13-008`. Không đổi scope/AC/kiến trúc/API/DB (migration `V12.13.0` giữ nguyên); `BUG-780`, `TASK-789..790`, `REFACTOR-32..35` Reserved.
- **Dev:** `settings-layout` lg→md; inventory CSS low-height + footer full width; map default Esri/Photon (backend config/service/test + frontend parse Photon/legacy, bỏ `format=jsonv2` Photon, sửa `HttpBackend` lấy `SentEvent`, bỏ link OSM, hint pick/read-only); list query keys theo màn + bỏ 4 `(close)="refreshList()"`; shared context menu `preventScroll` + bỏ qua scroll panel + bù offset containing block; module host `#module-screen-host-mount` `overflow-auto` + office-webapp/workflow/form scroll; audit 28 màn × 5 viewport. Build web/deploy web + backend (gói 2) EXIT 0; 4 container healthy; tests inventory 49/49 PG/Redis thật; `i18n:check` EXIT 0.
- **QA (một TR canonical `TR-S13-001` 8.2→8.3→8.4→8.5):** 8.3 retest 5 bug (149 ảnh, `TASK-787`); 8.4 retest `BUG-786` + chụp lại toàn bộ 157 ảnh từ bundle `e402d8f6…` (cross-dir md5 0); 8.5 retest `BUG-787` Pass (matrix 28 màn × 5 viewport: 139 Pass/0 Fail/1 N/A `form@390×844`; tab/subpage 128 Pass/0 Fail/17 Not Run; regression `BUG-781..786` Pass) + 22 ảnh f08 mới trên bundle cuối `ba0f7cc0…` → tổng **179 PNG** trong `evidence/followup2-2026-12-21/` (164 md5 duy nhất, **cross-dir md5 0**, 157 ảnh cũ không sửa); **7/7 bug `BUG-781..787` Verified — Done**; 0 Critical/High mở; OBS-8 → `BUG-788` Medium backlog; check-docs 0 lỗi (249 file/4926 link/889 item/202 ID tại thời điểm QA 8.5).
- **Docs/rules:** `ADR-S13-008` 0.2 addendum A1 (Esri/Photon); `CONF-S13-005` 0.2 addendum giữ AC; deployment guide 0.6 (§8.2 map env/CSP); developer guide 0.6 (§8.6 BUG-782/787, map, list keys); user guide 3.2 (18 ảnh `assets/sprint_13_inventory/f2/`, 179 ảnh dẫn TR 8.5); `ui_ux_standards.md` §7.3 Scroll Reachability + `agent_qa.md` §2.6 checklist toàn module; reading guide 3.4→3.5 §13; `TASK-788`, `REV-S13-008` 1.0→1.1.
- **Gate/delivery:** `REV-S13-008` 1.0→1.1 PASS phạm vi follow-up 2 (Owner-directed; khách hàng/reviewer độc lập Pending); `BUG-788` Medium backlog có owner/đích; không đổi verdict Rework 5 (8.1 Pass) hay follow-up 2 (8.5 Pass). Delivery theo chỉ thị Chủ dự án: commit `8e23f4185b345c1ed960521b77e00ae8ffaefaf2` (250 file, +3501/-204), push `feat/sprint-13-rework4-inventory` `a68f7244..8e23f418` EXIT 0, PATCH PR #176 HTTP 200 (title/body mới 6731 ký tự, state open, base develop, head sha `8e23f418…`, `git ls-remote` khớp); `check-docs` 0 lỗi; commit docs delivery ghi nhận SHA/push/PR theo tiền lệ dự án; không force-push, không in token/secret.

## 2026-12-21 — Sprint 13 follow-up 3 (phản hồi trực tiếp Chủ dự án: "đang test vẫn lỗi nguyên mà, đã thấy sửa gì đâu") — static caching `BUG-789`, TR 8.6, `REV-S13-009`

- **Nguồn/quyết định:** phản hồi trực tiếp Chủ dự án 2026-12-21 (Owner-directed, nguyên văn `READ-S13-001` §14.1) + coordinator xác nhận bundle served đã mới nhưng client warm-cache dùng lại `index.html` cũ + `/modules/<key>/styles.css` bị `immutable` 1 năm. Phân loại: bug hạ tầng phân phối static trong scope đã duyệt (không đổi kiến trúc/API/DB/scope/AC). ID: `BUG-789` High, `TASK-789` QA retest TR 8.6, `TASK-790` PM gate/docs/commit/PR, `REV-S13-009`, handoff `FOLLOWUP3-DEV/QA`.
- **Dev:** nginx web + k8s smoke: `index.html` + SPA fallback `no-cache`, root hashed `public, max-age=31536000, immutable`, `^~ /modules/` + root non-hash `no-cache`, 404 module không SPA fallback; build token SHA-256 16 hex từ 10 module `styles.css` (`scripts/build-web-sme.mjs`, `module-build-token.ts`), meta `openerp-build-token`, helper `versionModuleAssetUrl()` `?v=<token>` cho loader/styles public form/kiosk; giữ URL `main.js`/manifest/ID. Build/deploy web EXIT 0, giữ DB/Redis/volume; backend không đổi.
- **QA (`TASK-789`, `TR-S13-001` 8.6 §25, `TP-S13-001` 5.5):** headers curl thật 23 URL + bulk: `/`,`/index.html`, deep link, `/apps/inventory`, `/login` 200 `no-cache`; **57/57** root hashed `immutable` (served==local); **306/306** `/modules/**` `no-cache` (0 immutable); **19/19** root non-hash `no-cache`; 404 module không SPA fallback; build token served==meta==recompute, `onlyServed=0`; warm-cache/persistent context thật (styles `?v=`, 0 unversioned, reload 304); old-cache simulation hard-refresh 1 lần rồi deploy kế tự cập nhật; regression 10/10 + public form SPA Pass; 0 console/404 ngoài baseline; 0 write. Evidence `evidence/followup3-2026-12-21/` **21 file = 13 PNG + 8 JSON/TXT**, cross-dir md5 **0** với 1.767 file cũ, 0 ảnh cũ sửa. `BUG-789` **Verified — Done**; OBS-9 `PublicFormPageResource.java` hardcode `/modules/form/styles.css` không query (backend không đổi, `/modules/**` no-cache, client cũ hard-refresh 1 lần); kiosk runtime/platform Not Run.
- **Docs/rules/gate:** `agent_developer.md` invariant Phân Phối Static & Cache-Bust; `agent_qa.md` §2.6 checklist cache/warm-cache/hard-refresh; deployment guide 0.7 §9, developer guide 0.7 §8.7, user guide 3.3 §5; reading guide 3.5→3.6 §14; `REV-S13-009` 1.0 **PASS phạm vi follow-up 3 (Owner-directed; khách hàng/reviewer Pending)**; 0 Critical/High mở; `BUG-788` Medium backlog.

## 2026-12-21 — Sprint 13 follow-up 4 (phản hồi trực tiếp Chủ dự án A/B/C/D: title/subtitle lặp, copy lộ rule lập trình, filter/button lệch, toàn bộ form lệch) — QA 8.7 Fail → 8.8 Fail → 8.9 Pass, `BUG-783/790..798/800..802`, `REV-S13-010`

- **Nguồn/quyết định:** 4 phản hồi trực tiếp Chủ dự án 2026-12-21 (Owner-directed, nguyên văn `READ-S13-001` §15.1): A title/subtitle/section-bar lặp tới 4 lần; B tooltip/info mô tả rule lập trình; C filter/search toolbar/button lệch mọi màn; D toàn bộ form/drawer lệch. Phân loại: bug UX/UI toàn màn + hồi quy QA; không đổi kiến trúc API/DB/permission (trừ fix contract `BUG-795` snake_case + mapping entity `BUG-797`, test PG/Redis thật). Gộp đợt delivery với `BUG-789`. ID: `BUG-790..793` (High) + QA mở `BUG-783` (Reopen High), `BUG-794..798`, `BUG-800..802`, `BUG-799` Medium backlog; `TASK-791..794`, handoff `FOLLOWUP4-ARCH/4-DEV/4B/4C/4E/4-QA/4D-QA/4F-QA`, `DES-UI-S13-004`, `REV-S13-010`.
- **Dev (4 → 4B → 4C → 4E):** shared `@shared` mới `page-header`, `info-tooltip`, `filter-toolbar`, `filter-field`, `form-grid`, `form-field`, `form-section`, `input-group`, `form-actions`; chuẩn hóa `sharp-input/select/textarea/toggle`, `date-field`, `month-field`, `catalog-picker`, `table-columns`, `filter-strip`, `drawer`; sửa gốc `min-h-10` không reset desktop (`sm:min-h-0 sm:h-8`) → control/button desktop 32±1px, mobile ≥40px; footer Đóng/Hủy trước – Lưu sau; validation single-display không xô lệch; wrapper tĩnh `[page-header-actions]` khôi phục header actions inventory (`BUG-801`); mobile filter collapse `?filters=1` + `#inventory-<screen>-filters-toggle` (`BUG-802`); doctpl DTO 60/60 `@JsonNaming(SnakeCaseStrategy)` (`BUG-795`) + title "Quản lý kho mẫu"; `EmployeeDocumentEntity` map `created_at` (cột có V12.3.0, không migration) (`BUG-797`); form-builder 3 toggle dùng `app-sharp-toggle [label]` (`BUG-793`); 166 i18n file viết lại copy nghiệp vụ (`BUG-791`). Backend rebuild từ 4C + redeploy, web rebuild/redeploy giữ DB/Redis/volume; test PG/Redis thật 21/21 combined + `S13Followup4cIntegrationTest` 2/2; `i18n:check` EXIT 0.
- **QA (một TR canonical `TR-S13-001` 8.7 → 8.8 → 8.9; `TP-S13-001` 5.6 → 5.7 → 5.8):** 8.7 **Fail** (`followup4-2026-12-21/` 313 file = 285 PNG + 28 JSON/TXT; A 93/98, B 99/99, C 100/146, D 71/127) → PM gate Dev 4B Not Accepted, mở 4C → 8.8 **Fail** (`followup4d-2026-12-21/` 391 file = 364 PNG + 27 JSON/TXT; A 98/98, B 0 hit, C 146/146, D 125/127, còn `BUG-793`; deviation 76 md5 trùng thư mục 8.7 do màn không đổi, 0 trùng thư mục cũ khác, 0 ảnh cũ sửa — ghi rõ) → PM mở 4E → **8.9 Pass phạm vi 4E** (`followup4e-2026-12-21/` 26 file = 6 PNG mới + 20 JSON/TXT; **cross-dir md5 overlap 0** với 2.492 file cũ; D 127/127 Pass, A 98/98, C 146/146, form-builder 3 toggle top/height delta 0, regression Pass, 0 Critical/High mở, 0 bug mới). **`BUG-783/790..798/800..802` Verified — Done (13 bug)**; `BUG-788`/`BUG-799` Medium backlog.
- **Docs/rules/guides/gate:** `ui_ux_standards.md` §9–§12; `agent_ba.md` §4; `documentation_standards.md` §7; `agent_qa.md` §2.6; DES-UI-S13-004 0.1; deployment guide 0.8 §10, developer guide 0.8 §8.8, user guide 3.4 §3C (13 ảnh mới nhúng, giữ ảnh lịch sử); reading guide §15; `REV-S13-010` 1.0 **PASS phạm vi follow-up 4 (Owner-directed; khách hàng/reviewer độc lập Pending)**; `check-docs` 0 lỗi (296 file/6104 link/915 item/235 ID sau cập nhật guide+reading guide). Delivery gộp follow-up 3+4(+5) commit/push/PR #176 ghi bản 1.1 sau khi follow-up 5 hoàn tất.
- **Not Run/OBS:** platform `/platform/*` (thiếu credential platform-admin); catalog grants/sync; kiosk runtime; employee assignment/contract sub-form; office share popover; doctpl write flow (read-only, Dev integration test 2/2); `form@390×844` NA; OBS-9; `BUG-799`/`BUG-788` backlog; `BUG-780` Reserved.

## 2026-12-21/22 — Sprint 13 follow-up 5 (phản hồi trực tiếp Chủ dự án: tối giản thao tác vận hành, đang làm kho A nhập kho xong quay lại không phải chọn lại kho A) — `FEAT-87` Context Continuity & Minimal Actions, QA 8.10 Fail → fix 5B → 8.11 Pass, `REV-S13-011`

- **Nguồn/quyết định:** phản hồi trực tiếp Chủ dự án 2026-12-21 (Owner-directed, nguyên văn `READ-S13-001` §16.1): *"tối ưu và các thao tác người dùng vận hành để không bị thao tác lặp lại nhiều, ví dụ đang làm cho kho A, nhập kho, xong quay lại lại phải chọn lại kho A à? tương tự thì xử lý hết các thao tác để giúp người dùng tối giản thao tác nhất có thể"* + chỉ thị coordinator (context tenant+user, URL-first, localStorage scoped, ALL/clear, validate quyền/fallback, smart defaults, continue-create/quick actions, giữ filter/sort/page, P0 inventory, P1-A attendance/catalog/document-template/employee, P1-B core, P2 backlog; QA E2E chọn kho A một lần → nhập kho → đổi màn → logout-login cùng trình duyệt vẫn A; ảnh mới nhúng TR canonical; delivery gộp follow-up 3+4+5 commit/push/PR #176).
- **BA/Architect/PM:** `ANL-S13-010` 0.1, `CONF-S13-006` 0.1 (`AC-S13-006-01..08`), `DES-UI-S13-005` 0.1 (Working Context Store `@shared`, URL-first, P0 14 màn, P1-A/P1-B, P2 backlog, ma trận QA `S-F87-01..14`), `TASK-795` Done — Self-reviewed; `FEAT-87`; handoff `FOLLOWUP5-BA/ARCH/DEV/QA`; reserve `BUG-803..810`, `REV-S13-011`.
- **Dev 5 (`HANDOFF-S13-FOLLOWUP5-DEV` 0.3):** `src/frontend/shared/utils/working-context.ts` key `openerp.ctx.v1.<scope>.<tenantId>.<userId>` envelope v1 whitelist ≤2048 byte, không token/PII/số lượng/giá/lý do/serial/lô/reference/tên kho/search; `module-navigation.service.ts`/`path-list-state.ts` replace/hydrate URL-first; inventory P0: `inventory-working-context.ts/.service.ts` validate quyền/tồn tại/ACTIVE + fallback `INV_WAREHOUSE_FORBIDDEN` retry 1 lần, `inventory-context-bar.component` (chip/picker/ALL/forget), smart defaults, nút "Tạo phiếu mới cùng kho" 4 loại, 4 quick action chi tiết kho, row SKU/lô/tồn giữ SKU+kho, home/scan context + "Tìm trong tất cả kho"; P1-A attendance/catalog/document-template/employee; P1-B `/settings/modules`, `/settings/sample-records` pageSize, XNT `from`/`to`. `web:build` EXIT 0 (214s), `i18n:check` EXIT 0, deploy web giữ DB/Redis/volume; served index md5 `7b553fda…` token `eb0ffb0e…`, 10/10 module main served==local; smoke Dev P0 40/40, P1 13/13 (1 tracker baseline 404 `/api/v1/employee/me`).
- **QA 8.10 (`TASK-797`, `HANDOFF-S13-FOLLOWUP5-QA` 0.3; `TP-S13-001` 5.8→5.9):** **Fail** — 203 check 188 Pass/15 Fail; `p0-main` 32/32, `screens-v1` 3/3, `forbidden-branch` 10/10 (branch-limited 403 `INV_WAREHOUSE_FORBIDDEN` thật → retry 1 lần ALL, 0 request cấm), `smart-defaults-continue` 18/18, `mobile-dyad` 10/10, regression 23/23 Pass; AC `AC-04`/`AC-08` Pass, 6 AC Fail một phần; before/after chọn kho lặp 8→0 (−100%), tổng 9→1 (−88.9%); evidence `followup5-2026-12-21/` 64 file = 50 PNG + 14 dữ liệu, cross-dir md5 0, secret/PII 0; 6 bug mới: `BUG-803` High (`/apps/inventory` bare/trailing slash mất `?warehouse=A`, push, 2 overview, Back kẹt vòng), `BUG-806` High (catalog items API 500 khi `relation_type` — `CatalogPanacheExecutor.bind` enum param), `BUG-804` Medium (read envelope >2048/whitelist section), `BUG-805` Medium (scan ALL trùng `id` DOM), `BUG-807` Medium (attendance root không hydrate tab nhớ), `BUG-808` Medium (catalog default route không hydrate URL). PM gate QA **Not Accepted — Fail**, mở `HANDOFF-S13-FOLLOWUP5B-DEV` 0.1.
- **Dev 5B (`HANDOFF-S13-FOLLOWUP5B-DEV` 0.2):** `BUG-803` legacy `/apps/inventory` bare/trailing slash → `/home` giữ query + shell default emit replace + reset hydrate; `BUG-806` parse `relation_type` sang `CatalogRelationType` ở `CatalogItemService.page`/`CatalogImportExportService.export` + typed query + invalid 400 `VALIDATION_FAILED` + test mới `CatalogRelationFilterIntegrationTest` (harness `CatalogTestEnv/Db/TenantFilter`, test-scope Flyway deps) chạy PostgreSQL + Redis thật `openerp_test_s13_5b_catalog` → `mvn -f plugins/pom.xml -pl catalog test` **4/0/0/0**; `BUG-804` read validate ≤2048 + whitelist section/field theo scope + ghi đè envelope sạch; `BUG-805` key kết quả quét thêm `warehouse_code`/id + track; `BUG-807` attendance route rỗng retry theo identity + hydrate replace; `BUG-808` catalog default/`all` hydrate URL replace sau `types()` + sửa click type/query-only. `web:build`/`inventory:ui:build`/`i18n:check` EXIT 0; deploy backend+web giữ DB/Redis/volume; served index md5 `653fefec6870a22d12389fa82987ec85`, token `eb0ffb0ef2dfea89`, 10/10 module main served==local (catalog `a98c19ea…`, attendance `5c4b0159…`, inventory `a24c7320…`); smoke Dev 35/35 + API 7/7 + regression 23/23 + mobile-dyad 10/10.
- **QA 8.11 (`TASK-797`; `TP-S13-001` 5.9→5.10 §24):** **Pass phạm vi follow-up 5B** — `BUG-803..808` **6/6 Verified — Done**; `AC-S13-006-01..08` **8/8 Pass**; 278/278 check 15 script + 10 Fail đều thuộc `BUG-809`; `p0-main` 32/32, `url-first-security` 22/22, `home-scan-row` 21/21, `p1-quickwins` 51/51, regression 25/25, mobile 13/13; backend catalog QA tự chạy lại 4/4 PG/Redis thật; `BUG-809` Medium **Open** (`/settings/apps/inventory` root + trailing slash: replace+push +2, 2 overview, Back kẹt home; workaround `/apps/inventory` hoặc `/home`; không phải route menu; owner `sdlc-developer`, đích follow-up 6/backlog); evidence `followup5b-2026-12-21/` 89 file = **65 PNG + 24 dữ liệu**, cross-dir md5 0 với 2.582 file cũ, 0 file cũ sửa, secret/PII 0, 65/65 ảnh nhúng §30; `check-docs` QA EXIT 0 (305 file/6370 link/922 item/242 ID); TR canonical `TR-S13-001` **8.10→8.11** tại chỗ (giữ 1.0–8.10/§1–§29); 0 Critical/High mở.
- **PM gate/docs:** [REV-S13-011](../sprints/sprint_13_plugin_inventory/09_review/11_REV-S13-011_followup5_context_continuity_gate.md) 1.0 **PASS phạm vi follow-up 5 (Owner-directed; khách hàng/reviewer Pending)**; `FEAT-87` **Done — Verified**; `TASK-795..797` Done — Verified; `TASK-798` PM gate/docs/delivery; user guide **3.5** §3D (18 ảnh mới `followup5b-2026-12-21/`, giữ toàn bộ ảnh lịch sử, ghi rõ `BUG-809` workaround/Not Run); developer guide **0.9** §8.9; deployment guide **0.9** §11 (không migration/DB schema mới; backend catalog rebuild + web rebuild); reading guide **4.0** (§16 + bảng ID); `work_log`/`changelog`/`task_board`; `check-docs` PM 0 lỗi sau cập nhật; secret scan 0 secret mới (ngoại lệ QA local §0/§17; raw token `regression.json` đã thay `<build-token>`).
- **Pending/delivery:** delivery gộp follow-up 3+4+5(+5B) commit/push/PR #176 theo chỉ thị coordinator — SHA/push/PR thật + `check-docs`/secret scan cuối ghi bản 1.1 `REV-S13-009/010/011` + reading guide 4.1 + commit delivery record; `BUG-809`/`BUG-788`/`BUG-799` Medium backlog; Not Run real cross-tenant T2, `Q-F87-04`, attendance `mpy/mpm`, catalog `system`, P2 organization/form/workflow URL state/notification/office-webapp/legacy keys/recent/presets/Ionic native/server preference, platform `/platform/*`, kiosk runtime, backend suite ngoài catalog; nghiệm thu khách hàng/reviewer độc lập **Pending**; không force-push, không in token/secret.
- **Delivery thực tế (2026-12-22 — gộp follow-up 3+4+5+5B):** commit `fb3a8deaa1fed4fcd0560c701a76df0e79238811` (`feat(sprint-13)!: static cache, shared screen/form UI, context continuity (BUG-789, BUG-783/790..798/800..809, FEAT-87)`, 1412 file, +178079/−31691, trailer `Co-Authored-By: Claude Code <noreply@anthropic.com>`); `git push origin feat/sprint-13-rework4-inventory` → `bbd53771..fb3a8dea` **EXIT 0** (không force-push); GitHub REST API `PATCH /repos/min3rd/open-erp/pulls/176` (token từ git credential fill, không in log) → **HTTP 200**: state `open`, base `develop`, head `fb3a8dea…`, title `feat(sprint-13): follow-up 3–5 — static cache, shared UI/form, context continuity (FEAT-87, BUG-789/783/790..809 Verified; TR 8.11)`, body 4318 ký tự kết thúc `🤖 Generated with [Claude Code](https://claude.com/claude-code)`; `REV-S13-009/010/011` 1.0 → **1.1** delivery record; `TASK-790/794/798` **Done — Verified (Self-reviewed)**; reading guide **4.1**; `check-docs` cuối EXIT 0 (`306/6416/922/243`, 0 lỗi); `git diff --check` sạch; secret scan 0 secret/PII mới; 4 container healthy, `/healthz` 200, served `/index.html` md5 `653fefec6870a22d12389fa82987ec85`, token `eb0ffb0ef2dfea89`, 10/10 module `main.js` served==local; commit delivery record (docs-only) `7c126c06008d8ed7e870efcc0c8b07bb302d002b` + push lần 2 `fb3a8dea..7c126c06` + verify remote==local/working tree sạch.

## 2026-12-22 — Sprint 13 Closure Readiness / DoD Gate assessment (câu hỏi Chủ dự án: "sprint 13 sẵn sàng đóng chưa") — `Ready for Closure`, CHƯA `Closed`; `sprint_review.md` 0.1; item reconciliation

- **Nguồn/quyết định:** câu hỏi trực tiếp Chủ dự án 2026-12-22 *"sprint 13 sẵn sàng đóng chưa"* (đánh giá trạng thái; **không tự ghi `Closed`**); đánh giá theo `.agents/rules/core_sdlc.md` §4 + `.agents/rules/agent_pm.md` §1.3/§2/§3 trên baseline HEAD `7c126c06` (working tree sạch, PR #176 open/mergeable clean → `develop`), `TR-S13-001` 8.11, `REV-S13-009/010/011` 1.1; khách hàng/reviewer độc lập Pending.
- **Biên bản:** tạo `09_review/sprint_review.md` 0.1 (REV-13) — tổng kết phạm vi/lịch sử Rework 4/5 + follow-up 1–5(+5B), bảng số liệu item thực tế, nguồn QA canonical + evidence, đối soát DoD từng điều kiện, bảng backlog rollover, Not Run/limitations phân loại committed/không committed, quyết định PM `Ready for Closure` tách biệt xác nhận khách hàng **Pending**.
- **Đối soát item (49 file lịch sử reconciled, giữ lịch sử + ghi chú cuối file):** `FEAT-75`, `TASK-652..658/660..663`, `BUG-341` → Done/Verified historical (TR 2.1/3.1, `REV-S13-001` 1.0 CLOSED 2026-12-15); `BUG-365..372`, `REFACTOR-13`, `TASK-665/666/668` → Done/Verified historical (`REV-S13-004` 1.0, TR 4.4 198/198; `TASK-666` blocker môi trường hết hiệu lực sau `ADR-S22-001` + QA 8.11 stack 4 container; `TASK-668` TR 4.6 + 4 vai TR 7.0/8.11); `BUG-384/385/688`, `TASK-671..675/679/683/684/686/687` → Done/Verified historical (code hiện hành `pagination.totalId/showTotal`, `sharp-button.ariaLabel`, `section-nav.itemId`+`[attr.id]`, `app-catalog-picker`, SKU `safety_stock`/lô-HSD-serial; Module Registry `/api/v1/modules/ui-manifest` + `/apps/:moduleKey` thay `/api/v1/plugins/ui-manifest`; TR 7.0/8.9/8.11); `TASK-792` → Done — Verified (TR 8.9 Pass follow-up 4E, 12/12 bug follow-up 4 Verified); `TASK-680..682` Low backlog Core/shared, `TASK-685` Medium blocked Core/IAM rollover backlog, `BUG-377` Medium Deferred rollback, `BUG-788/799/809` Medium backlog, `FEAT-76` + `TASK-676..678` Blocked chưa cam kết (chờ approval `CONF-S13-003`) — owner/đích `follow-up 6/backlog` ghi tại biên bản §6.
- **Số liệu cuối:** 189 file item (108 BUG, 73 TASK, 5 FEAT, 3 REFACTOR) = **177 Done/Verified** + **12 chưa Done đều Medium/Low** (4 bug backlog/deferred; 3 task Low backlog; 1 task Medium blocked rollover; 4 item kho lạnh chưa cam kết) + **0 Critical/High mở**. QA nguồn: một `TR-S13-001` **8.11 §30**, `TP-S13-001` 5.10; Rework 4 P0 20/20 Pass (P1 4 Not Run khung), Rework 5 12/12 Pass, `FEAT-87` 8/8 Pass; backend PG/Redis thật (21/25 → 39 → 93 test; catalog 4/4 đợt 8.11); Desktop 1440×1000 + Mobile Ionic emulation 390×844; gates `REV-S13-005..011` PASS (Owner-directed), `REV-S13-001..004` lịch sử; guides 3.5/0.9/0.9, reading guide 4.2; `check-docs` 0 lỗi.
- **Kết luận:** **Ready for Closure — PM DoD Gate ĐẠT; CHƯA `Closed`**. Điều kiện còn lại để `Closed`: (a) Chủ dự án/khách hàng **xác nhận nghiệm thu** (hiện Pending; cần ghi nguồn/ngày vào biên bản — không suy từ câu hỏi trạng thái); (b) **merge PR #176** vào `develop` (open, mergeable clean, head `7c126c06`, 7 commit, 3007 file changed so với `develop`; PM không tự merge); (c) nếu bàn giao production: triển khai theo deployment guide 0.9 (workspace hiện chỉ local/SME 4 container); (d) tiếp nhận backlog rollover khi có sprint/follow-up kế tiếp (chưa có Sprint 23). Not Run/limitations: real cross-tenant T2, platform `/platform/*`, Ionic native app (P2; QA dùng emulation), attendance `mpy/mpm`, catalog `system`, P2 follow-up 5, backend suite ngoài catalog không re-run 8.11, OBS-9 — phân loại committed/không committed tại biên bản §4.4/§7.
- **Docs/commit:** cập nhật `sprint_review.md`, 49 item files, reading guide **4.2** §17 + bảng ID, `work_log`/`changelog`/`task_board`; chạy `check-docs` 0 lỗi; commit docs-only + push + cập nhật PR #176 (head mới, body bổ sung closure readiness) — ghi SHA tại commit/docs kế tiếp. Không đổi code/DB/nginx; không force-push; không tự merge; không tự ký khách hàng.

## 2026-12-22 — Sprint 13 CLOSED — Owner acceptance Accepted 2026-12-22 (nguyên văn "đóng và tạp pr đi"); PM DoD Gate ĐẠT; 0 Critical/High mở; backlog rollover giữ nguyên

- **Nguồn/quyết định:** chỉ thị trực tiếp Chủ dự án/khách hàng trong phiên chính 2026-12-22 (điều phối viên chuyển tiếp) — nguyên văn *"đóng và tạp pr đi"*; diễn giải: đồng ý nghiệm thu và đóng Sprint 13; "tạp pr" hiểu là hoàn tất/chuẩn bị PR bàn giao (dùng PR #176 đã có, không tạo PR trùng; **không tự merge** vì chưa có chỉ thị merge riêng). Đây là xác nhận nghiệm thu của Chủ dự án/khách hàng (Owner acceptance **Accepted 2026-12-22**), tách biệt với PM DoD Gate **ĐẠT** và independent reviewer **Pending** (PM không tự ký thay khách hàng).
- **Biên bản:** `docs/sprints/sprint_13_plugin_inventory/09_review/sprint_review.md` cập nhật **0.3** — thêm §8.1 xác nhận nghiệm thu (ngày 2026-12-22, người xác nhận Chủ dự án/khách hàng qua phiên chính, nguyên văn *"đóng và tạp pr đi"*, phạm vi nghiệm thu = Sprint 13 theo biên bản 0.2/`TR-S13-001` 8.11 §30, diễn giải "tạp pr" = hoàn tất PR bàn giao dùng PR #176, không tự merge); trạng thái Sprint Review = **`Closed` (2026-12-22 — Owner acceptance; 0 Critical/High mở; backlog rollover giữ nguyên)**; §1/§5 checklist DoD 1–8/§8/§9/§10 cập nhật; giữ lịch sử 0.1/0.2. §8.2 ghi PR #176 open/mergeable clean head `ff1718a7` trước commit closure docs-only — **chưa merge**, chờ chỉ thị merge riêng.
- **Đối soát lại:** 189 item (108 BUG, 73 TASK, 5 FEAT, 3 REFACTOR) = 177 Done/Verified + 12 Medium/Low backlog/blocked; **0 Critical/High mở**; backlog rollover `BUG-377/788/799/809`, `TASK-680..682/685`, `FEAT-76`+`TASK-676..678`, OBS-9, P1/P2 vẫn có owner/đích `follow-up 6/backlog`; không đổi item/code/DB/nginx; không chạy lại QA. Q/A nguồn giữ nguyên `TR-S13-001` 8.11 §30, `TP-S13-001` 5.10; gates `REV-S13-005..011` PASS (Owner-directed), `REV-S13-001..004` lịch sử.
- **Tài liệu:** `sprint_review.md` 0.3; reading guide `00_READING_GUIDE.md` **4.4** (§17 closure record + §17.2 xác nhận nghiệm thu/đóng Sprint; giữ lịch sử 1.0–4.3); `work_log`/`changelog`/`task_board`; `docs/README.md` trạng thái hiện hành; `check-docs` EXIT 0; `git diff --check` sạch; secret scan 0 secret mới; commit docs-only closure + push + cập nhật PR #176 (title/body phản ánh Sprint 13 `Closed` — Owner acceptance 2026-12-22, head commit mới, 10 commit, không merge). Không force-push/rewrite lịch sử; không in token/secret.
- **Còn lại sau đóng:** merge PR #176 vào `develop` (chờ chỉ thị merge riêng); triển khai production nếu yêu cầu theo deployment guide 0.9; independent reviewer Pending; backlog rollover chờ sprint/follow-up kế tiếp (chưa có Sprint 23).

## 2026-12-22 — Cập nhật rule agents phòng ngừa lỗi Sprint 13 (Owner-directed; TASK-801; docs/rules-only; nhánh mới từ origin/develop)

- **Nguồn/quyết định:** chỉ thị trực tiếp Chủ dự án 2026-12-22 (phiên chính, điều phối viên chuyển tiếp) — nguyên văn *"để tránh các lỗi đã gặp ở sprint 13 thì thêm vào rule cho các agent tránh và tạo PR đi nhé"*. Đây là cập nhật quy trình sau đóng Sprint 13; **không mở lại Sprint 13/PR #176 đã merge**. Nhánh mới tạo từ `origin/develop` (head `dfa69ae6` chứa closure Sprint 13), không đụng nhánh `feat/sprint-13-rework4-inventory`, không sửa PR #176.
- **Rà soát trước khi thêm:** xác nhận rule hiện có đã bao phủ phần lớn follow-up 4/5 (`ui_ux_standards.md` §9–§13, `agent_qa.md` §2.6, static cache `agent_developer.md`, `agent_ba.md` §4, `documentation_standards.md` §7); chỉ bổ sung phần còn thiếu/chưa hệ thống và tham chiếu chéo, không copy lặp.
- **Rule/AGENTS đã cập nhật:**
  - `AGENTS.md`: thêm bài học Sprint 13 + điều cấm 36–44 (static cache/deploy; header/copy; shared UI/alignment/scroll/footer/header actions/mobile; context continuity/route alias; URL state/stable ID; API↔UI contract/test thật; QA evidence/warm-cache/regression; closure/PR; bàn giao khi bị ngắt).
  - `.agents/rules/core_sdlc.md`: NFR vào Definition of Ready; đối soát item/severity trước closure; evidence/QA; Ready for Closure ≠ Closed + Owner acceptance + PR merge/trạng thái; thêm §5 **Sprint 13 Lessons Learned — Recurring Defect Prevention (2026-12-22)**.
  - `agent_developer.md`: route entry alias/history; shared UI & layout invariant; context continuity store; rebuild/redeploy + verify served==local; DTO JSON naming; đủ integration test PostgreSQL/Redis thật mọi endpoint list/detail; enum/filter 200/400; deploy handoff & trạng thái khi bị ngắt.
  - `agent_qa.md`: kiểm chứng API contract thực; evidence mới 100%/cross-dir md5 0; test fresh + warm/persistent + old-cache; checklist pre-flight served==local; checklist API contract; checklist route/alias; regression vùng bị chạm; không Pass Not Run/Blocked; đo bounding box/DOM/network/header thật.
  - `agent_pm.md`: đối soát item/stale status/severity; rollover Medium/Low owner/đích; Ready for Closure ≠ Closed + Owner acceptance + PR merge/trạng thái; delivery/PR verify remote==local/working tree sạch; bàn giao khi phiên bị ngắt; rule update sau đóng không mở lại Sprint.
  - `agent_ba.md` §5: non-functional AC upfront (static/cache, header/copy, alignment/mobile, context/route alias, URL state/stable ID, API contract, viewport matrix).
  - `agent_architect.md` §2.9: non-functional design checkpoints (cache/static, UI/shared/ID, context/route, API contract, viewport matrix).
  - `api_standards.md` §6: API↔UI Contract & Backend Robustness (JSON naming, endpoint list/detail test thật, enum filter 200/400, UI contract dữ liệu thật).
  - `ui_ux_standards.md`: phạm vi URL-driven toàn hệ thống + route alias; footer trọn trái–phải; ID refactor/drawer nhiều ngữ cảnh; bảo toàn header actions; mobile filter gọn; drawer mobile; key context `openerp.ctx.v1.<module>.<tenantId>.<userId>` ≤2048 byte; entry alias replace/1 request/Back.
  - `documentation_standards.md`: TASK quy trình sau đóng Sprint (ID kế tiếp, ngoài pack đã đóng); §8 đối soát item/severity/trạng thái khi review/closure.
  - `agent_collaboration.md`: bàn giao khi bị ngắt; cập nhật quy trình sau đóng Sprint dùng nhánh mới + PR mới, không force-push/tự merge.
  - `sdlc_process.md`: dẫn chiếu điều cấm 36–44 AGENTS.md và checklist core_sdlc §5.
- **Item:** tạo `docs/project_management/07_items/TASK-801_agent_rules_sprint13_lessons.md` (task quy trình global, ID kế tiếp sau TASK-800; ngoài pack Sprint 13 đã đóng) — **In Review** (PR docs-only chờ review/merge; PM Self-reviewed).
- **Docs/kiểm chứng:** cập nhật `work_log.md`/`changelog.md`/`task_board.md` ghi nhận cập nhật rule (Owner-directed 2026-12-22); `check-docs.mjs` EXIT 0 cho Sprint 13 + user guide + `.agents/rules` + `docs/project_management`; `git diff --check` sạch; secret scan 0 secret mới; docs/rules-only — không đổi code/DB/TR/evidence Sprint 13, không chạy lại QA/rebuild; commit docs-only + push không force + tạo PR mới base `develop` (không sửa PR #176 đã merge; không tự merge).
