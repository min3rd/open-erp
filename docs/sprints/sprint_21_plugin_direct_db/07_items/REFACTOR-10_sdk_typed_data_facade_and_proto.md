# REFACTOR-10 — SDK typed data facade + canonical cross-plugin proto

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | REFACTOR-10 / Refactor / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — SDK typed data facade + proto canonical cross_plugin_v1.proto; bàn giao HANDOFF-S21-044/081/071/072; 241 typed tests PASS; AC-S21-08/13/18/19 Pass; không Critical/High mở |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `CONF-S21-001` 1.4 (AC-S21-08/13/18/19); `ADR-S21-004` 1.2 §4.2/§4.4; `DES-API-S21-001` 1.7 §20.1; `DES-ARCH` 0.15; inventory `EVID-REOPEN-001` 0.1 |
| depends_on / blocks | Design ready PASS (`REV-S21-003` 1.2) / blocks `TASK-634…636` (plugin tranche), `TASK-639` |

## Mục tiêu / AC
Thay SDK data facade string-based bằng typed Entity/Repository; phát hành **một** proto canonical `plugins/sdk/src/main/proto/cross_plugin_v1.proto` (package `openerp.crossplugin.v1`, 11 service + rpc/message/enum/oneof đã định nghĩa trong DES-API §20.1). Bỏ `PluginSqlQuery`, `queryPage` string, query descriptor string, `ResponseKey` map cho data access; bỏ 3 bản `plugin_data.proto` trùng + `Execute(query_id)`/`ExecuteBatch`. Metadata tenant/plugin/trace/idempotency lấy từ token/mTLS, không từ body.

## Write scope (chỉ)
`plugins/sdk/src/main/java/com/vn9melody/openerp/plugin/sdk/data/**`, `plugins/sdk/src/main/proto/**`, `plugins/sdk/pom.xml`; KHÔNG sửa plugin cụ thể, backend, docs thiết kế, rules.

## Output
Facade typed (`@Entity`/`PanacheRepositoryBase` hoặc Repository interface sinh stub), proto artifact trong plugin-sdk, danh mục API cũ→mới, build PASS.

## Kiểm chứng
`mvn -pl plugins/sdk clean verify` PASS; grep `PluginSqlQuery|queryPage\(|query_id` trong sdk main = 0; stub proto sinh đúng 11 service; test trên PostgreSQL/Redis thật (cấm H2), không `.spec.ts`; bàn giao `HANDOFF` kèm baseline/file/lệnh/kết quả.

## Bàn giao 0.2 — 2026-12-14

- Chi tiết: [HANDOFF-S21-044](./00_HANDOFF-S21-044_dev_refactor10.md) 1.0 (baseline, file đổi, lệnh/kết quả, blocker).
- Đã đổi: proto canonical `cross_plugin_v1.proto` (12 service/20 rpc), xóa `plugin_data.proto` SDK + 12 class facade string, thêm `PluginEntity`/`PluginRepository`/`PluginRepositoryRegistry`/`TypedQuery`, thay `queryPage` bằng `findPage(TypedQuery)`, 3 test mới.
- Kiểm chứng: `cd plugins && mvn -pl sdk -am clean verify` **EXIT=0**, 53 test / 0 fail / 0 error (PostgreSQL + MinIO thật); grep `PluginSqlQuery|queryPage(|query_id` trong SDK main = **0**; stub sinh 12 `*ServiceGrpc.java`.
- Chưa xong / blocker: 2 proto trùng ở `src/backend` + `src/plugin-gateway` ngoài write scope (TASK-631); 13 + 47 file plugin main còn dùng facade cũ, chờ TASK-634…636; discrepancy 11 vs 12 service giữa work order và DES-API §20.1 (đã triển khai 12 theo thiết kế); PoC schema resolution AC-S21-19 vẫn Blocked (TASK-632).

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item theo reservation, chờ Design ready | Chỉ thị 2026-12-14; ADR-S21-004 1.2 |
| 0.2 | 2026-12-14 | Developer triển khai xong phần trong write scope; chuyển In Review, bàn giao HANDOFF-S21-044 1.0; build SDK PASS, grep = 0; ghi 4 blocker chuyển PM/QA | `sdlc-developer`, baseline `931df4fd` + docs reopen; Self-reviewed |
