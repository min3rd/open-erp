# Sprint 19 E2E harness (Playwright)

Bo test E2E ha tang cho `TASK-573` / `AC-S19-29`, khong phai unit test Angular.
Du an cam `.spec.ts`; cac file test o day dung duoi `.e2e.ts`.

## Chay local

```bash
npm --prefix e2e install
npm --prefix e2e run install:chromium
npm --prefix e2e test
```

Hai project luon chay cung config:

| Project | Viewport | Che do |
| :--- | :--- | :--- |
| `desktop-chromium` | 1440x900 | Desktop, `isMobile=false` |
| `mobile-chromium` | 390x844 | Mobile, `isMobile=true`, `hasTouch=true` |

`webServer` tu khoi dong `e2e/scripts/static-server.mjs` phuc vu `e2e/harness/`.
Harness mo phong man hinh du lieu ERP: filter, sort, page size, sticky
header/footer table, drawer, context menu, toast va touch target. Moi phan tu
duoc chon bang `#id` on dinh theo khuon mau `s19-harness-<element>[-<key>]`.

Harness chi la fixture kiem thu, khong phai man hinh san pham va khong nam
trong bundle Web/Mobile; cac quy dinh i18n cua ung dung khong ap dung cho file
HTML tinh nay. Khong dua text cua harness vao i18n cua san pham.

## Shared runtime + Open Shadow DOM proof (G5)

```bash
npm --prefix e2e run test:runtime
```

`test:runtime` build `harness/runtime-proof.ts` bang esbuild thanh
`harness/runtime.bundle.js` (file generated, da git-ignore) va chay
`tests/shared-runtime.e2e.ts`. Bundle import truc tiep
`PluginSharedRuntimeService` va `plugin-theme-tokens.ts` cua san pham, nen proof
kiem tra that:

- Hai plugin cung major nhan cung mot module `@angular/core` (`get()` tra ve
  cung object), khac major bi tu choi voi `@angular/core`.
- Hai plugin mount Open Shadow DOM, `copyPluginThemeTokens()` ap CSS variables
  len wrapper va `#id` ben trong shadow root query/click duoc bang Playwright.
- Feature flag `shadowDomEnabled=false` rollback ve Light DOM, khong attach
  shadow root.
- 0 `console.error` (fixture) va overflow ngang = 0 o 1440x900 / 390x844.

## Chay voi ung dung that

```bash
E2E_BASE_URL=http://localhost:4200 npm --prefix e2e test
```

Khi thieu `E2E_BASE_URL`, bo `real-app.e2e.ts` tu skip. Bo test that su kiem tra
HTTP shell, `#openerp-web-root`, overflow ngang, `console.error`/`pageerror` va
login form `#auth-login-email` / `#auth-login-password` / `#auth-login-submit`.
Them `E2E_EMAIL`/`E2E_PASSWORD` de chay luong dang nhap -> shell da xac thuc;
`E2E_PLUGIN_PATH` (vi du `/apps/employee`) de kiem plugin host root mount.

## Evidence

- `e2e/reports/playwright-report/`: HTML report.
- `e2e/reports/results.json`: ket qua JSON.
- `e2e/test-results/`: trace/screenshot khi fail.
- Moi test dinh kem screenshot viewport cuoi cung (`final-<project>.png`) de QA
  nhung vao `TR-S19-001`; khong tao test report thu hai.

## Bien moi truong

| Bien | Mac dinh | Y nghia |
| :--- | :--- | :--- |
| `E2E_BASE_URL` | rong | URL web that; thieu thi skip real-app suite |
| `E2E_EMAIL` | rong | Tai khoan test cho luong login -> shell; khong commit |
| `E2E_PASSWORD` | rong | Mat khau test; khong commit, khong log |
| `E2E_PLUGIN_PATH` | rong | Route plugin de assert plugin host root mount |
| `E2E_HARNESS_PORT` | `4173` | Port static harness |
| `CI` | rong | Bat retry 2, workers 2, `forbidOnly` |
