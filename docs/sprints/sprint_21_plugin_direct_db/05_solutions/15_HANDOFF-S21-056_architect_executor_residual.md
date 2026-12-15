# HANDOFF-S21-056 — Architect: phán quyết residual executor (SDK prepared-statement vs Panache query)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-056 / Work order (PM → Architect) / Sprint 21 |
| Trạng thái / phiên bản / cập nhật | **Dispatched 1.0 / 2026-12-14** |
| Owner / reviewer | `sdlc-pm` giao / `sdlc-architect` nhận; reviewer nếu đổi contract |
| Nguồn | Tranche B handoff `00_HANDOFF-S21-058` risk #2; tranche C handoff `00_HANDOFF-S21-059` residual #1; `ADR-S21-004` 1.3 §14.1.2; user directive RAW-S21-002 §1 |

## 1. Vấn đề (cần phán quyết trước QA/DoD)
Sau re-issue, cả 9 plugin đã có **`@Entity`/`@Table`/`@Column` + `PanacheRepositoryBase<Entity,ID>` + `@RegisterEntity` thật** (framework type, PM xác minh: tranche B `@PluginEntity`=0, tranche C `@PluginEntity`=0), compile-time kiểm tra field/chữ ký repository. **Nhưng** runtime executor vẫn chạy qua SDK `PluginDbClient`/`BoundStatement` (fixed bound-statement catalog) thay vì `EntityManager`/Panache query API — tranche C nêu rõ: "entity/repository/PU là framework thật nhưng runtime chưa đi EntityManager/Panache query". Tranche B tương tự (test dùng JDBC seam tương đương, chưa live PU).

## 2. Yêu cầu QUYẾT ĐỊNH (ghi ADR, không tự sửa code)
Đối chiếu **nguyên văn chỉ thị** "bỏ cái kiểu phải khai báo table, field của table bằng string đi, dùng entity, repository của framework cho đảm bảo" + D3 ("type-safe, kiểm tra được tại compile time cho entity/field/chữ ký repository"):
- **Câu hỏi:** với entity/repository/PU là framework type thật + fixed bound-statement (không string table/column từ input, compile-time field check), có thỏa chỉ thị không? Hay bắt buộc runtime query phải đi `EntityManager`/Panache query API để AC-S21-19 Pass?
- **Tùy chọn:** (a) chấp nhận intermediate — entity/repo/PU là framework, fixed statement catalog là execution seam được compile-time validate; ghi rõ đây không phải "khai báo bằng string" và nêu residual; (b) yêu cầu đổi executor sang `EntityManager.createQuery`/Panache query cho 9 plugin — đánh giá chi phí/độ rủi ro, có cần item mới + re-issue không.
- **Không hạ AC:** nếu chọn (a), phải chứng minh (a) vẫn thỏa "entity/repository của framework" và không vi phạm cấm string; nếu không thỏa, chọn (b) hoặc trình PM/xin người dùng xác nhận (không tự hạ AC-S21-08/19).

## 3. Write scope / Output
- Cập nhật `ADR-S21-004` → **1.4** (mục "Executor residual decision"), `11_DELIVERY-S21-004` → 1.4; `DES-DB`/`DES-ARCH` chỉ nếu đổi contract. Giữ toàn bộ lịch sử.
- Không đụng `09_review/**`, `07_items/**`, `08_testing/**`, code, POM, rules, reading guide, PM index.
- Output: quyết định (a)/(b) + đối chiếu nguyên văn chỉ thị; nếu (b): item/path đề xuất + ước lượng; nếu (a): điều kiện để QA ghi AC-S21-19 (không được tự Pass, vẫn cần live PU PoC). Verification ID mới nếu cần. check-docs 0 error.
- Nếu đổi AC/scope → flag PM/xác nhận người dùng, không tự duyệt.

## Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | PM giao Architect phán quyết residual executor sau 3 tranche re-issue | Chỉ thị 2026-12-14; handoff 058/059; ADR 1.3 |
