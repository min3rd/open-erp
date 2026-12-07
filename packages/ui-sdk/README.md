# @open-erp/ui-sdk

Shared Angular UI SDK for Open-ERP plugins: components, enums, models, i18n
pipes and the plugin-host contract (List State, `op:route-change` v2 types,
shared MFE runtime helpers).

## Build

```bash
npm install --prefix src/frontend/web
npm run build --prefix packages/ui-sdk
```

The build uses Angular partial compilation (`ngc`, `compilationMode: partial`),
so a consumer Angular application links the library like any packaged Angular
library.

## Install

```bash
npm install @open-erp/ui-sdk --registry https://npm.9ms.io.vn/
```

The registry is configured through `publishConfig`; authentication tokens are
supplied by the CI secret store and must never be committed.

## Peer dependencies

Angular `>=22 <23` and RxJS `^7.8.0` are peer dependencies. Plugin builds must
use the same Angular major as the host; a different major is rejected by the
plugin host with `PLUGIN_RUNTIME_VERSION_MISMATCH`.
