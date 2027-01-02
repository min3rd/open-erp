# Deployment Guide — Plugin `office-webapp` (Sprint 12)

| Trường | Giá trị |
| :--- | :--- |
| Mã tài liệu | DEP-S12-001 |
| Phạm vi | Backend Quarkus plugin, Web bundle, Mobile Ionic, lưu trữ tài liệu ERP |
| Phiên bản / ngày | 1.1 / 2027-01-02 |
| Liên quan | [UG-S12-001](../06_user_guides/sprint_12_office_webapp_user_guide.md), [REV-S12-001](../sprints/sprint_12_office_webapp/09_review/01_REV-S12-001_sprint_12_dod_review.md) |

> **Cập nhật Sprint 22 (2026-12-17 — Modular Monolith SME, ADR-S22-001 1.0):** `office-webapp` là module in-process `ModuleKey=office-webapp`, 3 bảng trong schema thống nhất `public` + `tenant_id` + RLS fail-closed (V12.9.0 + V12.11.0), PU `pu-office-webapp` trỏ `<default>` + GUC/role transaction-local, API trực tiếp `/api/v1/office/documents/**`, UI một web dist tại `/modules/office-webapp/main.js` (desktop + mobile). Không còn `plugin.key`, `plugin.scope`, `plugin.data.gateway-url`, `service-token`, mTLS/gRPC, plugin container, Plugin Manager hay schema `tenant_<id8>_office_webapp`; mở tệp từ module khác đi qua `@shared/module-host` (`ModuleHostService.screens()`, `MODULE_SCREEN_DISABLED`), không gọi chéo REST từ browser. Lưu tệp mặc định local (`office.document.storage-dir` hoặc volume backend); MinIO/S3 là extras tùy chọn (`docker-compose.extras.yml`). Build: `npm run web:build` + backend một artifact (`mvn -f plugins/pom.xml -pl office-webapp -am -DskipTests package` rồi backend/mobile nếu cần). Backup/restore/doctor: `npm run sme:backup`/`sme:restore`/`sme:doctor`. Dữ liệu legacy chuyển bằng `npm run sme:migrate-legacy`. Xem [SYSTEM_BLUEPRINT.md](../system/architecture/SYSTEM_BLUEPRINT.md) 2.0, [DES-ARCH-S22-001](../sprints/sprint_22_modular_monolith/06_designs/architecture/01_DES-ARCH-S22-001_modular_monolith_runtime.md), [DES-API-S22-001](../sprints/sprint_22_modular_monolith/06_designs/api/01_DES-API-S22-001_module_registry_and_module_api_contract.md). Các mục dưới đây giữ nội dung Sprint 12 làm lịch sử; code chuyển đổi Sprint 22 đã QA Pass/kiểm chứng thật tại `TR-S22-001` 1.3 (PM DoD `REV-S22-001` 1.1 PASS — đủ điều kiện đóng Sprint; nghiệm thu người dùng Pending).

---

---

## 1. Thành phần bàn giao

| Thành phần | Vị trí | Ghi chú |
| :--- | :--- | :--- |
| Backend plugin | `plugins/office-webapp` | Quarkus, package `com.vn9melody.openerp.plugins.office` |
| Web bundle | `plugins/office-webapp/src/main/resources/META-INF/resources` | Sinh bởi `npm run office:ui:build` |
| Mobile app | `src/frontend/mobile` | Route `/office/viewer`, dùng chung core qua alias `@plugins/office-webapp/*` |
| Migration | `plugins/office-webapp/migrations/V1.0.*` | `office_documents`, versions, permissions, indexes |

Build:

```bash
npm run office:ui:build
npm run mobile:build
npm run office:server:build
npm run office:server:test
```

`office:server:test` chạy trên **PostgreSQL thật** (và MinIO khi bật profile storage). Không dùng H2.

---

## 2. Cấu hình Backend

Các biến trong `plugins/office-webapp/src/main/resources/application.properties`:

| Thuộc tính | Mặc định | Ý nghĩa |
| :--- | :--- | :--- |
| `quarkus.http.limits.max-body-size` | `26M` | Giới hạn upload (khớp giới hạn tệp 25 MB) |
| `plugin.key` | `office-webapp` | Khóa plugin |
| `plugin.scope` | `tenant` | Plugin chạy theo tenant |
| `plugin.data.gateway-url` | rỗng | URL Plugin Data Gateway của Core |
| `plugin.data.service-token` | rỗng | Service token gọi gateway |
| `plugin.data.tls-ca/cert/key` | rỗng | mTLS tới gateway (nếu bật) |
| `plugin.data.deadline-ms` | `15000` | Timeout gọi gateway |

Lưu trữ tệp (`OfficeBlobStore`):

| Thuộc tính | Mặc định | Ý nghĩa |
| :--- | :--- | :--- |
| `office.document.storage-dir` | rỗng | Thư mục lưu cục bộ (dev) |
| `office.document.minio-endpoint` | rỗng | Endpoint MinIO/S3 |
| `office.document.minio-access-key` | rỗng | Access key |
| `office.document.minio-secret-key` | rỗng | Secret key |
| `office.document.minio-bucket` | `tenant-files` | Bucket |
| `office.document.minio-region` | `us-east-1` | Region |

Nếu `storage-dir` và MinIO đều rỗng, cấu hình không hợp lệ cho môi trường thật; chỉ dùng cho test đơn vị.

---

## 3. Migration & dữ liệu

1. Backup schema/tenant trước khi nâng cấp.
2. Chạy migration theo thứ tự `V1.0.0` → `V1.0.3`.
3. Kiểm tra:
   - Bảng `office_documents`, `office_document_versions`, `office_document_permissions`.
   - Mọi bản ghi có `tenant_id` và index theo tenant.
4. Không xóa cột/bảng khi rollback; chỉ rollback phiên bản plugin và khôi phục backup nếu migration lỗi.

Cài/gỡ plugin phải qua Plugin Manager của Core, không sửa CSDL trực tiếp.

---

## 4. Triển khai Web/Mobile

- Web: build plugin bundle rồi đóng gói cùng frontend Web. Đảm bảo `index.html` và assets nằm trong `META-INF/resources`.
- Mobile: build Ionic; route `/office/viewer` lazy-load. Không copy parser vào mobile — dùng alias `@plugins/office-webapp/office/*`.
- CDN/Reverse proxy: cho phép `Range` request cho tệp tĩnh; PDF được xử lý client-side nên không cần endpoint render PDF.

## 4.1. Mở tệp từ hệ thống trong tab mới

- File Hub: `/settings/apps/office-webapp?drawer=erp` (deep-link giữ sau F5).
- Tab mới: `/settings/apps/office-webapp?docId=<id>&version=<n>`.
- Tệp từ plugin khác: `?fileUrl=<same-origin-url>&fileName=<name>`; chỉ chấp nhận cùng origin, tối đa 25 MB.
- Không cần cấu hình thêm; route do `ui-manifest` của plugin active cung cấp.
- Nút “Mở bằng Office” trong Employee chỉ hiện khi plugin Office active và user có `office:document:read`.

---

## 5. Kiểm tra sau triển khai

| Bước | Lệnh / thao tác | Kỳ vọng |
| :--- | :--- | :--- |
| 1 | `curl /q/health` | `UP` |
| 2 | Mở plugin trong Web | Màn hình bắt đầu hiển thị 4 định dạng |
| 3 | Mở `sample.pdf` | Canvas hiển thị trang 1, không lỗi console |
| 4 | Tìm `Page` | 2 kết quả, nhảy trang đúng |
| 5 | Mobile 390×844 | `scrollWidth <= innerWidth`, touch ≥ 40 px |
| 6 | Lưu ERP | Tạo version mới, tải lại đúng bytes |

Script QA tự động:

```bash
node plugins/office-webapp/web/scripts/qa-pdf-viewer.mjs
```

Báo cáo: `docs/sprints/sprint_12_office_webapp/08_testing/evidence/task-477-pdf-qa.json`.

---

## 6. Rollback

1. Dừng plugin qua Plugin Manager (không xóa dữ liệu tenant).
2. Khôi phục phiên bản JAR/bundle trước đó.
3. Nếu migration đã chạy và cần lùi schema: khôi phục backup PostgreSQL đã tạo ở bước 3; không chạy `DROP` thủ công.
4. Xác nhận `/q/health` và mở lại một tệp Office/PDF để kiểm tra.

---

## 7. Giới hạn & lưu ý

- Giới hạn tệp 25 MB (gateway 26 MB).
- PDF mã hóa bị từ chối; không hỗ trợ OCR.
- PowerPoint (`.pptx`, `.ppt` chỉ đọc, chặn macro `.pptm/.potm/.ppsm`) đã hoàn tất trong Sprint 12 mở lại (`2027-01-02`, [TR-S12-017](../sprints/sprint_12_office_webapp/08_testing/01_TR-S12-017_full_sprint_12_consolidated_qa.md) 3.0).
- Không bật Kafka/MongoDB/MinIO nếu chỉ chạy QA cục bộ.

---

## 8. Sử dụng như thư viện độc lập (`open-office-webapp@1.1.0`)

Mã nguồn độc lập (0 phụ thuộc `@shared/*` hoặc host ERP) được xuất bản tại [`https://github.com/min3rd/open-office-webapp.git`](https://github.com/min3rd/open-office-webapp.git) (nhánh `main`, commit `074292a`).

```bash
# Cài trực tiếp từ GitHub hoặc tarball đóng gói bằng npm run pack:test
npm install git+https://github.com/min3rd/open-office-webapp.git#074292a
# Hoặc kiểm tra/build local:
npm run generate:i18n
npm run typecheck
npm run build
npm test
npm run test:part-coverage
npm run test:entry
npm run pack:test
```

Gói phát hành gồm 13 artifact trong `dist/` (bao gồm `pdf.worker.js`, `ppt-stage.component.js`, `ppt-panels.component.js`, CSS, từ điển `vi/en` 1795 khóa) và có thể nhúng trực tiếp vào ứng dụng Angular/web client độc lập.
