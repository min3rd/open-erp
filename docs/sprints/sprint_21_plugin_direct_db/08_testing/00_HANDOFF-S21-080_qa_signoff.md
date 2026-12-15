# HANDOFF-S21-080 — QA chốt TR-S21-001 3.0: QA sign-off PASS

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-080 / QA output (QA → PM) / Sprint 21 (`sprint_21_plugin_direct_db`) |
| Trạng thái / phiên bản / cập nhật | **Delivered — QA PASS / 1.0 / 2026-12-15** — không `Done`/DoD/Closure, không ký khách hàng |
| Owner / reviewer | `sdlc-qa` thực hiện / `sdlc-pm` đối soát gate 09 / khách hàng nghiệm thu riêng |
| Output | **TR-S21-001 3.0** (một TR canonical duy nhất, cập nhật từ 2.1, giữ 1.0–2.1) + evidence `S21-080_*` |
| Baseline | HEAD `931df4fdbd8f46582dd3b85e5920e3b513b9a410` (nhánh `feat/sprint-21-plugin-direct-db`) + working tree reopen 2026-12-15 chưa commit; QA **không commit/push** |
| Input đã đọc | CONF-S21-001 1.4 (AC-S21-18/19/20); TP-S21-001 1.1; ADR-S21-004 1.6; REV-S21-003 1.5 PASS; dev handoffs 063/066/070/071/072/073/074/075/076/077/078; QA handoffs 065/068; TR-S21-001 2.1 |

## 1. Verdict

**PASS — QA sign-off (3.0).** Tuyên bố chính xác:

> **Sprint 21 scope mới QA PASS; AC-S21-20 answer KHÔNG (scale chưa chứng minh trên host đơn) nhưng đáp ứng yêu cầu AC là trả lời kèm evidence+blocker+owner; KHÔNG phải là hệ thống đã scale.**

0 Critical/High mở; 0 blocker QA gate mở; 19/20 AC Pass, AC-S21-16 N/A có lý do (DES-UI 0.9.1, không UI mới); 0 Fail; 0 Blocked. Không DoD/Closure, không ký thay PM/khách hàng.

## 2. Bảng AC (trọng tâm)

| AC | Kết quả 3.0 | Bằng chứng chốt |
| :--- | :--- | :--- |
| 01–07, 09, 11, 12, 14, 15, 17 | **Pass** (regression/cited) | evidence 1.0–1.6 giữ nguyên; check-docs 3.0 exit 0 |
| **AC-S21-08 (viết lại)** | **Pass** | 9/9 typed; `createNativeQuery`/SQL-builder/string identifier = 0 |
| **AC-S21-10 (siết)** | **Pass** | 6 code Java↔TS↔i18n 6/6; fail-closed 9/9; **V-S21-88a 4/4 trên replica thật** `lag_ms=22871`→HARD_ERROR→recovery `lag_ms=79`; read-routing wired (`replica_ok_route_read=152`) |
| **AC-S21-13 (viết lại)** | **Pass** | 24+12 REST call-site gỡ; gRPC/Kafka; proto canonical; outbox A1 M-12 B (1800s, không auto FAILED→OK); SAAS+SINGLE_COMPANY |
| **AC-S21-18 (mới)** | **Pass** | QA tự re-run grep: DATA/LOGICAL/UNCLASSIFIED/STRING/EXEMPT = **0/0/0/0/0**; 16 deny-pattern + 1 allowlisted payload (không phải call-site); retired **30/30** (410/404, hết 405) |
| **AC-S21-19 (mới)** | **Pass** | 9/9 `@Entity` + `EntityManager.createQuery`/Panache; **241 typed-tests PASS** (20+52+169); PoC V-S21-98/99 2×2 qua EM/Panache thật, `SET LOCAL search_path` JTA + restore finally, cross/DDL denial; V-S21-100 restoration 4 field (22/22); REV 1.5 PASS; entity 85/59/83/0 |
| **AC-S21-20 (mới)** | **Pass (answer-requirement) / nội dung KHÔNG** | 4 vòng đo thật S21-051/073/074/078: **36.99/28.48/20.10 rps** (N=1/2/4), 0 leak, 0 REST lúc scale, Kafka 120/120 id/0 duplicate, routing thật; blocker+owner nêu rõ (SRE: tách host; Architect: giữ fail-closed ADR §7.1.1; PM/khách hàng: O-R21-05). **Không phải đã scale** |
| AC-S21-16 | **Not Run (N/A)** | DES-UI 0.9.1 — không có UI Sprint 21 |

## 3. Blocker/defect

- **0 bug Critical/High mở**: BUG-326/327/328/329 Resolved; không defect sản phẩm mới, không cấp BUG ID mới.
- B1/B2 Closed (2.1); **B3 Closed** (restoration 4 field, ADR 1.6); **B4 Accepted có owner** — service-token over plaintext, **KHÔNG mTLS** (mTLS = backlog PM/SRE; production set 3 env cùng secret); **B5 Closed** (replica harness 4/4); **B6 Closed** (retired 30/30 → 410/404).
- O-R21-05 (ngưỡng scale) Pending — gate PM/khách hàng, QA không tự ký.

## 4. Kiểm chứng bổ trợ

QA tự re-run `bash scripts/qa/s21/s21_grep_evidence.sh` (`S21-063_20261214T182735Z`, lưu `S21-080_*`): 0/0/0/0/0 + DENY=16/ALLOWLIST=1, entity 85/59/83/0. Đối soát trực tiếp surefire/log: 241 typed-tests + 30/30 + 4/4 + 22/22 + 9/9 + 13/13. `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs <TR>` → **exit 0, errors []** (`S21-080_20261215_check_docs.log`). Một TR canonical; không H2, không `.spec.ts`; random port; PG primary+replica/Redis/Kafka/MinIO thật. Không ảnh mới (backend-only), 24 ảnh 1.5/1.6 giữ lịch sử.

## 5. Rủi ro / giới hạn / việc tiếp theo cho PM

1. AC-S21-20 = KHÔNG trên host đơn 8-vCPU — không đổi thành CÓ, không bịa số; muốn tái đo cần tách host + quyết fail-mode `lag_sample_missing` (Architect) + chốt O-R21-05.
2. B4 token-only, KHÔNG mTLS — mTLS backlog có owner PM/SRE; cập nhật deployment manifest/CI secret (3 env cùng secret) ngoài write scope QA.
3. scope re-approval CONF 1.4 / ADR 1.6 vẫn Pending — QA không ký thay khách hàng; PM xét DoD gate 09.
4. Không chạy lại full 427-suite; regression đích + 241 typed test + blocker closure đủ cho QA verdict. Full-suite do PM quyết.
5. `evidence/logs/` bị `.gitignore` — PM cần `git add -f` bộ `S21-080_*` và log dev 070–078 nếu muốn đính kèm PR. QA không commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-15 | QA chốt TR-S21-001 3.0 PASS; AC-S21-19 PASS, AC-S21-20 KHÔNG-answer-satisfied; 0 Critical/High; handoff output | `sdlc-qa`; baseline `931df4fd`; self-verified; KHÔNG commit/push |
