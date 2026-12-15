# TASK-645 — Đóng 3 REST data path còn sót + sửa proto contract test

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-645 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — đóng 3 REST data path còn sót + sửa proto contract test; HANDOFF-S21-064; REST data 0; AC-S21-18 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | TASK-639 grep evidence (`S21-063_*`) — REST data = 4 dòng/3 nhóm; TASK-644 blocker #1 (proto test FAIL); PM verify real; `ADR-S21-004` 1.4 §4.2.2 map X8/X4/X10; `REV-S21-003` 1.4; AGENTS.md #24 |
| depends_on / blocks | `TASK-640/641/644`, `TASK-639` / blocks AC-S21-18 zero-REST, QA, DoD |

## Mục tiêu / AC
Đưa REST data call-site về **0** (AC-S21-18) và proto contract test PASS:
- **D1 (X8):** `src/backend/.../eventhub/resource/PublicDocumentVerifyResource.java:76` dùng `baseUrl + "/api/v1/doctpl/internal/verify/"` + HttpClient tới receiver `plugins/document-template/.../resource/InternalVerifyResource.java:29` — map sang gRPC typed (`DocumentVerifyService.Verify` theo ADR map X8) hoặc chứng minh public-edge ngoài cross-plugin (nhưng ADR đã map gRPC → phải đổi).
- **D2 (X4/5/6/11):** `src/backend/.../eventhub/service/PluginEventHubService.java:195` forward `"/api/v1/" + target + "/internal-events"` (do `PluginEventRelayJob` gọi) — đổi sang Kafka/outbox `openerp.events` (ý tưởng F-01 map) hoặc gRPC typed, KHÔNG REST.
- **D3 (X10):** `src/backend/.../notification/resource/InternalNotificationResource.java:71-72` `@POST /onboarding-invite` mang PII + forward tới in-app-notification — map sang gRPC `NotificationCommandService.NotifyOnboarding` theo ADR map X10.
- **Proto test:** `plugins/sdk/src/test/java/.../data/CrossPluginProtoContractTest.java:43` expected `List.of("Enqueue","GetStatus")` → thêm `"Dispatch"`; `:65` `assertEquals(20, rpcTotal)` → 21 (sau rpc Dispatch của TASK-644).
Giữ A1–A9 allowlist (không mang business payload), §5.3 infra exemption, A1 M-12 B, không REST mới.

## Write scope (gói con)
- Gói A (SDK test): `plugins/sdk/src/test/java/.../data/CrossPluginProtoContractTest.java` (2 dòng).
- Gói B (backend 3 path): `src/backend/src/main/java/.../eventhub/resource/PublicDocumentVerifyResource.java`, `plugins/document-template/src/main/java/.../doctpl/resource/InternalVerifyResource.java`, `src/backend/src/main/java/.../eventhub/service/PluginEventHubService.java` (+ `PluginEventRelayJob` nếu cần), `src/backend/src/main/java/.../notification/resource/InternalNotificationResource.java`, test tương ứng.
KHÔNG đụng grpc/crossplugin (TASK-644 xong), proto (TASK-644 xong), docs/rules/TR/other items.

## Output / kiểm chứng
Gói A: `mvn -f plugins/sdk/pom.xml test -Dtest=CrossPluginProtoContractTest` PASS 4/4.
Gói B: `bash scripts/qa/s21/s21_grep_evidence.sh` (TASK-639 script) → REST data = **0** (không còn D1/D2/D3); targeted test PASS trên PG/Redis/Kafka thật; handoff `00_HANDOFF-S21-064_dev_final_rest.md`; NO H2/.spec.ts/commit/push.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item từ TASK-639 grep + TASK-644 blocker | Chỉ thị 2026-12-14; grep evidence S21-063; PM verify |
