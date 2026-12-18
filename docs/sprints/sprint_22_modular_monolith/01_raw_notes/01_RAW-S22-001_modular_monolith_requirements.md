# RAW-S22-001 — Yêu cầu chuyển open-erp sang Modular Monolith cho SME

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | RAW-S22-001 / Raw note / Sprint 22 — `sprint_22_modular_monolith` |
| Trạng thái / phiên bản / cập nhật | Draft — BA chuẩn hóa, giữ nguyên văn mục 1 / 0.2 / 2026-12-17 |
| Owner / reviewer | `sdlc-pm` ghi nhận; `sdlc-ba` chuẩn hóa tại 0.2 / Chưa review độc lập |
| Nguồn | Tin nhắn trực tiếp của người dùng phiên chính ngày 2026-12-17, chuyển cho `sdlc-pm` |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017`; working tree có 111 file thay đổi chưa commit (rework Sprint 13 inventory) — **không revert/ghi đè** |
| Đầu vào | [READ-S22-001](../00_READING_GUIDE.md) 1.0; [HANDOFF-S22-001](./02_HANDOFF-S22-001_sdlc_ba_work_order.md) 1.0 |
| Đọc trước / đọc tiếp | [READ-S22-001](../00_READING_GUIDE.md) / [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) · [BENCH-S22-001](../03_benchmarks/01_BENCH-S22-001_modular_monolith_benchmarks.md) · [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md) |

**Lịch sử phiên bản**

| Phiên bản | Ngày | Người thực hiện | Nội dung |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-17 | `sdlc-pm` | Ghi nhận nguyên văn yêu cầu, diễn giải D1–D7, hiện trạng, xung đột và giả định A-S22-01…10 |
| 0.2 | 2026-12-17 | `sdlc-ba` | Chuẩn hóa RAW: giữ nguyên văn mục 1; không xóa D1–D7/A-S22-01…10; bổ sung ghi chú nguồn/diễn giải, đối chiếu repo baseline; liên kết ANL/BENCH/CONF |

## 1. Nguyên văn yêu cầu của người dùng

> "@sdlc-pm (agent) loại bỏ dạng microservice và plugin hiện tại đi, chuyển về làm monolothic phù hợp cho doanh nghiệp vừa và nhỏ."

Nguồn: người dùng phiên chính, 2026-12-17. Không có yêu cầu nào khác kèm theo trong cùng lượt.

## 2. Diễn giải đã được điều phối ghi nhận kèm yêu cầu (không phải lời người dùng)

Phần này là diễn giải phạm vi kỹ thuật do người giao việc (phiên chính) chuyển kèm; khi mâu thuẫn, mục 1 là nguồn duy nhất của lời người dùng. Người dùng cần xác nhận lại các giả định tại mục 5.

| # | Diễn giải | Nội dung |
| :--- | :--- | :--- |
| D1 | Chuyển kiến trúc | Từ microservice + plugin runtime hiện tại sang **modular monolith** phù hợp doanh nghiệp vừa và nhỏ (SME). |
| D2 | Phải bỏ | Plugin container/runtime deployer; `src/plugin-gateway`; gRPC data plane; Kafka bắt buộc; vòng đời cài/gỡ/nâng cấp plugin + manifest-driven schema; dynamic plugin UI loading; schema-per-tenant-plugin `tenant_<id8>_<plugin>`; image builder/registry; mTLS plugin certs. |
| D3 | Phải giữ | Multi-tenant `tenant_id` + RLS; RBAC; 100% i18n; shared UI; các tính năng nghiệp vụ của 10 plugin hiện có; Entity Registry/metadata (điều chỉnh cho monolith); audit; backup. |
| D4 | Mô hình module | Package/module rõ ràng trong monolith; bật/tắt tính năng theo gói/permission/module-flag theo tenant thay cơ chế plugin. |
| D5 | Một backend artifact | Một backend Quarkus duy nhất chứa Core + toàn bộ module nghiệp vụ in-process; một web app duy nhất (UI module tích hợp); một PostgreSQL (+ Redis). |
| D6 | Phi chức năng SME | Cài/chạy 1 lệnh (docker compose tối giản: web, backend, postgres, redis); RAM thấp; không cần Kafka/Mongo/MinIO/read-replica; tài liệu triển khai/dev/user guide cập nhật. |
| D7 | Tài liệu quản trị | Cập nhật `AGENTS.md`, `.agents/rules/*`, `docs/system/architecture/SYSTEM_BLUEPRINT.md`, developer/deployment/user guides cho phù hợp kiến trúc mới. |

## 3. Bối cảnh hiện trạng (PM kiểm tra sơ bộ, baseline `453e9017` + working tree)

1. `src/backend` là Quarkus app (~511 file Java) gồm `core/*` và `modules/{plugin, eventhub, iam, platform, notification, deployment, workflow, attendance, core}`; `modules/plugin` ~174 file chứa runtime/deployer/gateway/data/datasource/db control-plane/manifest.
2. `plugins/` gồm 10 plugin nghiệp vụ (`attendance`, `catalog`, `document-template`, `employee`, `form`, `in-app-notification`, `inventory`, `office-webapp`, `organization`, `workflow`) + `sdk` + `persistence-spi`; mỗi plugin có `plugin.json` manifest schema 2.2, migrations riêng, test riêng; phần lớn có `web/` UI build ra custom element.
3. `src/plugin-gateway` là Quarkus service riêng cho `PluginDataServiceGrpc`; `docker-compose.plugin-gateway.yml`, `deployments/k8s/plugin-gateway/`.
4. `deployments/onprem/backend-bundle` đã chứng minh mô hình compose in-process: Core lib + 9 plugin lib jar + manifest/migrations/UI thành một fast-jar; nhưng vẫn giữ plugin manifest/lifecycle/schema và plugin runtime token/gate.
5. Sprint 21 (CLOSED kỹ thuật 2026-12-15) đã chuyển plugin sang Entity/Repository type-safe trong persistence unit `pu-<plugin>`, schema `tenant_<id8>_<plugin>`, cross-plugin qua gRPC/Kafka; đây là baseline cần thay đổi.
6. Môi trường phiên này: Java 21, Maven 3.9.12 (offline compile `src/backend` đã PASS), Node 24; Docker Desktop đã khởi động, container `openerp-postgres-primary` (PostgreSQL 16) và `openerp-redis` (Redis 7.2) đang chạy; chưa có DB `openerp_test`/`openerp_read` (sẽ tạo khi chạy test). Không chạy `git commit`/`push`/`merge`/`tag`/`PR`.

## 4. Xung đột với quy định hiện hành (cần ADR + cập nhật rule có nguồn)

| Nguồn | Nội dung đang ràng buộc | Ảnh hưởng |
| :--- | :--- | :--- |
| [AGENTS.md](../../../../AGENTS.md) — Ranh giới Core vs. Plugins | Nghiệp vụ khác phải tách Plugin độc lập, đăng ký Entity Registry | Yêu cầu chuyển sang module in-process trong một backend |
| [AGENTS.md](../../../../AGENTS.md) điều cấm #24, #25 | Cross-plugin chỉ qua gRPC/Kafka; cấm REST; schema `tenant_<id8>_<plugin>` | Yêu cầu bỏ gRPC/Kafka data plane và schema-per-plugin |
| [AGENTS.md](../../../../AGENTS.md) Tech Stack | MongoDB, Kafka, Read-Replicas trong stack | SME không cần; Kafka/Mongo/read-replica không bắt buộc |
| [agent_architect.md](../../../../.agents/rules/agent_architect.md) mục 2.3–2.7 | Plugin manifest, tenant_<id8>_<plugin>, gRPC/Kafka, pool per (tenant, plugin) | Trái trực tiếp mô hình monolith |
| [agent_developer.md](../../../../.agents/rules/agent_developer.md) | Giao tiếp liên plugin gRPC/Kafka, cấm REST | Cần quy tắc module boundary mới cho monolith |
| [SYSTEM_BLUEPRINT.md](../../../system/architecture/SYSTEM_BLUEPRINT.md) | Mô hình "Microservices & Modular Plugin-based Architecture" | Phải viết lại theo Modular Monolith |

**Quyết định của PM:** giữ nguyên `AGENTS.md` và rules cho đến khi có `CONF` + `ADR` của Sprint 22; người dùng đã ra chỉ thị đổi kiến trúc (nguồn CONF), PM ghi nhận và không tự ký thay khách hàng. Sau ADR được chấp thuận, PM/BA cập nhật rule/blueprint có dẫn nguồn người dùng + ADR.

## 5. Giả định và điểm cần người dùng xác nhận (không tự quyết)

| Mã | Nội dung | Mặc định đề xuất cho Sprint 22 |
| :--- | :--- | :--- |
| A-S22-01 | Giữ đúng 10 module nghiệp vụ hiện có, không thêm nghiệp vụ mới | Giữ 10 module |
| A-S22-02 | Mô hình multi-tenant: một PostgreSQL, một schema thống nhất `public`, `tenant_id` + RLS fail-closed cho mọi bảng tenant | Đề xuất chốt |
| A-S22-03 | Bỏ hẳn mã nguồn plugin runtime/deployer/gateway/gRPC/Kafka khỏi nhánh chính (không giữ dual-mode) | Đề xuất bỏ hẳn |
| A-S22-04 | Module bật/tắt theo tenant bằng `tenant_modules` + `ModuleRegistry` trong code; không còn cài/gỡ/nâng cấp plugin runtime | Đề xuất chốt |
| A-S22-05 | UI module được build cùng pipeline web app, phục vụ same-origin theo registry tĩnh; không còn `plugin_token`, `/api/v1/plugins/ui-manifest`, `/api/v1/plugins/runtime/*` | Đề xuất chốt |
| A-S22-06 | Dữ liệu cũ ở schema `tenant_<id8>_<plugin>` được migrate bằng công cụ/script có kiểm thử sang schema thống nhất; không mất dữ liệu tenant | Đề xuất chốt |
| A-S22-07 | Hạ tầng tối thiểu 4 container (web, backend, postgres, redis); Kafka/Mongo/MinIO/read-replica/PgBouncer không bắt buộc (giữ cấu hình tùy chọn ngoài default nếu không cản trở) | Đề xuất chốt |
| A-S22-08 | Mã nguồn module nghiệp vụ hiện ở `plugins/` sẽ được tái cấu trúc thành module in-process; giữ đường dẫn cũ hay đổi tên thư mục cần quyết định theo chi phí link tài liệu lịch sử | Architect đề xuất, ghi rõ |
| A-S22-09 | Mobile Ionic giữ nguyên chức năng hiện có, gọi cùng API monolith | Đề xuất chốt |
| A-S22-10 | Phạm vi SCC/scale-out lớn, K8s production hardening không thuộc Sprint 22 | Đề xuất loại trừ |

## 6. Ràng buộc thực hiện

- Không revert/ghi đè 111 file thay đổi working tree Sprint 13.
- Không chạy `git commit`/`push`/`merge`/`tag`/`PR`.
- Không dùng H2/in-memory mock DB; backend test chạy PostgreSQL + Redis thật; không viết `.spec.ts`.
- Không hardcode URL frontend; 100% i18n; Zero-Emoji; stable element ID; shared table/data-view standards; không đưa secret thật vào docs/log/ảnh.
- Mọi item có file riêng trong `07_items/`; đúng một TR canonical duy nhất trong `08_testing/`.
- Không báo PASS/CLOSED khi thiếu bằng chứng; ghi rõ lệnh đã/chưa chạy và blocker.

## 7. Ghi chú chuẩn hóa của BA (0.2 — 2026-12-17)

1. **Nguồn lời người dùng:** mục 1 được giữ nguyên văn, không sửa chữ, không diễn giải lại. Đây là nguồn duy nhất của lời người dùng trong tài liệu này.
2. **Phân biệt diễn giải:** mục 2 (D1–D7) là diễn giải phạm vi do người giao việc ghi nhận kèm yêu cầu, không phải lời người dùng; mục 5 (A-S22-01…10) là giả định đề xuất. BA không xóa hoặc gộp các mục này; mọi đề xuất chi tiết hóa được tách sang [ANL-S22-001](../02_analysis/01_ANL-S22-001_modular_monolith_analysis.md) và [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md).
3. **Trạng thái xác nhận:** người dùng đã trực tiếp yêu cầu loại bỏ dạng microservice và plugin hiện tại, chuyển sang monolithic phù hợp SME (mục 1). Chi tiết scope/AC, D1–D7 và từng giả định A-S22-01…10 vẫn **Đề xuất — chờ người dùng xác nhận (Pending)**; BA/PM không tự ký `Approved`.
4. **Đối chiếu repo baseline (BA kiểm tra nhanh ngày 2026-12-17, branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree):**
   - `plugins/pom.xml` liệt kê `persistence-spi`, `sdk` và 10 module nghiệp vụ: `catalog`, `inventory`, `in-app-notification`, `organization`, `employee`, `form`, `workflow`, `attendance`, `office-webapp`, `document-template`.
   - `deployments/onprem/backend-bundle/pom.xml` hiện gom Core lib + **9** plugin lib (chưa thấy `plugin-inventory`) + assets vào một fast-jar; đây là bằng chứng in-process khả thi nhưng vẫn dùng manifest/migrations/plugin UI runtime và chưa đủ 10 module.
   - `docker-compose.yml` có nhiều service/profile; `backend-dev` mount `/var/run/docker.sock`, đặt `OPENERP_PLUGIN_DEPLOYER_RUNTIME=docker`, `OPENERP_PLUGIN_RUNTIME_*`, `plugin-certs` và các service plugin container (`catalog-*`). `deployments/onprem/docker-compose.onprem.yml` đã có topology 4 container mặc định (postgres, redis, backend, web) + proxy tùy chọn profile `tls`, nhưng vẫn ở chế độ `SINGLE_COMPANY`/bundle plugin.
   - `src/frontend/shared/plugin-host/plugin-host.service.ts` gọi `/api/v1/plugins/ui-manifest` và `/api/v1/plugins/session-token`, ghép `plugin_token` cho `/api/v1/plugins/runtime/{pluginKey}/...`; `src/frontend/web/angular.json` có 10 project `*-plugin` build vào `META-INF/resources` của từng module.
   - `TenantDatasourceService.java` tạo schema `tenant_<id8>_<plugin>` (id8 = 8 ký tự hex đầu của tenant UUID; ký tự không phải `[a-z0-9]` trong plugin key đổi thành `_`, tối đa 40 ký tự), role `<schema>_owner`/`<schema>_app`/`<schema>_backup`; phần lớn module dùng schema isolation, chỉ một số migration có RLS policy (theo READ/RAW hiện trạng).
5. **Không báo Approved:** RAW 0.2 là bản chuẩn hóa tài liệu; không tạo approval sản phẩm, không thay đổi scope đã giao, không thay thế `CONF`.
