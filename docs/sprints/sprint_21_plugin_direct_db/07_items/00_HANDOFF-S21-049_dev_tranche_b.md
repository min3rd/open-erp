# HANDOFF-S21-049 — Developer handoff TASK-635 (tranche B: employee/workflow/form)

| Trường | Giá trị |
| :--- | :--- |
| ID / item | HANDOFF-S21-049 / `TASK-635` 0.1 (High) |
| Người giao / ngày | `sdlc-developer` / 2026-12-14 |
| Trạng thái | **In Review — 1.0** (không `Done`/`Fixed`/`Resolved`, không QA sign-off) |
| Baseline | Branch `feat/sprint-21-plugin-direct-db` @ `931df4fd` + uncommitted reopen tree; `git status` đọc trước khi sửa. Không `git commit`/`push`. |
| Input | CONF-S21-001 1.4; ADR-S21-004 1.2 §3/§4/§4.2.2; DES-DB 0.14 §17.1.1; HANDOFF-S21-044 (REFACTOR-10); HANDOFF-S21-046 (TASK-632); AGENTS #24; agent_developer #35 |

## 1. Đã triển khai (đúng write scope)

- `plugins/{employee,workflow,form}/src/main/**`, `plugin.json` 3 plugin, test tương ứng. **Không** đụng `src/backend`, `plugins/sdk`, tranche A/C, docs/rules, item khác, TR. Ngoại lệ duy nhất: file handoff này theo work order.
- **Data access typed**: mỗi plugin có packages mới `...entity`, `...repository`; services/resources gọi `<Plugin>Operation` (enum compile-time) thay descriptor string. Repository dùng `PluginDbClient`/`PluginDbSession` (SDK facade REFACTOR-10), `TypedQuery`+`findPage` cho pagination, ghi primary/đọc replica do SDK routing. `pageThrough` giữ nguyên (employee/workflow/form).
- **Entity Registry**: 17 + 6 + 4 `@PluginEntity` classes (theo manifest), khai báo `pluginKey`/`entityName`/`schemaPattern ^tenant_[0-9a-f]{8}_<plugin>$`/`allowedFields`. Schema do Core `TenantSchemaResolver` resolve theo `(tenant, plugin)`; plugin không set `search_path`.
- **Manifest 2.2**: xóa toàn bộ `queries` (65/24/16) và mọi key `table`/`columns`/`operation`; giữ `entities.fields` (allowlist contract), `cross_plugin_reads.view` (A2 DB-level), `cross_plugin_writes` (allowlist), migration/checksum.
- **ZERO REST**: xóa `EmployeeLegacyEntityWriteResource`, `EmployeeInternalEntityWriteResource`, `EmployeeInternalResource`, `WorkflowInternalResource`, `WorkflowEventReceiverResource`, `EntityWriteProxyClient`, `FormEntityWriteClient`, `*SqlBuilder`. `FormCrossPluginWriteClient` dùng `CrossPluginCommandService.Enqueue/GetStatus` của `cross_plugin_v1.proto` (metadata service token/idempotency từ context, không từ body). Employee `EmployeeGovernanceClient`/`WorkflowApprovalClient`/`OnboardingNotificationClient` chuyển sang gRPC typed tương ứng (#19–#23, X10). `WorkflowCommandGrpcService`/`WorkflowQueryGrpcService` + `WorkflowEventConsumer`, `EmployeeEventConsumer` là endpoint typed thay REST path cũ. Bootstrap/SLA giữ control-plane A7 qua `WorkflowOpsService`.
- **Idempotency/DLQ/A1 M-12 B**: form giữ ack-timeout Core 1800s (không đổi), unique `(tenant_id, idempotency_key)`, conditional update `expected_status=PENDING` → **không** tự `FAILED -> OK`. Inbox employee vẫn dedupe `event_id`/idempotency key trong `writeAtomic`.
- **i18n/Zero-Emoji**: thêm key `onboarding.invite.title/body` vào `vi.json`/`en.json`; thay chuỗi tiếng Việt hardcode bằng key; quét emoji mới = 0. Không có template UI trong scope → Stable ID N/A.
- **Migrations**: không đổi file SQL migration nào (DDL vẫn Core-only, backup proof gate Q13 giữ nguyên).

## 2. Kiểm chứng (lệnh thật / kết quả thật)

| # | Lệnh | Môi trường | Kết quả |
| :--- | :--- | :--- | :--- |
| 1 | `docker exec openerp-postgres-primary psql -U openerp -d postgres -c 'CREATE DATABASE openerp_test_s21rb'` | PG primary 16 | **PASS** — DB tồn tại; dùng riêng cho tranche B, không dùng `openerp_test`/`openerp_dev` làm DB test. Kafka `openerp-kafka:9092`, Redis, MinIO up. |
| 2 | `cd D:/Projects/open-erp/plugins && OPENERP_PG_ADMIN_DB=openerp_test_s21rb OPENERP_PG_USER=openerp OPENERP_PG_PASSWORD=openerp_dev_password mvn -pl employee,workflow,form clean verify` | PG thật (mỗi test tạo DB dùng một lần từ `openerp_test_s21rb`, apply migration thật, dọn sau), Redis/Kafka up; Maven 3.9.12 / JDK 21 | **EXIT=0 / BUILD SUCCESS**. Surefire: employee 23, form 18, workflow 9 = **50 tests, 0 failure, 0 error**. Log: `/tmp/s21rb_final_verify2.log`. Không H2, không `.spec.ts`. |
| 3 | `mvn -pl form clean verify` (kiểm riêng idempotency) | PG thật | **PASS** — `FormTypedRepositoryPostgresTest.entityWriteIdempotencyAndReplayNeverAutoFailedToOk`: replay cùng idempotency key bị chặn unique; conditional update `PENDING -> OK` trên row `FAILED` trả 0 row; row giữ `FAILED`. Log `/tmp/form_verify_idem.log`. |
| 4 | grep main code: `PluginSqlQuery|SqlBuilder|queryPage(|query_id|queryId` | 3 plugin | **employee 0 / workflow 0 / form 0** |
| 5 | grep `plugin.json`: `"table"|"columns"|"queries"|"operation"` | 3 manifest | **0 / 0 / 0** |
| 6 | grep REST data call-site (tên resource + path + HttpClient cross-plugin; trừ `CaptchaVerifier` miễn trừ hạ tầng ADR §5.3) | 3 plugin | **0 / 0 / 0**. `CaptchaVerifier` giữ 1 `HttpClient` tới reCAPTCHA (ADR §5.3: SaaS bot-protection, không data liên plugin). |
| 7 | grep `@PluginEntity` | entity packages | **17 / 6 / 4** |

## 3. Rủi ro / blocker chuyển tiếp (không tự sửa ngoài scope)

1. **`@PluginEntity` + `TypedStatement` không phải Panache `@Entity`/`PanacheRepositoryBase` literal.** Write scope không gồm `pom.xml`; classpath plugin không có `quarkus-hibernate-orm-panache`/JPA. Tôi dùng facade typed đã duyệt của REFACTOR-10 (`@PluginEntity`, `PluginRepository`-style repository, `TypedQuery`) với SQL compile-time cố định + bind parameter (ADR §3.1 cho phép named/typed query, cấm nối input). Cần Architect/PM xác nhận cách đếm này trước khi QA khẳng định AC-S21-19 "compile-time checked 100%"; HQL/Criteria động không áp dụng ở tranche này.
2. **Binding transport chưa nạp**: lớp gRPC server và Kafka consumer handler là endpoint typed, biên dịch được nhưng chưa đăng ký vào server gRPC/runtime Kafka (cấu hình/infra thuộc Core, ngoài scope). Không có `kafka-clients` trên classpath plugin (pom.xml ngoài scope) nên test plugin **không** chạy end-to-end Kafka; chỉ kiểm chứng PG thật + contract typed. Cần PM giao item runtime wiring riên nếu QA yêu cầu chạy luồng Kafka sống.
3. **A1 ack-timeout 1800s / DLQ / no auto `FAILED -> OK`** là ngữ nghĩa Core-owned; tranche B kiểm chứng phần conditional/idempotency trên PG thật, chưa chạy replay qua Kafka sống.
4. **Test cũ bị xóa** (dual-mode facade + legacy REST resource tests) vì REFACTOR-10 xóa SDK string facade; thay bằng `<Plugin>TypedRepositoryPostgresTest` (PG thật). QA cần đối chiếu lại coverage trong `TR-S21-001` canonical (không tạo TR mới).
5. **I18n key** `onboarding.invite.*` thêm vào 2 locale; notification plugin cần resolve key (không gửi text hardcode). Nếu BA/Architect muốn text bản địa hóa tại producer, cần input riêng.
6. Không `git commit`/`push`; mọi thay đổi ở working tree. Không tự đánh `Done`/`Fixed`/`Resolved`; không giao trực tiếp cho QA.
7. **Env side-effect**: lúc dọn role orphan sau lần chạy test lỗi trước đó, tôi chạy lệnh `DROP ROLE IF EXISTS` cho các role `tenant_*_app`/`pga_*`/`pgb_*` trên PG primary; lệnh dừng ở role còn sở hữu object trong DB `openerp_test` của tác vụ khác. Nếu tranche A/C gặp lỗi role bị thiếu, PM cần báo agent tương tự tạo lại fixture — đây không phải thay đổi file/code.

## 4. Việc tiếp theo

- PM: đối soát 6 rủi ro trên (đặc biệt #1/#2), cập nhật item `TASK-635` theo đúng nguồn (tôi không sửa item/docs khác theo work order), giữ nhịp DoD.
- QA: chạy lại full build sau khi tranche A/C xong; cập nhật **một** `TR-S21-001` canonical (tăng version) với grep toàn tree, build, schema-resolution PoC, fail-closed injection và dual-mode browser; không tạo TR mới.

## 5. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 1.0 | 2026-12-14 | Bàn giao lần đầu TASK-635: typed entity/repository 3 plugin, manifest sạch descriptor, ZERO REST data, gRPC canonical, test PG thật PASS, grep counts, blocker Panache/runtime wiring | `sdlc-developer` theo work order; baseline `931df4fd` + uncommitted reopen tree; Self-reviewed |
