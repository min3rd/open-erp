# Roadmap Tranche 2–3 — Sprint 19: Gia Cố Nền Tảng

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | SOL-S19-002 / Solution (roadmap) / Sprint 19 (`sprint_19_platform_hardening`) |
| Trạng thái / phiên bản / cập nhật | Implementation Baseline (Self-reviewed) / 1.0 / 2026-12-06 |
| Owner / reviewer | `sdlc-architect` / Chưa review độc lập; phụ thuộc câu trả lời Chủ dự án |
| Đầu vào | [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) 0.1; [CONF-S19-001](../04_confirmation/01_CONF-S19-001_sprint_19_scope_and_ac.md) 1.0 Owner-directed; [ANL-S19-001](../02_analysis/01_ANL-S19-001_platform_hardening_analysis.md) 0.1; baseline `e6be3e9d` |
| Đọc trước / đọc tiếp | [SOL-S19-001](./01_SOL-S19-001_platform_hardening_solution.md) · [ADR-S19-001](./03_ADR-S19-001_rls_session_tenant_guc.md) / [DES-ARCH-S19-001](../06_designs/architecture/01_DES-ARCH-S19-001_tranche_1_runtime_and_dataflow.md) |

> [!IMPORTANT]
> **Lịch sử 0.1 — tài liệu có điều kiện.** Đây là roadmap cho các hạng mục **chưa được thiết kế chi tiết** vì phụ thuộc câu hỏi `Q1`–`Q11` chưa có câu trả lời. Mọi mục ghi "conditional" chỉ được chuyển thành DES khi điều kiện mở khóa tương ứng được đáp ứng và `CONF-S19-001` được ký. Không dùng tài liệu này để code.

> Implementation baseline: [IMP-S19-001](./07_IMPLEMENTATION_BASELINE-S19-001.md)
> Bản 1.0 chuyển theo owner direction 2026-12-06; các mục "điều kiện chuyển Accepted"/"gate" bên dưới giữ làm lịch sử 0.1; reviewer độc lập vẫn Pending.

> [!NOTE]
> Nhãn: **Đề xuất** = hướng kỹ thuật của Architect; **Chưa kiểm chứng** = cần đo/kiểm tra; **Quy định** = bất biến dự án; **Đã triển khai** = có tại baseline `e6be3e9d`.

## 1. Mục đích và cách đọc

Tài liệu chốt **thứ tự, phụ thuộc, điều kiện mở khóa và tiêu chí QA** cho Tranche 2–3, để PM lập kế hoạch và Chủ dự án biết mình đang quyết định điều gì. Tài liệu **không** thay thế `SOL/ADR/DES` chi tiết của từng workstream; mỗi workstream sẽ có tài liệu riêng khi mở.

## 2. Nguyên tắc roadmap

| Mã | Nguyên tắc | Hệ quả |
| :--- | :--- | :--- |
| R1 | **Không thiết kế chi tiết khi câu hỏi owner chưa trả lời** | Workstream giữ "conditional"; chỉ nêu hợp đồng biên và điều kiện |
| R2 | **Kế thừa Tranche 1** | Mọi workstream dùng tenant GUC/RLS, datasource routing và `ErrorCode` enum đã có; không tạo cơ chế song song |
| R3 | **Không phá contract đang chạy** | Gateway giữ `PluginDataServiceGrpc`; MFE giữ Light DOM; PDF giữ fallback main-thread |
| R4 | **Mỗi workstream có rollback/feature flag riêng** | Không gộp rollback toàn tranche |
| R5 | **QA Pass theo luồng nghiệp vụ, một TR canonical** | `TR-S19-001` là nơi duy nhất ghi kết quả; không tạo TR thứ hai |

## 3. Bảng tổng hợp workstream

| Mã | Workstream | Nhóm | FEAT | TASK/REFACTOR | Tranche | AC | Điều kiện mở khóa | Trạng thái |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| W1 | Plugin Data Gateway độc lập | G3 | FEAT-57 | TASK-561, TASK-562 | 2 | AC-S19-09..12 | Tranche 1 QA Pass; Q6; ADR/SOL Gateway review | Conditional |
| W2 | Transactional Outbox + Kafka retry/DLQ + cache invalidation | G4 | FEAT-58 | TASK-563, TASK-564, TASK-565 | 2 | AC-S19-13..16 | Tranche 1 QA Pass; Q7; W1 cho phần cache từ Gateway | Conditional |
| W3 | Chuẩn nội bộ: `#id`, Node, publish SDK | G6 | FEAT-62 | REFACTOR-3, TASK-569, TASK-570 | 2 | AC-S19-23..25 | Tranche 1 QA Pass; Q3, Q13; TASK-552 xử lý xong hoặc có kế hoạch gộp | Conditional |
| W4 | Database-per-Tenant cho tenant lớn | G2 | FEAT-56 | TASK-559, TASK-560 | 3 | AC-S19-08 | Tranche 2 QA Pass; Q2; W1 routing ổn định | Conditional |
| W5 | Shared MFE runtime + Open Shadow DOM | G5 | FEAT-59 | TASK-566, TASK-567 | 3 | AC-S19-17..19 | Tranche 2 QA Pass; Q1; route-change v2 (Tranche 1) ổn định | Conditional |
| W6 | PDF worker/WASM/server fallback | G7 | FEAT-63 | TASK-571, TASK-572 | 3 | AC-S19-26..28 | Tranche 2 QA Pass; Q8, Q9; TASK-477 xử lý xong | Conditional |
| W7 | Playwright dual-mode, smoke K8s/OCI, OpenTelemetry | G8 | FEAT-64 | TASK-573, TASK-574, TASK-575 | 3 | AC-S19-29..32 | Tranche 2 QA Pass; Q10, Q11; `#id` (W3) và hạ tầng sẵn sàng | Conditional |

## 4. W1 — Plugin Data Gateway độc lập

**Mục tiêu.** Tách luồng dữ liệu plugin khỏi process IAM/Platform để scale ngang và đặt SLO riêng, giữ nguyên contract `PluginDataServiceGrpc` và mọi kiểm soát tenant hiện có.

**Phạm vi (đề xuất, phụ thuộc Q6).**

- Tách `PluginDataGrpcService`, `PluginDataExecutor`, `PluginQueryCompiler`, `PluginDescriptorRegistry`, `PluginServiceIdentity` sang module/service riêng.
- Giữ nguyên: xác thực service token, tenant từ identity, chặn `tenant_id` client, idempotency, cross-plugin write deny, giới hạn row/timeout.
- Không đưa internal write proxy/fanout vào W1 nếu Q6 chọn phương án A.

**Kiến trúc định hướng.**

```mermaid
flowchart LR
    P["Plugin runtime"] -->|gRPC + service token| GW["Plugin Data Gateway (stateless, >=2 replica)"]
    GW -->|tenant GUC + search_path| PG[("PostgreSQL")]
    GW -.->|cache/session dùng chung| REDIS[("Redis")]
    CORE["Core IAM/Platform"] --> PG
```

- Gateway là stateless theo nghĩa không giữ state cục bộ ảnh hưởng correctness; cache/session dùng chung phải có tenant trong key.
- Scale bằng replica; readiness tách khỏi Core; lỗi Gateway không làm sập Core (degrade/circuit).
- Service identity dùng cùng cơ chế token hiện có; không hardcode URL; cấu hình qua `@ConfigProperty`.

**Phụ thuộc.** Tranche 1 QA Pass (RLS/GUC ổn định); W3 không bắt buộc nhưng `ErrorCode` enum giúp contract lỗi thống nhất.

**Điều kiện mở khóa.** Q6 trả lời (chỉ gRPC hay cả proxy/fanout); SLO mục tiêu; mô hình scale; review SOL/ADR riêng.

**AC liên quan.** AC-S19-09 (service riêng, ≥2 replica, cấu hình không hardcode); AC-S19-10 (service identity, từ chối `tenant_id` client, idempotency, 4 khuôn mẫu lỗi); AC-S19-11 (restart/scale không mất phiên, lỗi không sập Core); AC-S19-12 (tương thích gRPC trong cùng major, test 2 phiên bản).

**Rủi ro.** Phá contract plugin (R-S19-06); hai nơi chạy song song gây lệch hành vi; chi phí vận hành thêm một deployment.

**Quyết định owner cần có.** Q6; ai vận hành Gateway; ngưỡng SLO.

**Tiêu chí QA Pass.** Contract test 2 phiên bản; test cross-tenant/token hết hạn/quyền descriptor; dừng 1 replica khi có request và kiểm tra phục hồi; không có đường gọi REST chéo plugin.

## 5. W2 — Transactional Outbox, Kafka retry/DLQ, cache invalidation

**Mục tiêu.** Bảo đảm tác vụ phụ (mail/OTP/thông báo/cache) nhất quán với transaction DB và không mất sự kiện liên plugin.

**Phạm vi (đề xuất, phụ thuộc Q7).**

- Bảng outbox ghi cùng transaction nghiệp vụ; relay publish at-least-once; retry/backoff; DLT sau ngưỡng; consumer idempotent theo `event_id`/`idempotency_key`.
- Chuyển mail welcome/OTP ra sau commit; OTP Redis chỉ hiệu lực sau commit.
- Cache invalidation event có `tenant_id` + namespace/key; phát từ Gateway/plugin-sdk; plugin chỉ invalidate tenant mình.
- Đánh giá mở rộng event hub `V7.0.8` thành outbox thay vì thay thế, nếu đáp ứng thứ tự/idempotency.

**Kiến trúc định hướng.**

```mermaid
sequenceDiagram
    participant S as Service
    participant DB as PostgreSQL
    participant R as Outbox relay
    participant K as Kafka
    participant C as Consumer
    S->>DB: BEGIN; business row + outbox row; COMMIT
    R->>DB: poll outbox (status, created_at)
    R->>K: publish event_id
    K->>C: at-least-once
    C->>C: idempotent theo event_id
    R->>DB: mark published / retry / DLT
```

- Outbox và nghiệp vụ cùng transaction; không dual-write DB + Kafka.
- Kafka không có DLQ gốc: dùng retry topic/DLT ở tầng ứng dụng, có metric backlog và runbook.
- Cache key bắt buộc có `tenant_id`; event chỉ định namespace/key, không chứa dữ liệu nhạy cảm.

**Phụ thuộc.** Tranche 1 QA Pass; W1 nếu cache invalidation phát "từ Gateway".

**Điều kiện mở khóa.** Q7 trả lời (managed/self-hosted, retention, người vận hành); review SOL/ADR outbox; có môi trường Kafka thật để test (không mock).

**AC liên quan.** AC-S19-13 (outbox cùng transaction); AC-S19-14 (at-least-once, retry/DLT, idempotent, metric); AC-S19-15 (mail/OTP sau commit, mailer test tường minh); AC-S19-16 (cache invalidation có tenant, không xóa chéo).

**Rủi ro.** Trùng/sai thứ tự event; Kafka/DLQ vượt năng lực vận hành; outbox phình bảng; mail gửi trùng.

**Quyết định owner cần có.** Q7; ngưỡng retry/DLT; retention outbox; ai trực DLQ.

**Tiêu chí QA Pass.** Test rollback không có event/không gửi mail; commit có đúng một event; gửi trùng không tạo hiệu ứng hai lần; 2 tenant không xóa chéo cache; log/metric backlog/DLT.

## 6. W3 — Chuẩn nội bộ: `#id`, Node, publish SDK

**Mục tiêu.** Hoàn thiện API `#id` cho shared component, đồng bộ Node và phát hành `@open-erp/cli`/`@open-erp/ui-sdk` để dùng ngoài repo.

**Phạm vi (đề xuất, phụ thuộc Q3, Q13).**

- `REFACTOR-3`: bổ sung `buttonId`/`panelId`/`inputId`/`hostId` cho shared component còn thiếu; forward đúng một phần tử native; cấm input tên `id`. Kế thừa `TASK-552`, không tái sử dụng ID.
- `TASK-569`: một nguồn Node version (`.nvmrc`/`.node-version`, `engines`, CI), `npm ci` pass cho Web/Mobile/CLI.
- `TASK-570`: bỏ `private: true`, thêm `version`/`publishConfig`, publish lên private registry; tài liệu release.

**Kiến trúc định hướng.**

- Component dùng chung nhận `idPrefix`/id chuyên biệt; ID theo khuôn mẫu `<plugin|module>-<screen>-<element>[-<key>]`.
- `@open-erp/ui-sdk` đóng gói component/enum/model dùng chung; version theo semver; breaking change có changelog.
- Registry/credential lấy từ CI secret; không hardcode token.

**Phụ thuộc.** Tranche 1 QA Pass; `#id` ổn định để Playwright (W7) dùng lại.

**Điều kiện mở khóa.** Q3 (registry/quyền publish), Q13 (Node LTS); danh sách component ưu tiên được PM/QA chốt.

**AC liên quan.** AC-S19-23 (`#id` shared component, Desktop/Mobile); AC-S19-24 (Node đồng bộ, `.nvmrc`, `npm ci`); AC-S19-25 (publish/cài/chạy, `publishConfig`, CLI không `private`).

**Rủi ro.** Retrofit `#id` gây hồi quy (R-S19-14); nâng Node phá build (R-S19-13); lộ credential registry.

**Quyết định owner cần có.** Q3, Q13; ai bảo trì SDK; chính sách breaking change.

**Tiêu chí QA Pass.** QA chọn được `#id` trên Desktop/Mobile cho luồng AC; `npm ci` pass 3 nơi; cài package từ registry và chạy được; không còn `private: true` ở CLI.

## 7. W4 — Database-per-Tenant cho tenant lớn

**Mục tiêu.** Có đường mở rộng cho tenant vượt ngưỡng dùng chung mà không phá mô hình hiện tại.

**Phạm vi (đề xuất, phụ thuộc Q2).**

- Mô hình tier `SHARED`/`DEDICATED`; route datasource theo tier.
- Runbook provisioning/backup/restore/health/nâng cấp schema cho tenant `DEDICATED`.
- Tiêu chí chuyển tier định lượng (dung lượng, QPS, SLA, hợp đồng).
- Không chuyển mặc định; không áp dụng cho toàn bộ tenant.

**Kiến trúc định hướng.** `TenantDatasourceRouter` chọn datasource theo tier; tenant `DEDICATED` có database riêng, migration/backup riêng; tenant context vẫn bắt buộc dù database riêng (phòng lỗi cấu hình).

**Phụ thuộc.** Tranche 2 QA Pass; W1 routing ổn định; RLS/GUC Tranche 1.

**Điều kiện mở khóa.** Q2 trả lời ngưỡng/tier; hạ tầng backup/restore được duyệt.

**AC liên quan.** AC-S19-08.

**Rủi ro.** Chi phí vận hành tăng; migration nhiều DB; lệch schema giữa các tenant.

**Quyết định owner cần có.** Q2; ngân sách hạ tầng; ai vận hành tenant `DEDICATED`.

**Tiêu chí QA Pass.** Một tenant mẫu `DEDICATED` chạy đúng; backup/restore diễn tập; tiêu chí chuyển tier được ghi trong ADR.

## 8. W5 — Shared MFE runtime + Open Shadow DOM

**Mục tiêu.** Giảm bundle lặp và cô lập CSS giữa plugin/host.

**Phạm vi (đề xuất, phụ thuộc Q1).**

- Shared singleton Angular runtime theo major qua Module Federation `shared`; plugin khác major bị chặn có mã lỗi i18n.
- Mount Open Shadow DOM khi plugin khai báo `isolation=shadow`; theme qua CSS variables `--op-*`; slot/event bridge.
- Feature flag chuyển tiếp Light/Shadow; plugin cũ giữ Light DOM.

**Kiến trúc định hướng.** Host cung cấp shared scope; loader chọn Light/Shadow theo manifest; CSS plugin nạp vào shadow root thay vì `document.head`; event `composed: true` cho event cần nổi.

**Phụ thuộc.** Tranche 2 QA Pass; route-change v2 (Tranche 1) cho navigation trong shadow.

**Điều kiện mở khóa.** Q1 chấp nhận breaking change có lộ trình; rà soát danh sách plugin dùng WC/MF; visual regression.

**AC liên quan.** AC-S19-17 (shared singleton cùng major, chặn khác major); AC-S19-18 (Open Shadow DOM, CSS variables, bridge, Desktop/Mobile, 0 `console.error`); AC-S19-19 (Light DOM fallback, rollback).

**Rủi ro.** Shadow DOM phá plugin/theme/a11y (R-S19-10); thư viện bên thứ ba không hỗ trợ shadow.

**Quyết định owner cần có.** Q1; thời điểm bỏ flag Light DOM.

**Tiêu chí QA Pass.** Hai plugin cùng major chạy đồng thời không lặp runtime; CSS không rò; theme đổi runtime; Light DOM rollback không mất route/dữ liệu; Desktop/Mobile đạt tiêu chí UI.

## 9. W6 — PDF worker/WASM/server fallback

**Mục tiêu.** Mở được PDF mã hóa và tệp lớn mà không treo main thread.

**Phạm vi (đề xuất, phụ thuộc Q8, Q9).**

- Render PDF trong Web Worker + OffscreenCanvas; fallback main-thread khi không hỗ trợ.
- Giải mã PDF theo chính sách Q8; mật khẩu không lưu/log/telemetry.
- Ngưỡng tệp cấu hình thay hằng 25 MB; tiến trình/hủy; adapter WASM/server-side fallback.

**Phụ thuộc.** Tranche 2 QA Pass; `TASK-477` xử lý xong; quyết định license WASM nếu dùng.

**Điều kiện mở khóa.** Q8 (mật khẩu/upload/ngưỡng), Q9 (trình duyệt mục tiêu); review bảo mật.

**AC liên quan.** AC-S19-26 (worker/OffscreenCanvas/fallback); AC-S19-27 (mã hóa, sai mật khẩu i18n, không lưu/log); AC-S19-28 (ngưỡng cấu hình, tiến trình/hủy).

**Rủi ro.** Lộ mật khẩu qua log/telemetry (R-S19-09); WASM tăng dung lượng; Safari/Firefox khác biệt.

**Quyết định owner cần có.** Q8, Q9; chính sách upload tài liệu nhạy cảm.

**Tiêu chí QA Pass.** Tệp lớn không block UI; tệp mã hóa đúng/sai mật khẩu; không có mật khẩu trong log/telemetry; fallback trình duyệt không hỗ trợ; Desktop/Mobile.

## 10. W7 — Playwright dual-mode, smoke K8s/OCI, OpenTelemetry

**Mục tiêu.** Lấp khoảng trống hồi quy UI, kiểm chứng deploy thật và truy vết xuyên dịch vụ.

**Phạm vi (đề xuất, phụ thuộc Q10, Q11).**

- `TASK-573`: Playwright 2 project Desktop ≥1280px và Mobile 390x844px; selector `#id`; 0 `console.error`; ảnh nhúng `TR-S19-001`.
- `TASK-574`: CI build image → push/pull OCI registry thật → deploy K8s test → rollout/health; fail pipeline khi lỗi.
- `TASK-575`: OTel propagate HTTP/gRPC/Kafka; span có `tenant_id`, không PII; sampling cấu hình.
- `AC-S19-32`: rà soát `%test` (deployer/image-builder `noop`, mailer mock tường minh).

**Phụ thuộc.** Tranche 2 QA Pass; W3 `#id`; W1 (trace qua Gateway); W2 (trace qua Kafka).

**Điều kiện mở khóa.** Q10 (CI/K8s/registry), Q11 (OTel backend/sampling/PII); secret manager sẵn sàng.

**AC liên quan.** AC-S19-29..32.

**Rủi ro.** Credential CI lộ (R-S19-11); OTel tăng chi phí (R-S19-12); flaky test.

**Quyết định owner cần có.** Q10, Q11; ngân sách observability; ai trực pipeline.

**Tiêu chí QA Pass.** 2 project chạy theo luồng E2E; 0 `console.error`; smoke registry/K8s thật; trace liên dịch vụ có `tenant_id`, không PII; `%test` không gửi mail thật.

## 11. Thứ tự triển khai và gate

```mermaid
flowchart LR
    T1["Tranche 1: RLS/GUC, read-write, ListState, ErrorCode"] --> G1{"Tranche 1 QA Pass + Q4/Q5/Q12"}
    G1 --> W3["W3 #id/Node/SDK"]
    G1 --> W1["W1 Gateway"]
    W1 --> W2["W2 Outbox/Kafka/cache"]
    W1 --> W4["W4 Database-per-Tenant"]
    W3 --> W5["W5 Shadow DOM"]
    W1 --> W7["W7 Playwright/K8s/OTel"]
    W2 --> W7
    W5 --> W7
    W4 --> W7
```

| Thứ tự đề xuất | Workstream | Lý do |
| :--- | :--- | :--- |
| 1 | W3 (`#id`, Node, SDK) | Rẻ, mở khóa selector cho Playwright; không phụ thuộc hạ tầng |
| 2 | W1 (Gateway) | Giảm tải Core; là nền cho cache invalidation và DBT |
| 3 | W2 (Outbox/Kafka) | Cần Q7 và Kafka thật; phụ thuộc W1 cho cache event |
| 4 | W5 (Shadow DOM) | Cần route-change v2 ổn định; rủi ro breaking cao |
| 5 | W4 (Database-per-Tenant) | Cần ngưỡng Q2 và vận hành backup |
| 6 | W6 (PDF) | Độc lập, có thể chạy song song nếu Q8/Q9 có sớm |
| 7 | W7 (E2E/CI/OTel) | Phụ thuộc gần như tất cả; chạy cuối để phủ luồng đầy đủ |

W3, W6 có thể chạy song song với W1 nếu nhân lực cho phép. W2 và W4 không nên chạy song song vì cùng đụng routing/tenant datasource.

## 12. Tiêu chí QA Pass chung

| Mã | Tiêu chí | Cách kiểm |
| :--- | :--- | :--- |
| QP1 | Backend test trên PostgreSQL/Redis thật, không H2/mock DB | Kiểm cấu hình test + chạy suite |
| QP2 | Frontend không `.spec.ts`; E2E browser theo luồng | Kiểm repo + chạy Playwright |
| QP3 | Desktop ≥1280px và Mobile 390x844px; `overflow = 0`; touch ≥ 40px; 0 `console.error` | QA dual-mode, ảnh nhúng TR |
| QP4 | Một TR canonical `TR-S19-001`, tăng version, giữ lịch sử | Kiểm `08_testing/` |
| QP5 | Không rò tenant: test cross-tenant + thiếu GUC + connection reuse | Test tự động |
| QP6 | Rollback/feature flag có kiểm chứng | Runbook + test rollback |
| QP7 | Không log mật khẩu/token/PII | Log scan + review code |

## 13. Rollback và feature flag

| Workstream | Feature flag/rollback | Điều kiện rollback |
| :--- | :--- | :--- |
| W1 Gateway | Giữ deployment Core cũ trong cửa sổ chuyển tiếp; SDK cấu hình URL | Lỗi contract/tăng latency; rollback về Core |
| W2 Outbox | Tắt relay (flag), giữ ghi outbox; consumer dừng | Backlog/DLT vượt ngưỡng; rollback đọc outbox thủ công |
| W3 SDK | Publish version mới, giữ version cũ; `npm ci` pin | Lỗi cài/chạy; rollback version |
| W4 DBT | Tenant `DEDICATED` chuyển về `SHARED` theo runbook | Lỗi vận hành/backup; rollback có di trú dữ liệu |
| W5 Shadow DOM | `isolation=light` mặc định; flag theo plugin | Lỗi style/a11y; rollback Light DOM |
| W6 PDF | Fallback main-thread; cờ bật worker/WASM | Lỗi trình duyệt/hiệu năng; rollback render cũ |
| W7 E2E/OTel | Sampling = 0 để tắt; pipeline smoke tách job | Chi phí/flaky; tắt exporter |

## 14. Tác động tới Sprint 17/18

- Không thay đổi scope/AC của `CONF-S17-001` và `CONF-S18-001`.
- Khi Sprint 17/18 mở `05_solutions/`/`06_designs/`, thiết kế của họ **phải** tuân:
  - RLS/tenant GUC và `TenantBaseEntity` (nếu dùng schema chung) hoặc schema riêng plugin như hiện tại;
  - datasource routing read/write và PgBouncer transaction pooling;
  - `ErrorCode` enum và 4 khuôn mẫu response;
  - outbox/cache invalidation khi W2 hoàn tất;
  - route-change v2 và stable ID khi W5/W3 hoàn tất.
- Nếu Sprint 17/18 cần contract khác, phải mở gate riêng; Architect cập nhật sau khi Sprint 19 có kết quả, không trộn vào Sprint 19.

## 15. Rủi ro roadmap

| Mã | Rủi ro | Giảm thiểu |
| :--- | :--- | :--- |
| RR1 | Q1–Q11 trả lời muộn làm trượt Tranche 2/3 | Ưu tiên W3/W6 độc lập; gate rõ; PM theo dõi |
| RR2 | W1/W2 chạy song song gây lệch tenant context | Bắt buộc dùng chung lớp GUC/RLS; review contract trước |
| RR3 | W3 retrofit `#id` gây hồi quy | Danh sách ưu tiên, làm tăng dần, QA theo luồng |
| RR4 | W5 breaking change | Feature flag, visual regression, rollback |
| RR5 | W7 phụ thuộc hạ tầng chưa có | Q10/Q11 sớm; smoke tối thiểu trước |

## 16. Lịch sử

| Phiên bản | Ngày | Thay đổi | Người review/phê duyệt và nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-06 | Khởi tạo roadmap 7 workstream, thứ tự, gate, QA Pass, rollback và tác động Sprint 17/18 | `sdlc-architect` soạn từ SOL-S19-001/ANL/CONF; chưa review độc lập; gate Pending |
| 1.0 | 2026-12-06 | Chuyển sang Implementation Baseline (Self-reviewed) theo owner direction 2026-12-06; tham chiếu IMP-S19-001; reviewer độc lập/QA vẫn Pending | `sdlc-architect` self-review; không phải chữ ký khách hàng |
