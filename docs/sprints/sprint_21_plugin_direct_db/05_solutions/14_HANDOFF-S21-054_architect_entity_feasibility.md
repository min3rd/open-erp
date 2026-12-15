# HANDOFF-S21-054 — Architect: giải quyết gap thiết kế Entity/Repository (tranche BLOCKED)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-054 / Work order (PM → Architect) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-14** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` nhận; reviewer `sdlc-qa` re-check nếu đổi contract |
| Nguồn | `TASK-636` handoff `00_HANDOFF-S21-050` (BLOCKED); PM xác minh read-only; chỉ thị người dùng 2026-12-14 |

## 1. Vấn đề (PM xác minh read-only)
Thiết kế `ADR-S21-004` 1.2 §3 / `DES-DB` 0.14 §17.1.1 / `DES-ARCH` 0.15 §19.2 yêu cầu plugin dùng `@Entity` + `PanacheRepositoryBase` + `pu-<plugin>` + Core `TenantSchemaResolver`/`AbstractPuSchema*Resolver` + `@RegisterEntity`. **Hiện trạng code không khả thi:**
- POM 9 plugin chỉ có `plugin-sdk` — **thiếu `quarkus-hibernate-orm-panache` / JDBC driver / cấu hình datasource**.
- `AbstractPuSchemaConnectionResolver`, `RegisterEntity`, `TenantSchemaConnectionProvider` chỉ nằm ở `src/backend/src/main/java/.../core/**` — **không phải artifact publish** để plugin depend.
- `REFACTOR-10` giao SDK facade **typed-JDBC** (`set_config('search_path', ...)` trong `PluginDbConnectionManager.java:551`), không phải @Entity/JPA; 0 `@Entity`/`PanacheRepositoryBase` trong 9 plugin.
- `mvn -pl attendance,document-template,office-webapp clean compile` FAIL 200 lỗi cannot-find-symbol (`PluginDataClient`/`PluginSqlQuery`/`PluginQueryResult` đã bị REFACTOR-10 xóa mà plugin chưa có API thay thế được dạy rõ trong design theo từng plugin).
- Reviewer `REV-S21-003` 1.2 PASS ở mức **thiết kế**, không bắt được tính khả thi triển khai — không có nghĩa design implementable.

## 2. Yêu cầu QUYẾT ĐỊNH (Architect)
Chọn và ghi ADR rõ nguồn/lý do/trade-off/rollback, KHÔNG tự sửa code/POM:
- **Hướng A (theo sát chỉ thị "dùng entity/repository của framework"):** publish Core resolver/annotation thành artifact dùng chung (vd tách module `core-plugin-spi` hoặc đưa vào `plugin-sdk`), bổ sung dependency `quarkus-hibernate-orm-panache` + cấu hình `pu-<plugin>` cho 9 plugin trong DESIGN (kèm POM mẫu, bước kích hoạt, thứ tự migration/Entity Registry). Mô tả cách plugin compile-time check entity/field/chữ ký repository mà không reintroduce string table/column.
- **Hướng B (thay thế typed-JDBC):** nếu quyết định chấp nhận facade typed-JDBC của REFACTOR-10 là "repository của framework", phải chỉ ra rõ framework nào (Quarkus Agroal + repository pattern tự định nghĩa?) và định nghĩa lại "Entity Registry" cho phù hợp — **nhưng phải đối chiếu trực tiếp với nguyên văn chỉ thị người dùng 2026-12-14 "dùng entity, repository của framework cho đảm bảo"**; nếu hướng B không thỏa chỉ thị, KHÔNG chọn và ghi rõ lý do.
- **Khuyến nghị PM:** ưu tiên Hướng A để không đổi ý người dùng; nếu Hướng A quá tốn kém, nêu rõ để PM trình người dùng quyết định (không tự hạ AC).

## 3. Write scope / Output
- Cập nhật `ADR-S21-004` → **1.3** (mục mới "Entity feasibility resolution" + decision + verification IDs), `DES-DB` → **0.15**, `DES-ARCH` → **0.16**, `DES-API` → **1.8** nếu đổi contract, `SOL` → 1.3; `11_DELIVERY-S21-004` → 1.3 (dòng gap→quyết định).
- **Không** đụng `09_review/**`, `07_items/**`, `08_testing/**`, code, POM thật, rules, reading guide, PM index.
- Output: hướng đã chọn + lý do đối chiếu chỉ thị; POM mẫu/dependency list; 6 bước kích hoạt cho 9 plugin; định nghĩa Entity Registry sau amend; condition re-issue TASK-634/635/636; check-docs 0 error.
- Nếu quyết định đổi AC/scope (vd typed-JDBC thay @Entity), ghi rõ cần người dùng xác nhận — PM không tự duyệt.

## 4. dependency
`depends_on`: TASK-636 handoff BLOCKED. `blocks`: re-issue TASK-634/635/636, Wave 2A/2B, QA, DoD. Không tuyên bố implementable khi chưa có PoC compile 1 plugin trong scope Developer.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | PM giao Architect giải quyết gap Entity/Repository do tranche C BLOCKED | Chỉ thị 2026-12-14; TASK-636 handoff; PM verify |
