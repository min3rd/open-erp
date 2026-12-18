# [BUG-711] Backend container SME thiếu thư mục lưu trữ ghi được cho document-template/form (`DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` chưa set, default `data/...` dưới `/app` root-owned) → render 500 `DOCTPL_STORAGE_FAILED`

| Trường | Giá trị |
| :--- | :--- |
| ID / loại / sprint | BUG-711 / Bug / Sprint 22 — `sprint_22_modular_monolith` |
| Severity / trạng thái | **High** / **Verified/Done** — QA retest TR-S22-001 1.3 (2026-12-18): trên container compose thật, render 201 kèm snapshotId → download-url 200 → signed download 200 (2.495 byte, header an toàn); file ghi dưới volume `/var/lib/openerp/object-storage/doctpl/...`; `form-files` ghi được uid 10001 |
| Reporter / owner đề xuất | `sdlc-qa` (TR-S22-001 1.2, seed G-03 trên backend container thật từ image SME) / `sdlc-developer` — `docker-compose.yml` (backend env/volume) + `deployments/docker/Dockerfile.backend` + `src/backend/src/main/resources/application.properties` (`doctpl.files.storage-dir`, `form.files.storage-dir`) |
| AC / dependency | AC-S22-06 (document-template: template/render/email/batch; form public submit/file), AC-S22-07 (hạ tầng container SME chạy được luồng chính); [CONF-S22-001](../04_confirmation/01_CONF-S22-001_sprint_22_scope_and_ac.md); [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.2 §12; [TR-S22-001](../08_testing/02_TR-S22-001_modular_monolith_acceptance.md) 1.1 §11 (F-11 Pass trên host jar) |
| Component / write scope đề xuất | `docker-compose.yml` service `backend` + `application.properties` storage dir mặc định cho profile `prod` + Dockerfile.backend nếu tạo sẵn thư mục; QA chỉ đọc, không sửa code/config |
| Baseline | Branch `feat/sprint-13-plugin-inventory`, HEAD `453e9017` + working tree Sprint 13 + Sprint 22 W1–W10 + fix round 1/2 (uncommitted; QA không commit/push) |
| Môi trường | Windows 10 Pro, Docker Desktop; container `openerp-qa-backend-s22` chạy đúng image `openerp/openerp-backend:sme-local` (build từ working tree, user `openerp` uid 10001) + env compose SME (cộng override read datasource của QA harness); PostgreSQL 16 `openerp-postgres-primary` DB `openerp`, Redis `openerp-redis`; web nginx QA `:8080`; API seed qua HTTP chính thức |

## 1. Hiện tượng và bằng chứng

Trong lúc seed dữ liệu nghiệp vụ qua API chính thức trên container backend thật (image SME), bước render document-template fail:

1. Template `QA_S22_TEMPLATE` tạo/đọc thành công (version PUBLISHED). Gọi `POST /api/v1/doctpl/outputs/render` (với Bearer token `TENANT_ADMIN`) trả **HTTP 500**, body `{"success":false,"code":"DOCTPL_STORAGE_FAILED",...}`; không có output/sha256; bước signed download (G-04) phải bỏ qua vì render fail.
2. Kiểm tra trong container `openerp-qa-backend-s22` (sanitized):
   - `uid=10001(openerp) gid=10001(openerp) groups=10001(openerp)`;
   - `ls: cannot access '/app/data': No such file or directory`; `/app` thuộc `root:root` quyền `drwxr-xr-x`;
   - tồn tại `/var/lib/openerp/object-storage` thuộc `openerp:openerp` (volume `openerp-storage` được mount);
   - **`DOCTPL_STORAGE_DIR=<unset>`**, **`FORM_FILES_STORAGE_DIR=<unset>`**.
3. Đối chiếu cấu hình (chỉ đọc):
   - `application.properties`: `form.files.storage-dir=${FORM_FILES_STORAGE_DIR:data/form-files}`, `doctpl.files.storage-dir=${DOCTPL_STORAGE_DIR:data/document-template-files}` (đường dẫn tương đối → resolve dưới working dir `/app`);
   - `docker-compose.yml` chỉ set `OPENERP_STORAGE_PROVIDER=local`, `OPENERP_STORAGE_LOCAL_DIR=/var/lib/openerp/object-storage` và mount `openerp-storage:/var/lib/openerp/object-storage`; không set `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR`.
4. Trên host jar (TR 1.1) các đường dẫn `data/...` tương đối nằm trong thư mục repo ghi được nên render/signed download Pass; trong container SME user uid 10001 không tạo/ghi được `/app/data` → `DOCTPL_STORAGE_FAILED`. Cấu hình `form.files.storage-dir` có cùng dạng tương đối nên nhiều khả năng cũng fail khi upload file form (chưa có bước test upload file form trong vòng này — cần rà soát cùng lúc).

Bằng chứng: [qa-s22-retest2-seed.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-seed.log) (bước `G-03` Fail: 500 `DOCTPL_STORAGE_FAILED`; `G-06` info) · [qa-s22-retest2-storage-fail-evidence.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-storage-fail-evidence.log) (uid, `/app` root-owned, `/app/data` không tồn tại, env unset) · [qa-s22-retest2-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-db-readonly-snapshot.log).

## 2. Các bước tái hiện

1. Chạy backend bằng image `openerp/openerp-backend:sme-local` với env/volume như `docker-compose.yml` (user `openerp` uid 10001; chỉ mount `openerp-storage` tại `/var/lib/openerp/object-storage`; không set `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR`).
2. First-run tạo tenant/admin (hoặc dùng DB đã first-run), tạo template document-template + version PUBLISHED qua API chính thức.
3. Gọi `POST /api/v1/doctpl/outputs/render` với template/version và dữ liệu hợp lệ → nhận HTTP 500 `DOCTPL_STORAGE_FAILED`.
4. Kiểm tra `docker exec <container> sh -c 'id; ls -ld /app /app/data /var/lib/openerp/object-storage; env | grep -E "DOCTPL_STORAGE_DIR|FORM_FILES_STORAGE_DIR"'` → `/app/data` không có, 2 biến unset.
5. (Rà soát bổ sung) kiểm tra endpoint upload file form cùng điều kiện để xác nhận `FORM_FILES_STORAGE_DIR` cũng bị.

## 3. Expected / Actual

- **Expected:** Trong container SME, các thư mục lưu trữ của document-template và form files nằm trên volume ghi được (ví dụ dưới `/var/lib/openerp/object-storage/...` hoặc thư mục thuộc user `openerp` được tạo/mount sẵn); `POST /api/v1/doctpl/outputs/render` trả 200 kèm output/signed download; upload file form hoạt động; không lỗi 500 do quyền ghi.
- **Actual:** `POST /api/v1/doctpl/outputs/render` trả 500 `DOCTPL_STORAGE_FAILED`; `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` chưa được cấu hình, default `data/...` dưới `/app` (root-owned, không tồn tại) không ghi được bởi uid 10001; signed download/output không chạy được trong container.

## 4. Hệ quả và hướng xử lý đề xuất

- **Hệ quả:** luồng nghiệp vụ document-template render/signed download (và có thể form file upload) hỏng khi triển khai bằng container SME thật, dù Pass khi chạy host jar — vi phạm AC-S22-06/AC-S22-07; F-11/TC-S015 chuyển Fail trong TR 1.2. Không liên quan fix BUG-704/705/706/707.
- **Đề xuất:** set `DOCTPL_STORAGE_DIR` và `FORM_FILES_STORAGE_DIR` trong `docker-compose.yml` service `backend` trỏ tới thư mục con ghi được dưới volume `openerp-storage` (ví dụ `/var/lib/openerp/object-storage/doctpl` và `/var/lib/openerp/object-storage/form-files`) và đảm bảo app tự `mkdirs()` hoặc entrypoint/Dockerfile tạo sẵn thuộc `openerp:openerp`; hoặc đổi default trong `application.properties` sang `${OPENERP_STORAGE_LOCAL_DIR}/...`/`/var/lib/openerp/...` cho profile `prod`; rà soát thêm `employee.document.storage-dir` (đang mặc định rỗng) và các storage dir khác. Kiểm chứng trong container: render 200 + signed download + upload file form trên volume bền.
- **QA/PM gate:** QA không sửa compose/config/code; chuyển PM giao `sdlc-developer`; retest 1.3 chạy lại G-03/G-04 trên container image mới (sau khi sửa BUG-708/709/710 để chạy stack thật).

## 5. Fix vòng 3 (2026-12-18)

> Trạng thái fix: **Resolved** — Developer đã sửa và kiểm chứng thật trên backend container mới (uid 10001) + gọi API render/signed download thật; chờ QA retest TR-S22-001 1.3 xác nhận Verified/Done. Bug chưa được đánh Verified/Closed.

- **Nguyên nhân gốc:** Trong container backend user `openerp` uid 10001 nhưng `/app` thuộc `root:root`; `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` không được set nên rơi về default tương đối `data/document-template-files`/`data/form-files` dưới `/app` → `BlobStore.store` không tạo/ghi được → `DOCTPL_STORAGE_FAILED`; `FormFileService` cùng dạng đường dẫn. Volume `openerp-storage` đã mount tại `/var/lib/openerp/object-storage` thuộc `openerp:openerp`.
- **File sửa:**
  - `docker-compose.yml` service `backend`: thêm `DOCTPL_STORAGE_DIR: /var/lib/openerp/object-storage/doctpl` và `FORM_FILES_STORAGE_DIR: /var/lib/openerp/object-storage/form-files` (cùng volume `openerp-storage`); `deployments/docker/docker-compose.prod.yml` chỉ override image nên kế thừa env này.
  - `deployments/docker/Dockerfile.backend`: tạo sẵn `/var/lib/openerp/object-storage/doctpl` và `/var/lib/openerp/object-storage/form-files` (cùng `/var/lib/openerp/object-storage`) và `chown -R openerp:openerp /var/lib/openerp` để volume mới có đúng owner; code `BlobStore` và `FormFileService` đã có `Files.createDirectories` nên volume cũ vẫn tự tạo thư mục con.
  - Rà storage dir khác: `employee.document.storage-dir` mặc định rỗng → `EmployeeService.documentStorageBase()` fallback `java.io.tmpdir/open-erp-employee-documents` (ghi được); `office.document.storage-dir` không có default/blank → `OfficeBlobStore` fallback `java.io.tmpdir/open-erp-office`; `LocalObjectStorage` dùng `OPENERP_STORAGE_LOCAL_DIR=/var/lib/openerp/object-storage` đã cấu hình. Không đổi API/DB/migration.
- **Kiểm chứng thật:**
  - Build lại backend image từ source (exit 0). Chạy container trên cụm tạm cô lập (Postgres 16 sạch init 01–04 + Redis + volume storage tạm): `docker exec` xác nhận `uid=10001(openerp)`, env có `DOCTPL_STORAGE_DIR=/var/lib/openerp/object-storage/doctpl`, `FORM_FILES_STORAGE_DIR=/var/lib/openerp/object-storage/form-files`, hai thư mục thuộc `openerp:openerp`, ghi thử file vào cả hai thành công (log `.tmp/s22-fix3/bug711-storage-check.txt`).
  - Gọi thật luồng doctpl qua HTTP trên stack container tạm: first-run → login tenant admin → tạo template → relax SoD → submit/approve version (`PUBLISHED`) → `POST /api/v1/doctpl/outputs/render` trả **201 `DOCTPL_OUTPUT_RENDERED`** kèm `snapshotId`, `sha256`, signed URL; blob HTML được ghi vào volume tại `/var/lib/openerp/object-storage/doctpl/<tenantId>/document-template/<uuid>.html`; `POST /api/v1/doctpl/outputs/{snapshotId}/download-url` → 200 `DOCTPL_SIGNED_URL_ISSUED`; `GET` signed URL → **200, 2508 bytes**, `Content-Type: application/octet-stream`, `Cache-Control: private, no-store`, `X-Content-Type-Options: nosniff`; SoD được trả về `ENFORCED`. Log: `.tmp/s22-fix3/doctpl-e2e.log`, `.tmp/s22-fix3/evidence-container-check.log`.
- **Chưa chạy / giới hạn:** Chưa gọi thật endpoint upload file form (đã xác nhận thư mục `form-files` ghi được bởi uid 10001 và `FormFileService.store` dùng `Files.createDirectories` cùng cấu hình); các luồng doctpl email/batch/PDF không chạy lại trong vòng 3. QA retest G-03/G-04 + upload form trên `sme:up` container thật ở 1.3.

## 6. QA retest TR-S22-001 1.3 (2026-12-18) — Pass / Verified/Done

**Baseline retest:** container `openerp-backend` thật từ `npm run sme:up` (uid 10001, env/volume compose, image `openerp/openerp-backend:sme-local`); tenant `qa-s22-demo` tạo bằng first-run; template `QA_S22_TEMPLATE` + version PUBLISHED seed qua API chính thức (`scripts/qa/s22-retest3-seed.mjs`, SoD relax→restore `ENFORCED`); log sanitized tại `../08_testing/evidence/s22-qa-2026-12-18-r3/`.

- **Cấu hình/thư mục trong container (`docker exec openerp-backend`):** `uid=10001(openerp)`; env có `DOCTPL_STORAGE_DIR=/var/lib/openerp/object-storage/doctpl`, `FORM_FILES_STORAGE_DIR=/var/lib/openerp/object-storage/form-files`, `OPENERP_STORAGE_PROVIDER=local`, `OPENERP_STORAGE_LOCAL_DIR=/var/lib/openerp/object-storage`; cả hai thư mục `doctpl`/`form-files` tồn tại thuộc `openerp:openerp`; ghi thử file vào cả hai thư mục thành công (`doctpl_write_ok`, `formfiles_write_ok`).
- **Render (G-03, `POST /api/v1/doctpl/outputs/render`):** **HTTP 201** `DOCTPL_OUTPUT_RENDERED` kèm `snapshotId=1217f67b-0c08-4ac7-8243-34ef9981da10`, format `HTML`, sha256 prefix `09ea8eb60f1c`, signed URL; blob HTML được ghi vào volume tại `/var/lib/openerp/object-storage/doctpl/28482da4-16b0-4c2f-8f3f-f0f2cc9a8c78/document-template/b0d10dec-5f26-4c86-a5bf-067e8982771f.html` (2.495 byte).
- **Signed download (G-04):** `POST /api/v1/doctpl/outputs/{snapshotId}/download-url` → **200** `DOCTPL_SIGNED_URL_ISSUED` (`expiresInSeconds=300`); `GET` signed URL → **200**, **2.495 byte**, `Content-Type: application/octet-stream`, `Cache-Control: private, no-store`, `X-Content-Type-Options: nosniff`.
- **Public verify (G-05):** token sai `dtv1.invalid.signature` → 404 `DOCTPL_QR_TOKEN_INVALID` (endpoint wired).
- **Upload file form:** chưa gọi endpoint upload (giữ ghi nhận như developer: thư mục `form-files` đã xác nhận ghi được bởi uid 10001 + xác nhận qua env); không chặn kết luận bug này.
- **Kết luận:** lỗi 500 `DOCTPL_STORAGE_FAILED` trong container SME đã hết; render + signed download hoạt động thật trên container compose — **Verified/Done** (QA chuyển trạng thái; PM quyết định đóng item).
- **Bằng chứng:** [qa-s22-retest3-seed.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-s22-retest3-seed.log) (G-03/G-04) · [qa-r3-doctpl-download-url.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-doctpl-download-url.log) · [qa-r3-fresh-db-and-containers.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-fresh-db-and-containers.log) · [qa-r3-db-readonly-snapshot.log](../08_testing/evidence/s22-qa-2026-12-18-r3/qa-r3-db-readonly-snapshot.log) (`doctpl_output_snapshots=1`).

## 7. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-18 | QA tạo bug từ Phase B retest TR-S22-001 1.2: `POST /api/v1/doctpl/outputs/render` trên backend container SME trả 500 `DOCTPL_STORAGE_FAILED` do storage dir mặc định không ghi được; trạng thái Open, severity High | QA retest 2026-12-18; evidence `../08_testing/evidence/s22-qa-2026-12-18/qa-s22-retest2-seed.log`, `qa-s22-retest2-storage-fail-evidence.log` |
| 0.2 | 2026-12-18 | Developer fix vòng 3: set `DOCTPL_STORAGE_DIR`/`FORM_FILES_STORAGE_DIR` dưới volume `openerp-storage` trong compose + tạo sẵn thư mục trong `Dockerfile.backend`; container uid 10001 ghi được cả hai thư mục; render 201 + signed download 200 (2508 bytes) thật trên container, blob lưu trên volume; chuyển trạng thái **Resolved** (chờ QA retest 1.3) | Developer fix vòng 3 — xem mục 5; log `.tmp/s22-fix3/bug711-storage-check.txt`, `.tmp/s22-fix3/doctpl-e2e.log`, `.tmp/s22-fix3/evidence-container-check.log` |
| 0.3 | 2026-12-18 | QA retest TR-S22-001 1.3 trên container compose thật: env/uid 10001 + 2 thư mục thuộc openerp ghi được; render 201 `DOCTPL_OUTPUT_RENDERED` (snapshot `1217f67b…`), download-url 200 `DOCTPL_SIGNED_URL_ISSUED`, signed download 200 2.495 byte với `private, no-store`/`nosniff`; blob lưu trên volume; G-05 invalid verify 404 → chuyển trạng thái **Verified/Done** | QA retest 2026-12-18; TR-S22-001 1.3 §13; evidence `../08_testing/evidence/s22-qa-2026-12-18-r3/` |
