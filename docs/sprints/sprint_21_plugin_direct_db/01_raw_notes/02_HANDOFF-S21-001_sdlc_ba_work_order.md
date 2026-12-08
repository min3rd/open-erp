# HANDOFF-S21-001 — Work order bước 02–04 cho `sdlc-ba`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | HANDOFF-S21-001 / Work order / Sprint 21 — `sprint_21_plugin_direct_db` |
| Trạng thái / phiên bản / cập nhật | Completed — BA bàn giao 02–04 / 1.1 / 2026-12-08 |
| Owner / reviewer | `sdlc-pm` / `sdlc-ba` nhận việc (Accepted khi bắt đầu) |
| Baseline | `develop` commit `8281238e` + working tree Sprint 20 chưa commit |
| Đọc trước | [RAW-S21-001](./01_RAW-S21-001_plugin_direct_db_access_requirements.md) · [READ-S21-001](../00_READING_GUIDE.md) · [AGENTS.md](../../../../AGENTS.md) · [agent_ba.md](../../../../.agents/rules/agent_ba.md) |

## 1. Mục tiêu gói việc

Chuyển yêu cầu thô "plugin tự nhận connection info và kết nối trực tiếp CSDL, bỏ giao thức trung gian" thành bộ tài liệu bước 02–04 đủ để người dùng quyết định scope/AC:

1. Phân tích nghiệp vụ/kỹ thuật, luồng dữ liệu hiện tại và phương án thay thế.
2. Đối chuẩn mô hình plugin truy cập CSDL của các hệ thống tương tự.
3. Soạn `CONF-S21-001` với scope/AC nháp và **Q1–Q14** có phương án/trade-off để người dùng chọn.

**Không** thiết kế chi tiết DB/API/runtime (thuộc Architect bước 05–06), **không** tạo item, **không** viết code.

## 2. Input, phiên bản và baseline

| Input | ID/phiên bản | Vai trò |
| :--- | :--- | :--- |
| Yêu cầu gốc | RAW-S21-001 0.1 (2026-12-08) | Nguồn duy nhất của lời người dùng; giữ nguyên mục 1 khi cập nhật |
| Reading guide | READ-S21-001 0.1 | Bối cảnh, hiện trạng, xung đột, reservation |
| Quy tắc | AGENTS.md; core_sdlc; agent_ba; agent_collaboration; documentation_standards | Ràng buộc quy trình |
| Hiện trạng Sprint 19 | `05_solutions/03_ADR-S19-001…07_ADR-S19-005`, `06_designs/**` | Baseline RLS/GUC/datasource/gateway cần phân tích tác động |
| Hiện trạng Sprint 20 | `05_solutions/03_ADR-S20-002`, `06_designs/architecture/02_DES-ARCH-S20-002` | Ràng buộc `SINGLE_COMPANY` in-process, `SAAS` container |
| Source | `TenantDatasourceService`, `PluginMigrationExecutor`, `PluginDataExecutor`, `PluginDataGrpcService`, `plugin.json` của 9 plugin | Bằng chứng hiện trạng; chỉ đọc |
| Baseline git | `develop` `8281238e`; working tree có thay đổi Sprint 20 chưa commit | Ghi vào mọi tài liệu; không sửa file Sprint 20 |

## 3. Owner, write scope, dependency

| Trường | Giá trị |
| :--- | :--- |
| Owner | `sdlc-ba` |
| Reviewer | `sdlc-pm` đối soát; người dùng duyệt scope/AC tại CONF |
| Write scope được phép | `docs/sprints/sprint_21_plugin_direct_db/01_raw_notes/01_RAW-S21-001_plugin_direct_db_access_requirements.md` (cập nhật 0.2, giữ nguyên mục 1)<br>`docs/sprints/sprint_21_plugin_direct_db/02_analysis/01_ANL-S21-001_plugin_direct_db_analysis.md` (tạo mới)<br>`docs/sprints/sprint_21_plugin_direct_db/03_benchmarks/01_BENCH-S21-001_plugin_direct_db_benchmarks.md` (tạo mới)<br>`docs/sprints/sprint_21_plugin_direct_db/04_confirmation/01_CONF-S21-001_sprint_21_scope_and_ac.md` (tạo mới) |
| Không được ghi | Mọi file ngoài 4 đường dẫn trên; đặc biệt `docs/sprints/sprint_20_*`, `AGENTS.md`, `.agents/rules/*`, `src/**`, `plugins/**`, source code |
| depends_on | RAW-S21-001 0.1; READ-S21-001 0.1 |
| blocks | SOL/ADR/DES bước 05–06; item bước 07; toàn bộ code Sprint 21 |
| Handoff | Khi xong, ghi `Accepted/Returned` và báo PM bằng tóm tắt; không tự mở bước 05 |

## 4. Output bắt buộc

### 4.1. `RAW-S21-001` 0.2

- Giữ nguyên văn mục 1.
- Bổ sung: bối cảnh, thuật ngữ, phân loại yêu cầu (architecture refactor), xung đột quy định, giả định có mã, Q1–Q14.
- Không biến diễn giải của PM thành lời người dùng.

### 4.2. `ANL-S21-001` — Phân tích

Tối thiểu gồm:

1. Problem statement: vì sao mô hình trung gian hiện tại gây vấn đề (latency, coupling, giới hạn query descriptor, vận hành, khả năng plugin tự chủ dữ liệu) — phân biệt **vấn đề thực** với **mong muốn kiến trúc**.
2. Hiện trạng luồng dữ liệu: plugin → SDK → gRPC/Gateway → Core executor → schema; cross-plugin read/write; event; migration; tenant context. Kèm sơ đồ và link source.
3. Persona/actor: plugin developer, tenant admin, platform ops, security/compliance.
4. User stories `US-S21-01…` và business rules `BR-S21-01…` (tối thiểu: cô lập tenant, quyền dữ liệu, credential, migration, rollback, audit).
5. Phân loại dữ liệu: dữ liệu plugin sở hữu, dữ liệu liên plugin, dữ liệu Core, dữ liệu platform; ai được đọc/ghi.
6. Phương án mô hình DB (A/B/C/D/E) với trade-off: cô lập, chi phí, vận hành, migration, hiệu năng, multi-tenant runtime.
7. Tác động lên 9 plugin hiện hữu và manifest/query/migration.
8. Tác động lên `PluginDataServiceGrpc`, Kafka, Internal Write Proxy; phương án bỏ/giữ/chuyển đổi.
9. Threat model sơ bộ: plugin độc hại, SQL injection, credential leak, cross-tenant, DDL phá hoại, resource exhaustion.
10. AC nháp `AC-S21-01…` (đề xuất, chưa duyệt) và tiêu chí nghiệm thu đo được.
11. Risk `R-S21-01…` + biện pháp giảm thiểu.
12. Open questions Q1–Q14 (không tự trả lời).

### 4.3. `BENCH-S21-001` — Đối chuẩn

- Tối thiểu 4–6 hệ thống/pattern có nguồn thật (URL + ngày truy cập): Odoo, ERPNext/Frappe, một ERP self-host khác, PostgreSQL RLS/schema-per-tenant, credential/secret management, plugin sandbox.
- Với mỗi nguồn: mô hình DB, cách plugin truy cập dữ liệu, cô lập tenant, migration/credential, bài học áp dụng/không áp dụng cho open-erp.
- **Cấm bịa nguồn**; nếu không truy cập được, ghi rõ.

### 4.4. `CONF-S21-001` — Xác nhận

- Scope in/out, AC nháp/đề xuất, Q1–Q14 với phương án/trade-off và khuyến nghị (không tự chọn thay người dùng).
- Gate **Pending**; không ghi Approved/Sign-off khi chưa có nguồn người dùng.
- Ghi rõ ảnh hưởng đến AGENTS.md điều cấm #24 và `agent_architect.md` mục 2.7: cần người dùng duyệt thay đổi rule.
- Ghi rõ rủi ro nếu không đủ thông tin: không mở design/code.

## 5. Câu hỏi bắt buộc phải có trong CONF (Q1–Q14)

| Mã | Câu hỏi | Phương án cần trình |
| :--- | :--- | :--- |
| Q1 | Phạm vi dữ liệu plugin được truy cập | Chỉ dữ liệu của mình / được đọc chéo plugin / được đọc cả Core; rủi ro từng phương án |
| Q2 | Mô hình CSDL đích | Shared DB + RLS / Schema-per-(Tenant,Plugin) / Database-per-Tenant / Database-per-(Tenant,Plugin) / khác |
| Q3 | Mức cấp connection và chọn tenant | Per plugin / per tenant / per (tenant, plugin); runtime đa tenant vs per-tenant runtime; chi phí |
| Q4 | Quản lý credential | Core cấp động / Vault / K8s Secret / config; rotation, TTL, thu hồi |
| Q5 | Migration/schema ownership | Plugin tự migrate / Core migrate hộ / hybrid; Entity Registry |
| Q6 | Kiểm soát truy vấn | Manifest descriptor/allowlist / SQL tự do / ORM; DDL; SQL injection |
| Q7 | Số phận giao thức | Bỏ gRPC / giữ cross-plugin read / giữ chuyển đổi; Kafka; Internal Proxy |
| Q8 | Ghi liên plugin | Trực tiếp / qua proxy / qua event; nhất quán giao dịch |
| Q9 | Read-replica | Cấp URL thế nào; plugin ghi primary; read-after-write |
| Q10 | Bảo mật/vận hành | Role least privilege, quota, timeout, audit, chống leak credential |
| Q11 | Rollout | Từng plugin / big-bang; dual-mode; rollback |
| Q12 | `SINGLE_COMPANY` vs `SAAS` | Cùng cơ chế / khác; không phá Sprint 20 |
| Q13 | Backup/health ownership | Core / plugin / ops |
| Q14 | Bằng chứng nghiệm thu | Cross-tenant, credential, SQL safety, failure isolation, E2E, docs |

## 6. Điều cấm trong gói việc

- Không code, không sửa `src/**`, `plugins/**`, migrations, config, SDK.
- Không tạo item `FEAT/TASK/REFACTOR/BUG` hoặc file trong `07_items/`; PM cấp ID sau `CONF` + `DES`.
- Không tự trả lời Q1–Q14, không tự ký `CONF`, không ghi `Approved`.
- Không sửa AGENTS.md/rules; chỉ đề xuất nội dung cần sửa trong CONF/ANL.
- Không sửa file Sprint 20 hoặc các index (`docs/README.md`, task board, work log, changelog) — PM là writer.
- Không bịa nguồn benchmark; không đưa secret/dữ liệu cá nhân vào docs.

## 7. Cách kiểm chứng và điều kiện hoàn thành

| Kiểm tra | Cách thực hiện | Điều kiện đạt |
| :--- | :--- | :--- |
| Truy vết yêu cầu | Mỗi mục trong RAW mục 1→ ANL/BR/AC/Q | Không bỏ sót; không thêm scope không có nguồn |
| Nguồn benchmark | URL + ngày truy cập thật | Không có nguồn bịa; nguồn không truy cập được ghi rõ |
| Xung đột rule | Bảng riêng dẫn AGENTS #24 + architect §2.7 | Có phương án xử lý, không tự sửa |
| Tenant isolation | Phân tích fail-closed cho từng phương án Q2/Q3 | Không có phương án "bỏ tenant_id/RLS" |
| Gate | CONF ghi Pending, không Approved | Không tự ký |
| Link/ID | `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs` | Exit 0; không link gãy trong phạm vi |
| Bàn giao | Tóm tắt file đã tạo, Q mở, rủi ro | PM đọc được, không cần hỏi lại vị trí |

## 8. Bàn giao

Khi hoàn tất, gửi PM:

1. File đã tạo/cập nhật + ID/phiên bản.
2. Tóm tắt 5–10 dòng: vấn đề, phương án nổi bật, Q nào chặn CONF, rủi ro lớn nhất.
3. Xác nhận không sửa ngoài write scope, không tạo item/code.
4. Đề xuất thứ tự người dùng nên trả lời Q1–Q5 trước.

## 9. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-08 | PM tạo work order bước 02–04 cho `sdlc-ba`; input/baseline/write scope/output/kiểm chứng/Q bắt buộc | Yêu cầu người dùng 2026-12-08; RAW-S21-001 |
| 1.1 | 2026-12-08 | BA hoàn tất: RAW 0.2, ANL 0.1, BENCH 0.1, CONF 0.1; PM đối soát, chuyển trạng thái Completed; CONF vẫn Pending | `sdlc-ba`; PM đối soát |
