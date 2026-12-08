# TASK-592 — Build guard plugin JAR, config namespacing và version pin bundle (D-02, D-05)

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | TASK-592 / Task / Sprint 20 |
| Severity / trạng thái | High / **In Progress — QA Fail 1.1** (QA retest TR-S20-001 1.1) |
| Owner/agent / reviewer | `sdlc-developer` / `sdlc-architect` + QA |
| Cập nhật / input version | 2026-12-07 / `ADR-S20-002` 1.0/1.1 D-02, D-05; `DES-ARCH-S20-002` 1.0/1.1 |
| depends_on / blocks / parent | `TASK-590` / QA bundle / [FEAT-68](./FEAT-68_inprocess_plugin_runtime_onprem.md) |
| Write scope / baseline | `scripts/onprem/**`, `plugins/*/pom.xml`, `plugins/*/src/main/resources/**`, `deployments/onprem/**`; baseline `develop` `8281238e` + working tree |

## 1. Mục tiêu và scope

Thêm build guard chống rò cấu hình từ plugin JAR và cơ chế version pin/checksum cho bundle. Cụ thể: JAR library không chứa `application.properties`/`META-INF/microprofile-config.properties`; config plugin chỉ dưới prefix `<pluginKey>.*`/`openerp.plugin.<pluginKey>.*`; cấm key `quarkus.*` và key dùng chung; `scripts/onprem/check-plugin-jar.mjs` fail build khi vi phạm; `onprem-bundle.json` có sha256 manifest/jar/migrations.

## 2. Các thao tác

- [ ] `check-plugin-jar.mjs` kiểm entry cấm + key cấm; exit code + thông báo rõ.
- [ ] Sửa packaging plugin: classifier `lib`, loại config root; chuyển default sang `META-INF/openerp/plugin-config/<key>.properties`; attendance bỏ `quarkus.rest.path`, khai báo `@Path` tường minh.
- [ ] Bundle manifest pin key/version/jar_sha256/manifest_sha256/migrations_sha256; seeder verify.
- [ ] Thêm script vào pipeline build on-prem; không phá build `SAAS`.
- [ ] Ghi lệnh kiểm negative (chèn key cấm → fail).

## 3. Tiêu chí và kiểm chứng

- [ ] Boot 6/9 plugin không bị prefix toàn cục; `/api/v1/catalog/types` và `/api/v1/attendance/...` đúng.
- [ ] Không `quarkus.*` trong JAR plugin; checksum sai → `PLUGIN_MANIFEST_CHECKSUM_MISMATCH`.
- [ ] `node scripts/onprem/check-plugin-jar.mjs` Pass trên 9 plugin; negative case Fail.
- [ ] Reviewer xác nhận.

| Kiểm tra / baseline / môi trường | Kết quả | Evidence |
| :--- | :--- | :--- |
| Guard 9 plugin (positive) | **PASS**: `node scripts/onprem/check-plugin-jar.mjs plugins/*/target/*-lib.jar` → OK 10 JAR (9 plugin + SDK) | `logs/sprint20-onprem/guard-evidence.txt` |
| Guard negative (chèn `application.properties` + `quarkus.*` + `plugin.key`) | **PASS**: guard exit 1, liệt kê 4 vi phạm | `logs/sprint20-onprem/guard-evidence.txt`, `scripts/onprem/check-plugin-jar-negative.mjs` |
| `lib` classifier không chứa config toàn cục | **PASS**: Core lib không có `application.properties`/`privateKey.pem`/`publicKey.pem`; 9 plugin lib guard OK | `logs/sprint20-onprem/guard-evidence.txt` |
| Attendance bỏ `quarkus.rest.path`, `@Path` tường minh | **PASS (build)**: 14 resource class nhận `@Path("/api/v1/attendance...")`; `quarkus.rest.path` removed; plugin build EXIT 0 | `plugins/attendance/src/main/java/.../resource/*.java`, `plugins/attendance/src/main/resources/application.properties` |
| Config namespaced `<pluginKey>.*` | **PASS (tạo + guard)**: 9 file `META-INF/openerp/plugin-config/<key>.properties`; guard chỉ cho key namespaced; distribution là nguồn runtime duy nhất | `plugins/*/src/main/resources/META-INF/openerp/plugin-config/` |
| `onprem-bundle.json` pin sha256 | **PASS**: 9 plugin `jar_sha256`, `manifest_sha256`, `migrations_sha256` | `logs/sprint20-onprem/onprem-bundle.json` |
| Seeder verify checksum fail-closed | **PASS**: manifest sha256 sai → startup exit 1 `PLUGIN_MANIFEST_CHECKSUM_MISMATCH` | `logs/sprint20-onprem/seeder-checksum-negative.log` |
| Boot `/api/v1/catalog/types` + attendance path | **PASS (catalog)**: 200; attendance endpoint chưa smoke | `logs/sprint20-onprem/gate-evidence.txt` |

**Ghi chú:** Build guard dùng ZIP reader nội bộ (không thêm dependency). `onprem-bundle.json` generated bởi `scripts/onprem/build-backend-bundle.mjs`; `manifest_path` không chứa đường dẫn tuyệt đối của máy build (dùng `OPENERP_PLUGIN_MANIFESTS_DIR`). Không sửa `SAAS` build ngoài việc thêm classifier `lib` và `@Blocking` cho resource (cần QA regression).

## 4. Bàn giao và lịch sử

Script, diff pom/config, log positive/negative. Không commit.

| Phiên bản | Ngày | Thay đổi | Người cập nhật |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | Tạo item từ FEAT-68/G4 và D-02, D-05 | PM |

## QA

- `TR-S20-001` **1.1** (2026-12-08): **FAIL** — QA sign-off withheld. guard/secrets Pass; bundle plugin E2E Fail. Chi tiết tại `08_testing/02_TR-S20-001_sprint_20_qa.md`.
