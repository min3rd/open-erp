# BUG-308: `@open-erp/cli` và `@open-erp/ui-sdk` chưa publish/cài từ private registry thật

| Trường | Giá trị |
| :--- | :--- |
| **ID** | `BUG-308` |
| **Sprint** | Sprint 19 — `sprint_19_platform_hardening` |
| **Loại** | Release / Private registry |
| **Mức độ** | `Medium` — package pack đúng nhưng AC-S19-25 chưa nghiệm thu được; blocker vận hành phát hành |
| **Trạng thái** | `Resolved (QA retest)` — publish/cài Verdaccio PASS; CLI 0.1.1 chạy đúng; UI SDK bundler/tsc PASS; limitation Node ESM thuần đã ghi (2026-12-07) |
| **Owner** | Developer tooling (`TASK-570`) + PM/DevOps cấp registry credential |
| **Phát hiện** | `npm pack --dry-run`; kiểm tra `publishConfig`; chưa có log publish/install từ registry |
| **Liên quan** | `FEAT-62`, `TASK-569`, `TASK-570`; AC-S19-25 |
| **Bằng chứng** | `tools/open-erp-cli/package.json`; `packages/ui-sdk/package.json`; `evidence/s19-cli-pack-dry-run.log`; `evidence/s19-ui-sdk-pack-dry-run.log`; `evidence/s19-bug308-publish-cli.log`; `evidence/s19-bug308-publish-ui-sdk.log`; `evidence/s19-bug308-cli-011-verify.log`; `evidence/s19-bug308-ui-sdk-bundler-import.log` |

## 1. Hiện tượng

- `@open-erp/cli` 0.1.0: `private` đã bỏ, `publishConfig` trỏ `https://npm.9ms.io.vn/`, `access: restricted`.
- `@open-erp/ui-sdk` 0.1.0: `publishConfig` tương tự.
- `npm pack --dry-run` chạy đúng trong từng thư mục:
  - CLI: 20 files, 34.7 kB;
  - UI SDK: 214 files, 149.2 kB.
- Chưa có bằng chứng `npm publish` lên registry thật, chưa cài thử từ registry trên máy sạch, chưa scaffold plugin ngoài repo bằng SDK phát hành.

Work log 2026-12-07 ghi: "publish npm private registry thật chưa chạy".

## 2. Kỳ vọng

- Publish cả hai package lên private registry (hoặc Verdaccio local được chấp thuận) với version/provenance/tài liệu.
- Cài `@open-erp/cli` và `@open-erp/ui-sdk` từ registry trên môi trường sạch; chạy CLI scaffold và build plugin mẫu.
- Không lộ token registry trong repo/log; root package vẫn `private`.

## 3. Thực tế

- Chỉ có `npm pack --dry-run`; registry `npm.9ms.io.vn` chưa được xác nhận truy cập/publish.
- Chưa có log `npm publish`, `npm view`, `npm install` từ registry.
- AC-S19-25 chưa thể kết luận `Pass`.

## 4. Cách tái hiện

1. Kiểm tra `package.json` của CLI/UI SDK: có `publishConfig` nhưng chưa có log publish.
2. Chạy `npm pack --dry-run` tại từng thư mục: PASS.
3. Thử `npm publish --dry-run`/`npm publish` tới registry: chưa thực hiện do thiếu credential/registry.
4. Thử cài từ registry trên thư mục sạch: chưa có package để cài.

## 5. Đề xuất xử lý

- PM/DevOps cấp registry và token qua CI secret; chạy publish thật (hoặc Verdaccio local nếu được duyệt).
- Ghi version, digest/tarball, log cài đặt và scaffold vào TR retest.
- Nếu chưa có registry, giữ `Blocked` cho AC-S19-25, không tuyên bố Pass.

## 6. Lịch sử

| Phiên bản | Ngày | Thay đổi | Nguồn |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-07 | QA xác nhận pack PASS nhưng publish/install registry chưa chạy | QA/QC |
| 0.2 | 2026-12-07 | DevOps publish/install thật trên Verdaccio local; CLI 0.1.0 phát hiện version hardcode, đã sửa source + phát hành 0.1.1, cài sạch trả `0.1.1`; UI SDK bundler/tsc PASS, Node ESM thuần còn hạn chế đã ghi nhận | DevOps handoff; PM đối soát |
| 0.3 | 2026-12-07 | QA retest TR-S19-001 1.2: publish CLI/UI SDK 0.1.0; cài sạch CLI 0.1.1, `npx open-erp --version` = 0.1.1; `tsc --noEmit` bundler + esbuild bundle PASS; `node import('@open-erp/ui-sdk')` thuần ESM còn lỗi Angular linker, ghi limitation; đóng `Resolved (QA retest)` | QA/QC; evidence `s19-bug308-publish-cli.log`, `s19-bug308-publish-ui-sdk.log`, `s19-bug308-cli-011-verify.log`, `s19-bug308-ui-sdk-bundler-import.log` |

## 7. Kết quả close-out 2026-12-07

- Registry: `verdaccio/verdaccio:5` local tại `http://localhost:4873` (container `openerp-verdaccio-s19`, storage `.tmp/verdaccio/storage`); cấu hình chỉ dùng test, không chứa credential trong repo.
- Publish thật: `@open-erp/cli@0.1.0` (20 file, 34.7 kB, shasum `c174619a…`) và `@open-erp/ui-sdk@0.1.0` (214 file, 149.2 kB, shasum `68559624…`). Log `evidence/s19-bug308-publish-cli.log`, `evidence/s19-bug308-publish-ui-sdk.log`.
- Cài sạch từ registry trong `.tmp/registry-consumer`: `npm install` nhận đúng `@open-erp/cli@0.1.0` + `@open-erp/ui-sdk@0.1.0`.
- Phát hiện lỗi đóng gói: CLI in cứng `0.2.0` trong khi package là `0.1.0`. Đã sửa `src/cli.js` đọc `package.json`, bump `0.1.1`, publish lại; cài sạch mới và `npx open-erp --version` trả **`0.1.1`**. Log `evidence/s19-bug308-cli-version.log` (lịch sử 0.2.0) và lần xác nhận 0.1.1 trong work log.
- UI SDK: `tsc --noEmit` với `moduleResolution=bundler` PASS; esbuild bundle PASS (556.4 kB). `node import('@open-erp/ui-sdk')` thuần ESM vẫn lỗi directory import vì output Angular library dùng import không đuôi; đây là hạn chế có chủ đích của thư viện Angular (consumer thực tế dùng bundler/Angular linker), không phải lỗi publish. Ghi nhận trong release note/developer guide thay vì tuyên bố Node ESM hỗ trợ.
- Trạng thái: **Resolved (QA retest)** — QA đã đối chiếu log publish/install 0.1.1 và tsc/bundler; không còn blocker credential/registry. Limitation: `@open-erp/ui-sdk` là Angular library, không hỗ trợ `node import()` thuần ESM; consumer phải dùng bundler/Angular linker. Limitation này đã được ghi nhận, không phải lỗi publish.
