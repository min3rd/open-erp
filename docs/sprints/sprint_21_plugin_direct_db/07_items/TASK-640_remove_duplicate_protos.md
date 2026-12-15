# TASK-640 — Xóa 2 proto trùng, consumer backend/gateway dùng canonical

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-640 / Task / Sprint 21 (mở lại 2026-12-14) |
| Trạng thái / phiên bản / severity | **Done 1.0 / High (QA TR-S21-001 3.0 PASS sign-off 2026-12-15; PM DoD REV-S21-002 5.0 CLOSED)** — xoá proto trùng + consumer dùng cross_plugin_v1.proto; HANDOFF-S21-060; AC-S21-18/19 Pass |
| Owner / reviewer | `sdlc-developer` / `sdlc-qa` + `sdlc-pm` |
| Đầu vào | `REFACTOR-10` handoff 1.0 (2 proto trùng ngoài write scope SDK); `TASK-631` handoff gap #1 (backend `pom.xml` chưa có dependency `plugin-sdk` → adapter là stub transport-agnostic); `ADR-S21-004` 1.2 §4.4; `DES-API` 1.7 §20.1; `REV-S21-003` 1.2 (F-02 proto 1 file canonical) |
| depends_on / blocks | `REFACTOR-10` (proto canonical), `TASK-631` (consumer backend) / blocks QA AC-S21-18/19, `TASK-639` |

## Mục tiêu / AC
Đúng **một** file proto cho cross-plugin data: `plugins/sdk/src/main/proto/cross_plugin_v1.proto`. Xóa `src/backend/src/main/proto/plugin_data.proto` và `src/plugin-gateway/src/main/proto/plugin_data.proto` (cả hai còn `Execute(query_id)`/`ExecuteBatch`). Cập nhật mọi consumer trong `src/backend` + `src/plugin-gateway` sang package `openerp.crossplugin.v1` (stub từ plugin-sdk artifact), bỏ `query_id`/descriptor string. **Thêm dependency `plugin-sdk` vào `src/backend/pom.xml` (và gateway nếu cần) để adapter gRPC stub từ TASK-631 wire thành `@GrpcService extends *ImplBase` thay vì stub transport-agnostic** (gap #1 TASK-631). Không tạo proto thứ 2; metadata từ token/mTLS.

## Write scope (chỉ)
`src/backend/src/main/proto/**`, `src/backend/pom.xml`, `src/backend/src/main/java/.../modules/plugin/data/**`, `src/backend/src/main/java/.../modules/eventhub/grpc/**` (wire adapter), `src/plugin-gateway/src/main/proto/**`, `src/plugin-gateway/pom.xml`, `src/plugin-gateway/src/main/java/.../gateway/{data,grpc}/**`, test tương ứng. KHÔNG sửa sdk (REFACTOR-10 xong), plugin tranche, docs, rules, other items.

## Output
2 proto trùng bị xóa; consumer backend/gateway compile với canonical proto; grep `plugin_data.proto|Execute\(query_id\)|ExecuteBatch` trong `src/backend`/`src/plugin-gateway` = 0.

## Kiểm chứng
`mvn -pl src/backend,src/plugin-gateway clean verify` (targeted) PASS trên PostgreSQL/Redis thật; gateway gRPC test đúng service list; grep count = 0 ghi trong handoff; cấm H2.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-14 | PM tạo item sau handoff REFACTOR-10 (2 proto trùng sót) | Chỉ thị 2026-12-14; ADR-S21-004 1.2; REFACTOR-10 handoff |
