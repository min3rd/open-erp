# Independent Code, QA & SDLC Review — `REV-S15-002` (Sprint 15: `purchasing`, Module #12 In-Process)

| Field | Value |
| :--- | :--- |
| ID | `REV-S15-002` |
| Reviewer Role | Independent Read-Only Reviewer (`research` subagent — no files modified) |
| Review Date | `2027-01-01` |
| Sprint / Scope | Sprint 15 — `sprint_15_plugin_purchasing` (`FEAT-89`, `TASK-830..836`, R3 Delta) |
| Git Baseline | HEAD `87765b5a` (`feat/sprint-15-purchasing`) + uncommitted R3 working-tree changes |
| Initial Verdict | **`CONDITIONAL`** *(0 Critical, 0 High; 6 Medium code/QA gaps, 6 Low hygiene items, 6 expected pre-closure docs lag items, plus uncommitted R3 working tree & pending Owner/Customer acceptance)* |

---

## Executive Summary

- **Architecture & Boundaries:** Clean. `ModuleBoundaryArchitectureTest` enforces **12 modules**, **190 `@RegisterEntity` entities** (41 `purchasing`), **4 purchasing JAX-RS resources**, **195 unique permissions**, and a strict `purchasing -> *` allowlist limited to published `api/` classes only (`inventory`, `crm`, `document-template`, `form`, `workflow`). Zero gRPC/Kafka/dynamic-schema violations.
- **Database, RLS & Cross-Tenant Isolation:** Solid. All **41 `pur_*` tables** live in `public` with `tenant_id UUID NOT NULL` and `ENABLE` + `FORCE ROW LEVEL SECURITY` (`V12.16.0__purchasing_module_schema.sql`). Cross-tenant snapshot access via `PurchasingStarterPackService.getDocumentDownloadUrl` is **safe** — `DocumentOutputApiImpl.downloadUrl` delegates to `OutputService.loadSnapshot` (`DocumentTemplateTypedQueries.java:324-327`), which filters explicitly by `t.tenantId = ? AND t.id = ?`, and `OutputService.downloadSigned` (`OutputService.java:325`) re-checks `tenant_id`.
- **Tests (Real PG/Redis, Zero H2, Zero `.spec.ts`):** `PurchasingIntegrationTest` runs on real PostgreSQL 16 (`openerp_test_s15`) + Redis 7 (`/9`) with zero H2. Confirmed **`0` `.spec.ts` files** anywhere under `plugins/purchasing/web/` or `src/frontend/`.
- **13-Locale i18n & Zero-Emoji:** All **13 purchasing locale files** (`vi`, `en`, `zh-CN`, `ja`, `ko`, `es`, `fr`, `de`, `pt-BR`, `ru`, `ar`, `th`, `id`) have exact parity: **`439` keys each, `0` missing, `0` extra, `0` empty**, authentic native translations, and **`0` emoji hits** in `plugins/purchasing/web/src/`. Host `src/frontend/{web,mobile}/public/i18n/` have **`18/18` purchasing keys** in all 13 locales (`0` missing purchasing keys).
- **R3 QA Evidence:** `results-api.json`: **`33/33 PASS, 0 FAIL`**. `results-browser.json`: **`39/39 PASS, 0 FAIL`** (`24` screen checks + `15` extras), with **`maxDelta=0`**, **`badHeight=[]`**, **`overflow=0`**, **`h1s=1`**, **`rawKeys=[]`**, **`leakedEn=[]`**, **`consoleErrors=[]`**, **`pageErrors=[]`**. **`15` PNG screenshots** exist in `qa-2027-01-01-r3/`.

---

## Detailed Findings by Severity

### Critical (`0`)
None found.

### High (`0`)
None found. *(Cross-tenant snapshot download isolation was audited end-to-end and verified fail-closed.)*

### Medium (`6`)

| ID | Area | File & Lines | Finding | Recommendation |
| :--- | :--- | :--- | :--- | :--- |
| `M-01` | Frontend ↔ Backend Persistence | `plugins/purchasing/web/src/app/purchasing-plugin-shell.component.ts:160-161, 594, 897-927, 1203-1223, 1355-1375`; `PurchasingDtos.java` | `proofState` and `customFormState` are bound in the template but silently discarded on save. `customFormState` is not reset when opening a new drawer. | Wire `form_version` / `custom_fields_data` and proof attachment storage end-to-end, or clearly label/backlog persistence honestly so users are not misled. |
| `M-02` | Backend Validation / Contract / Fallback | `plugins/purchasing/src/main/java/com/vn9melody/openerp/plugins/purchasing/service/PurchasingStarterPackService.java:387-401, 403-432, 434-462` | Inconsistent `entityType` contract (`PUR_PO` vs `PO`), missing entity ownership validation, `DocEmailReq.format` ignored, email `idempotencyKey` omits `snapshotId`, fake-success fallbacks when CDI beans unsatisfied. | Validate `entityType` against allowlist, verify `entityId` exists in tenant, align `PUR_` prefix handling, include `snapshotId` in idempotency key, fail closed if CDI beans unavailable. |
| `M-03` | Backend Data Integrity (Intra-Tenant) | `plugins/purchasing/src/main/java/com/vn9melody/openerp/plugins/purchasing/service/PurchasingExecutionAndApService.java:99, 138` | Missing `pol.poId.equals(po.id)` check in `createSes` and `decideSes`. | Query `poLines` scoped by `id = ?1 and tenantId = ?2 and poId = ?3`. |
| `M-04` | Frontend UX / Payload | `purchasing-doc-output-drawer.component.ts:60`; `purchasing-plugin-shell.component.ts:1367` | (a) `language = signal('vi')` ignores current locale. (b) `saveReturn()` omits `po_line_id`. | Default `language` from `this.i18n.currentLang()`; note/wire `po_line_id` selection in Return drawer. |
| `M-05` | Host i18n Pre-Existing Lag | `src/frontend/{web,mobile}/public/i18n/*.json` | All 13 host locales have `18/18` purchasing keys, while non-purchasing host keys lag (`168` web, `86` mobile in 11 non-VI/EN locales). | Track host non-purchasing 11-locale parity as separate backlog outside Sprint 15. |
| `M-06` | R3 QA Depth Coverage | `evidence/qa-2027-01-01-r3/results-api.json`, `results-browser.json` | `api.form_schema_po` returned `scope=NONE`; no happy-path `render -> download-url -> email` API test; browser R3 checked 5/13 locales and omitted `1366x768`/`840x700` from R2. | Record explicitly in `TR-S15-001` §6 backlog; add happy-path `render`/`download-url` checks when template fixtures exist. |

### Low (`6`)

| ID | Area | File & Lines | Finding |
| :--- | :--- | :--- | :--- |
| `L-01` | API Codes & ObjectMapper | `PurchasingWorkspaceResource.java:83, 92, 99`; `PurchasingStarterPackService.java:87, 183, 322, 408` | `getFormSchema` reuses `OK_OVERVIEW`; `sendDocEmail`/`downloadUrl` reuse `OK_DOC_OUTPUT`; string literals in `Map.of`; `new ObjectMapper()` at line 183. |
| `L-02` | Silent Exception Swallow | `PurchasingStarterPackService.java:428-430` | `getFormSchema` catches `Exception ignored` and masks DB/RLS failures as `NONE`. |
| `L-03` | Raw Label & Locale | `purchasing-doc-output-drawer.component.ts:67`; `PurchasingStarterPackService.java:392, 394` | Template dropdown displays raw code `PUR_TPL_<ENTITY>`; `toUpperCase()` without `Locale.ROOT`. |
| `L-04` | Stale Test Javadoc | `ModuleBoundaryArchitectureTest.java:48, 63, 66, 200, 203, 319, 381` | Javadoc still mentions 11 modules / 149 entities while assertions check 12 modules / 190 entities / 195 permissions. |
| `L-05` | IT Coverage Scope | `PurchasingIntegrationTest.java` | Calls CDI services directly; no RestAssured HTTP/JWT/RBAC/`403 MODULE_DISABLED_FOR_TENANT` or concurrent Blanket Cap test. |
| `L-06` | Uncommitted Working Tree | `git status --short` (HEAD `87765b5a`) | R3 changes uncommitted prior to closure commit. |

### Observation (`3`)
1. Zero `Map<String, Object>` return types in `PurchasingWorkspaceResource` or purchasing services; all API DTOs are strongly typed Java `record`s.
2. `ModuleBoundaryArchitectureTest` allowlist contains strictly published `api/` interfaces (`InventoryPurchasingApi`, `CrmBackToBackDemandApi`, `DocumentOutputApi`, `DocumentEmailApi`, `FormDefinitionQueryApi`, `WorkflowPurchasingDefinitions`); `PurchasingModuleGuardFilter` enforces fail-closed `403 MODULE_DISABLED_FOR_TENANT`.
3. Separate `.html` templates, zero inline HTML, zero emojis, clean `<div drawer-footer>`, proper `min-h-10`/`touch-action: none` on mobile proof inputs/canvas, and stable `kebab-case` element IDs.

---

## Expected Pre-Closure Documentation Lag
1. `00_READING_GUIDE.md` — needs R3 metrics, `REV-S15-002` entry, `v2.0` sync.
2. `09_review/01_REV-S15-001_sprint_review.md` — needs R3 metrics, `REV-S15-002` citation, `CLOSED` status citing Owner directive `2027-01-01` & PR #230 open/pending merge state.
3. `08_testing/01_TR-S15-001_purchasing_acceptance.md` — needs canonical bump to `v2.0` with all 15 R3 PNG screenshots & honest `M-01..M-06` remediation/backlog status.
4. `docs/06_user_guides/sprint_15_purchasing_user_guide.md` — needs R3 screenshots, 13 locales, Doc Output, Proof Capture.
5. `docs/07_deployment_guides/purchasing_deployment_guide.md` — needs R3 image/build-token & 13-locale static asset check.
6. `docs/08_developer_guides/purchasing_developer_guide.md` — needs 13 locales × 439 keys, `FormDefinitionQueryApi`, 3 new components, `PurchasingI18nService`, and 3 new endpoints.

---

## Remediation Status (Post-Review Addendum — `2027-01-01`)

### Fixed & Re-verified Post-Review
- **`M-02` (Fixed & Live Verified):** `PurchasingStarterPackService.java` now validates `entityType` against `DOC_ENTITY_TYPES` (`SUPPLIER`, `PR`, `RFQ`, `PO`, `SES`, `BILL`, `RETURN`, stripping optional `PUR_` prefix), verifies `entityId` exists in `tenantId` via typed repositories (`suppliers`, `prs`, `rfqs`, `pos`, `sesRepo`, `bills`, `returnsRepo`), includes `snapshotId` in email `idempotencyKey`, and fails closed (`404` `provider_unavailable`) when `docOutputApi`/`docEmailApi` is unsatisfied. Live API QA R3 verified `api.doc_render_bad_type_400` (`400`) and `api.doc_render_missing_404` (`404`).
- **`M-03` (Fixed & Test Verified):** `PurchasingExecutionAndApService.java` (`createSes`, `decideSes`) now queries `poLines.find("id = ?1 and tenantId = ?2 and poId = ?3", ...)` and returns `404` if a line does not belong to `po.id`. Verified via `PurchasingIntegrationTest` **3/3 PASS** on real PostgreSQL 16 + Redis 7.
- **`M-04(a)` (Fixed & Built):** `PurchasingDocOutputDrawerComponent` now defaults `language = signal<string>(this.i18n.currentLang())`.
- **`L-02` / `L-03 (Locale.ROOT)` (Fixed):** `getFormSchema` logs parse/resolve failures via `LOG.warnf` instead of empty `catch`; `renderDocument` uses `Locale.ROOT`.
- **`M-01` partial hygiene (Fixed):** `openDrawer()` resets `customFormState` alongside `proofState` so stale inputs never bleed across drawers.
- **`L-06`:** Addressed in Sprint 15 closure commit on `feat/sprint-15-purchasing`.

### Accepted Medium/Low Follow-Up Backlog (`0` Critical / `0` High Open)
| ID | Severity | Owner | Target | Summary |
| :--- | :---: | :--- | :--- | :--- |
| `M-01` | Medium | `sdlc-developer` | Sprint 16 / follow-up | End-to-end backend persistence for proof photo/signature binary uploads & `custom_fields_data` DTOs. |
| `M-04(b)` | Medium | `sdlc-developer` | Sprint 16 / follow-up | `po_line_id` dropdown selector in Return create drawer. |
| `M-05` | Medium | `sdlc-developer` (Host) | Host i18n backlog | Pre-existing 11-locale lag in non-purchasing host keys (`168` web, `86` mobile). Purchasing keys are `18/18` complete across all 13 host locales. |
| `M-06` | Medium | `sdlc-qa` | Sprint 16 / follow-up | Happy-path SMTP/Mailpit render→download→email E2E, published `PUR_PO` form schema fixture, and browser spot-checks for the remaining 8 locales (`ko`, `es`, `fr`, `de`, `pt-BR`, `ru`, `th`, `id`) plus `1366×768`/`840×700`. |
| `L-01`, `L-03` (label), `L-04`, `L-05` | Low | `sdlc-developer` / `sdlc-qa` | Hardening backlog | Dedicated response codes, `ResponseKey` constants, injected `ObjectMapper` at line 183, friendly template option label, updated `ModuleBoundaryArchitectureTest` javadoc (12 modules / 190 entities), RestAssured HTTP/JWT/`403` & Blanket Cap concurrency ITs. |
