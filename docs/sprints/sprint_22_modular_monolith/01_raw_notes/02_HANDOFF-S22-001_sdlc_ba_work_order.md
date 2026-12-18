# [HANDOFF-S22-001] Bàn giao sdlc-ba thực hiện bước 01–04 Sprint 22

| Trường | Giá trị |
| :--- | :--- |
| ID / scope / phiên bản | HANDOFF-S22-001 / Sprint 22 — bước 01–04 (RAW/ANL/BENCH/CONF) / 1.0 |
| Trạng thái tài liệu | Ready — dispatched |
| Trạng thái handoff | Ready (PM giao), người nhận `sdlc-ba` chuyển Accepted/Returned |
| Cập nhật / người giao / người nhận | 2026-12-17 / `sdlc-pm` / `sdlc-ba` |
| Item / input / đọc tiếp | Chưa có item (bước 07 chưa mở) / [RAW-S22-001](./01_RAW-S22-001_modular_monolith_requirements.md) 0.1, [READ-S22-001](../00_READING_GUIDE.md) 0.1 / [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017`; working tree 111 file thay đổi Sprint 13 chưa commit (không revert/ghi đè) |

## 1. Mục tiêu và phạm vi

**Mục tiêu:** Chuẩn hóa yêu cầu "loại bỏ dạng microservice và plugin hiện tại, chuyển về monolothic phù hợp doanh nghiệp vừa và nhỏ" thành bộ tài liệu bước 01–04 có scope/AC đo được, truy vết được và nguồn xác nhận rõ ràng, làm đầu vào cho Architect (bước 05–06).

**AC cá nhân cần đạt (đề xuất, BA chốt lại tại CONF):**
- AC-S22-01: Một backend artifact Quarkus duy nhất chứa Core + 10 module nghiệp vụ in-process; không còn plugin container/deployer/runtime mode container; `src/plugin-gateway` không còn trong kiến trúc vận hành.
- AC-S22-02: Không còn gRPC data plane, Kafka bắt buộc, image builder/OCI registry, mTLS plugin certs, vòng đời install/uninstall/upgrade plugin và manifest-driven schema.
- AC-S22-03: Multi-tenant `tenant_id` + RLS fail-closed trên toàn bộ bảng dữ liệu module trong một schema thống nhất; không còn schema `tenant_<id8>_<plugin>`; có đường migrate dữ liệu cũ không mất dữ liệu.
- AC-S22-04: Module bật/tắt theo tenant qua `ModuleRegistry` + `tenant_modules` (thay plugin lifecycle); RBAC/permission module được seed và thực thi ở backend.
- AC-S22-05: Một web app duy nhất tích hợp UI 10 module (bundle same-origin theo registry tĩnh); không còn dynamic plugin UI manifest/session-token/runtime gateway/plugin_token; giữ 100% i18n, shared UI, stable element ID, table/data-view standards.
- AC-S22-06: Giữ đủ tính năng nghiệp vụ hiện có của 10 module (catalog, organization/org-structure, employee, form, workflow, attendance, document-template, in-app-notification, office-webapp, inventory) trên monolith, không hồi quy các luồng chính đã có AC trước.
- AC-S22-07: Hạ tầng SME tối giản: 1 lệnh chạy docker compose gồm web, backend, postgres, redis; RAM thấp; không cần Kafka/Mongo/MinIO/read-replica; backup/restore/health hoạt động trên topology mới.
- AC-S22-08: `AGENTS.md`, `.agents/rules/*`, `docs/system/architecture/SYSTEM_BLUEPRINT.md`, developer/deployment/user guides được cập nhật đồng bộ với kiến trúc monolith (có ADR + nguồn người dùng).
- AC-S22-09: Không mất cô lập tenant/RBAC/audit; test backend trên PostgreSQL + Redis thật; frontend không `.spec.ts`; QA end-to-end desktop + mobile với 0 Critical/High mở.
- AC-S22-10: Không phá working tree Sprint 13; không commit/push/merge/tag/PR.

**Phạm vi ghi (write scope) của `sdlc-ba`:**
- `docs/sprints/sprint_22_modular_monolith/01_raw_notes/` (chuẩn hóa RAW-S22-001 lên 0.2; không xóa nguyên văn)
- `docs/sprints/sprint_22_modular_monolith/02_analysis/01_ANL-S22-001_modular_monolith_analysis.md` (+ tài liệu 02 nếu cần)
- `docs/sprints/sprint_22_modular_monolith/03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md`
- `docs/sprints/sprint_22_modular_monolith/04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md`
- Không sửa code, không sửa `AGENTS.md`/rules/blueprint (PM/Architect làm sau gate), không sửa sprint khác.

## 2. Đầu ra

| Artifact/file | ID/phiên bản | Thay đổi | Consumer |
| :--- | :--- | :--- | :--- |
| `01_RAW-S22-001_modular_monolith_requirements.md` | RAW-S22-001 0.2 | BA chuẩn hóa, giữ nguyên văn mục 1 và tách diễn giải | Architect, PM |
| `01_ANL-S22-001_modular_monolith_analysis.md` | ANL-S22-001 1.0 | Problem statement, actor/user story, business rules, module inventory 10 module, scope bỏ/giữ, NFR SME, AC nháp, rủi ro, câu hỏi/giả định | Architect, khách hàng |
| `01_BENCH-S22-001_modular_monolith_benchmarks.md` | BENCH-S22-001 1.0 | Đối chuẩn Odoo/ERPNext/Tryton/Frappe/Forgejo… modular monolith, module toggle, shared DB RLS, Docker Compose SME; nguồn + ngày truy cập | Architect |
| `01_CONF-S22-001_sprint_22_scope_and_ac.md` | CONF-S22-001 1.0 | Scope/AC-S22-01…10 đo được, truy vết người dùng, Desktop/Mobile, danh sách bỏ/giữ, giả định A-S22-01…10, phần "cần người dùng xác nhận" | Architect, PM, QA |

## 3. Kiểm tra và vấn đề còn lại

| Lệnh/bước/môi trường | Kết quả thực tế | Evidence |
| :--- | :--- | :--- |
| Đọc repo baseline & kiểm kê plugin/module, test, compose | Đã làm sơ bộ bởi PM (xem RAW §3) | [RAW-S22-001](./01_RAW-S22-001_modular_monolith_requirements.md) |
| BA hoàn thành 01–04 | Not Run | Chưa có |
| `node .agents/skills/sdlc-workflow/scripts/check-docs.mjs docs/sprints/sprint_22_modular_monolith` | Not Run | Chạy sau khi BA xong |

**Lưu ý bắt buộc:**
- Người dùng là nguồn CONF cho phần scope/AC đã nêu trong RAW; BA ghi rõ phần nào người dùng quyết trực tiếp và phần nào là diễn giải/giả định cần xác nhận sau. **Không tự ký Approved thay khách hàng**; CONF ghi `Nguồn = chỉ thị người dùng 2026-12-17` cho phần giao trực tiếp, các giả định A-S22-xx ghi rõ trạng thái "chờ người dùng xác nhận" nếu chưa có trả lời.
- Nêu rõ yêu cầu phi chức năng SME đo được: số container, RAM mục tiêu (đề xuất tham chiếu), thời gian khởi động, lệnh cài 1 bước, không cần Kafka/Mongo/MinIO/read-replica.
- Liệt kê đầy đủ 10 module nghiệp vụ và tính năng/endpoint chính cần giữ (đọc `plugins/*/plugin.json` + docs sprint liên quan).
- Nêu rủi ro migration dữ liệu từ schema `tenant_<id8>_<plugin>` sang schema thống nhất, rủi ro hồi quy nghiệp vụ, rủi ro bảo mật tenant, rủi ro phá working tree Sprint 13.
- Trả về cho PM: file đã tạo/sửa, tóm tắt scope/AC, câu hỏi cần PM/người dùng làm rõ, lệnh đã chạy và kết quả.

## 4. Phản hồi người nhận

| Người nhận | Ngày | Accepted/Returned | Lý do/hành động |
| :--- | :--- | :--- | :--- |
| `sdlc-ba` | — | Pending | — |
