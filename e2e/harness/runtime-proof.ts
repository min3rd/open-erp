/**
 * Sprint 19 G5 runtime proof (FEAT-59 / TASK-566..567).
 *
 * The module is bundled by `e2e/scripts/build-runtime-harness.mjs` with esbuild
 * into `harness/runtime.bundle.js` and executed by `runtime.html`. It imports
 * the real production helpers so the browser proof exercises the shipped
 * negotiation and theme-token code instead of a mock:
 *
 * - `PluginSharedRuntimeService.scope()/negotiate()` for two plugins sharing
 *   the same Angular major and for a rejected major mismatch.
 * - `copyPluginThemeTokens()` + `appendPluginShadowBaseStyle()` on two Open
 *   Shadow DOM mounts with queryable `#id` elements inside the shadow root.
 * - A faithful Light DOM rollback simulation of the loader feature flag.
 *
 * The result object is exposed on `window.__s19RuntimeProof` for Playwright.
 */
import { PluginSharedRuntimeService } from '../../src/frontend/shared/plugin-host/plugin-shared-runtime.service';
import {
  pluginFeatureFlagKey,
  readPluginFeatureFlag,
} from '../../src/frontend/shared/plugin-host/plugin-feature-flags';
import {
  appendPluginShadowBaseStyle,
  copyPluginThemeTokens,
} from '../../src/frontend/shared/plugin-host/plugin-theme-tokens';

interface ProofError {
  message: string;
  stack?: string;
}

interface SharedRuntimeProof {
  hostMajor: string;
  firstVersion: string;
  secondVersion: string;
  negotiateVersion: string;
  sameEntryVersion: boolean;
  sameRuntimeModule: boolean;
  coreApiAvailable: boolean;
  sameMajorAccepted: boolean;
  sameMajorRejected: string[];
  mismatchAccepted: boolean;
  mismatchRejected: string[];
  scopePackageCount: number;
}

interface ShadowPluginProof {
  pluginKey: string;
  isolation: string;
  shadowMode: string | null;
  hostFound: boolean;
  actionFound: boolean;
  actionClicks: number;
  themeTokenApplied: string;
  rootWidth: number;
}

interface ShadowProof {
  plugins: ShadowPluginProof[];
  documentOverflow: number;
}

interface RollbackProof {
  flagDisabledIsolation: string;
  flagDisabledRootInLightDom: boolean;
  flagDisabledShadowRoot: boolean;
  isolationLightIsolation: string;
  isolationLightRootInLightDom: boolean;
  /** Browser route (`pathname + search + hash`) before the shadow mount. */
  routeBefore: string;
  /** Browser route after shadow -> light -> shadow remounts on the same host. */
  routeAfter: string;
  routeAfterLight: string;
  routeAfterShadow: string;
  queryBefore: string;
  queryAfter: string;
  dataBefore: string;
  dataAfter: string;
  dataAfterLight: string;
  dataAfterShadow: string;
  dataRowsBefore: number;
  dataRowsAfter: number;
  markerBefore: string;
  markerAfter: string;
  /** Number of real browser navigations observed during the rollback cycle. */
  reloadCount: number;
  flagBefore: boolean;
  flagAfterLight: boolean;
  flagAfterShadow: boolean;
  shadowBefore: boolean;
  shadowAfterLight: boolean;
  shadowAfterShadow: boolean;
  lightBefore: boolean;
  lightAfterLight: boolean;
  lightAfterShadow: boolean;
  /** Light-DOM copies of the mounted root; must never duplicate. */
  lightRootCountBefore: number;
  lightRootCountAfterLight: number;
  lightRootCountAfterShadow: number;
}

interface OverflowProof {
  documentOverflow: number;
  widestShadowRoot: number;
  viewportWidth: number;
}

interface RuntimeProofResult {
  status: 'done' | 'failed';
  error?: ProofError;
  viewport?: { width: number; height: number };
  sharedRuntime?: SharedRuntimeProof;
  shadow?: ShadowProof;
  rollback?: RollbackProof;
  overflow?: OverflowProof;
}

declare global {
  interface Window {
    __s19RuntimeProof?: RuntimeProofResult;
    __s19RouteMarker?: string;
  }
}

const PROOF_THEME_TOKEN = '--op-surface';
const PROOF_THEME_VALUE = '#123456';
const ROLLBACK_PLUGIN_KEY = 's19-runtime-plugin-rollback';
const ROLLBACK_ROUTE = '/runtime.html?filter=active&sort=name&page=2&drawer=details';
const ROLLBACK_DATA_ID = 's19-runtime-data';
const ROLLBACK_DATA_TEXT = '3 rows';
const ROLLBACK_DATA_ROWS = 3;
const ROLLBACK_MARKER = 's19-rollback-marker';

type Isolation = 'shadow' | 'light';

interface MountOptions {
  isolation: Isolation;
  shadowDomEnabled: boolean;
  hostShadowDomEnabled: boolean;
}

interface MountResult {
  isolation: Isolation;
  root: HTMLElement;
  action: HTMLButtonElement;
  shadowRoot: ShadowRoot | null;
  actionClicks: number;
}

/** Route/data snapshot captured at each stage of the rollback cycle. */
interface RollbackStage {
  route: string;
  query: string;
  dataText: string;
  dataRows: number;
  marker: string;
  flag: boolean;
  shadow: boolean;
  light: boolean;
  lightRootCount: number;
}

/**
 * Mirrors `PluginWebComponentLoaderComponent.effectiveIsolation()`: the
 * per-screen isolation plus the runtime feature flag decide the mount mode.
 */
export function resolveIsolation(options: MountOptions): Isolation {
  return options.isolation === 'shadow' && options.shadowDomEnabled && options.hostShadowDomEnabled
    ? 'shadow'
    : 'light';
}

export function mountPlugin(
  host: HTMLElement,
  pluginKey: string,
  options: MountOptions,
  dataText?: string,
): MountResult {
  const isolation = resolveIsolation(options);
  const root = document.createElement('div');
  root.id = `${pluginKey}-root`;
  root.style.display = 'block';
  root.style.width = '100%';
  root.style.height = '100%';

  const action = document.createElement('button');
  action.id = `${pluginKey}-action`;
  action.type = 'button';
  action.textContent = 'plugin action';
  let actionClicks = 0;
  action.addEventListener('click', () => {
    actionClicks += 1;
    action.dataset.clicks = String(actionClicks);
  });
  root.appendChild(action);

  if (dataText !== undefined) {
    // Deterministic "displayed data" rendered by the plugin mount. It must be
    // identical after a shadow <-> light remount; losing it proves data loss.
    const data = document.createElement('span');
    data.id = ROLLBACK_DATA_ID;
    data.dataset.rows = String(ROLLBACK_DATA_ROWS);
    data.textContent = dataText;
    root.appendChild(data);
  }

  host.dataset.pluginIsolation = isolation;
  let shadowRoot: ShadowRoot | null = null;
  if (isolation === 'shadow') {
    shadowRoot = host.shadowRoot ?? host.attachShadow({ mode: 'open' });
    shadowRoot.innerHTML = '';
    appendPluginShadowBaseStyle(shadowRoot);
    // Copy the live host tokens onto the mounted wrapper exactly as the
    // production Web Component and Module Federation loaders do.
    copyPluginThemeTokens(root);
    shadowRoot.appendChild(root);
  } else {
    host.appendChild(root);
  }

  return { isolation, root, action, shadowRoot, actionClicks };
}

/**
 * Mirrors `PluginWebComponentLoaderComponent.ngOnDestroy()`: the mounted root
 * is removed and the shared shadow root is emptied before the next mount.
 */
export function unmountPlugin(host: HTMLElement): void {
  host.replaceChildren();
  if (host.shadowRoot) {
    host.shadowRoot.innerHTML = '';
  }
}

/** Remounts on the *same* host, exactly like a feature-flag driven reload. */
export function remountPlugin(
  host: HTMLElement,
  pluginKey: string,
  options: MountOptions,
  dataText?: string,
): MountResult {
  unmountPlugin(host);
  return mountPlugin(host, pluginKey, options, dataText);
}

function readToken(element: HTMLElement, token: string): string {
  return getComputedStyle(element).getPropertyValue(token).trim();
}

async function probeSharedRuntime(): Promise<SharedRuntimeProof> {
  // The MF loader creates one service instance per mounted plugin; two
  // separate instances must still resolve the same lazy module instance.
  const hostService = new PluginSharedRuntimeService();
  const pluginAService = new PluginSharedRuntimeService();
  const pluginBService = new PluginSharedRuntimeService();
  const first = pluginAService.scope();
  const second = pluginBService.scope();
  const negotiateSame = pluginBService.negotiate({
    '@angular/core': `^${hostService.hostMajor}.0.0`,
  });

  // The scope is keyed by the concrete package version the host provides.
  const firstEntry = first['@angular/core'][Object.keys(first['@angular/core'])[0]];
  const secondEntry = second['@angular/core'][Object.keys(second['@angular/core'])[0]];
  const negotiateEntry =
    negotiateSame.scope['@angular/core'][Object.keys(negotiateSame.scope['@angular/core'])[0]];

  const firstModule = (await firstEntry.get())() as Record<string, unknown>;
  const secondModule = (await secondEntry.get())() as Record<string, unknown>;
  const version = (firstModule['VERSION'] as { full?: string } | undefined)?.full ?? '';
  const secondVersion = (secondModule['VERSION'] as { full?: string } | undefined)?.full ?? '';
  const negotiateVersion =
    (negotiateEntry.get ? ((await negotiateEntry.get())() as Record<string, unknown>)['VERSION'] as
      { full?: string } | undefined : undefined)?.full ?? '';

  const mismatchMajor = Number(hostService.hostMajor) + 1;
  const mismatch = pluginAService.negotiate({ '@angular/core': `^${mismatchMajor}.0.0` });

  return {
    hostMajor: hostService.hostMajor,
    firstVersion: version,
    secondVersion,
    negotiateVersion,
    sameEntryVersion:
      version === secondVersion
      && version === negotiateVersion
      && Object.keys(first['@angular/core'])[0] === Object.keys(second['@angular/core'])[0],
    // Dynamic import caching means both entries expose the same module object,
    // so a second plugin cannot instantiate a second Angular runtime.
    sameRuntimeModule: firstModule === secondModule,
    coreApiAvailable: typeof firstModule['createComponent'] === 'function',
    sameMajorAccepted: negotiateSame.ok,
    sameMajorRejected: negotiateSame.rejected,
    mismatchAccepted: mismatch.ok,
    mismatchRejected: mismatch.rejected,
    scopePackageCount: Object.keys(first).length,
  };
}

function probeShadowMounts(): ShadowProof {
  document.documentElement.style.setProperty(PROOF_THEME_TOKEN, PROOF_THEME_VALUE);

  const plugins: ShadowPluginProof[] = [];
  const keys = ['s19-runtime-plugin-a', 's19-runtime-plugin-b'];
  for (const key of keys) {
    const host = document.getElementById(`${key}-host`);
    if (!host) {
      throw new Error(`Missing shadow host #${key}-host`);
    }
    const mount = mountPlugin(host, key, {
      isolation: 'shadow',
      shadowDomEnabled: true,
      hostShadowDomEnabled: true,
    });
    if (!mount.shadowRoot) {
      throw new Error(`Shadow root was not created for ${key}`);
    }
    const shadowRoot = mount.shadowRoot;
    const hostFound = shadowRoot.querySelector(`#${key}-root`) === mount.root;
    const actionFound = shadowRoot.querySelector(`#${key}-action`) === mount.action;
    mount.action.click();

    plugins.push({
      pluginKey: key,
      isolation: host.dataset.pluginIsolation ?? '',
      shadowMode: shadowRoot.mode,
      hostFound,
      actionFound,
      actionClicks: Number(mount.action.dataset.clicks ?? '0'),
      themeTokenApplied: readToken(mount.root, PROOF_THEME_TOKEN),
      rootWidth: Math.round(mount.root.getBoundingClientRect().width),
    });
  }

  return {
    plugins,
    documentOverflow:
      Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - window.innerWidth,
  };
}

/** Toggles the real production flag: absence means enabled (default). */
function setShadowDomFlag(enabled: boolean): void {
  try {
    if (enabled) {
      localStorage.removeItem(pluginFeatureFlagKey('shadowDom'));
    } else {
      localStorage.setItem(pluginFeatureFlagKey('shadowDom'), 'off');
    }
  } catch {
    // Storage may be unavailable; the reader keeps the documented fallback.
  }
}

function shadowDomFlagEnabled(): boolean {
  return readPluginFeatureFlag('shadowDom');
}

function rollbackMountOptions(): MountOptions {
  return {
    isolation: 'shadow',
    shadowDomEnabled: shadowDomFlagEnabled(),
    hostShadowDomEnabled: true,
  };
}

function mountData(host: HTMLElement): { text: string; rows: number } {
  const element = (host.shadowRoot?.querySelector(`#${ROLLBACK_DATA_ID}`)
    ?? host.querySelector(`#${ROLLBACK_DATA_ID}`)) as HTMLElement | null;
  return {
    text: (element?.textContent ?? '').trim(),
    rows: Number(element?.dataset.rows ?? '0'),
  };
}

function rollbackStage(host: HTMLElement, mount: MountResult): RollbackStage {
  const data = mountData(host);
  return {
    route: `${location.pathname}${location.search}${location.hash}`,
    query: location.search,
    dataText: data.text,
    dataRows: data.rows,
    marker: window.__s19RouteMarker ?? '',
    flag: shadowDomFlagEnabled(),
    shadow: mount.shadowRoot !== null && mount.shadowRoot.contains(mount.root),
    light: host.contains(mount.root),
    lightRootCount: host.querySelectorAll(`#${ROLLBACK_PLUGIN_KEY}-root`).length,
  };
}

/**
 * AC-S19-19: shadow -> light -> shadow on the same host must keep the browser
 * route (filter/sort/page/drawer), the displayed data and a JS marker set
 * before the cycle. The feature flag is read with the production helper.
 */
function probeRoutePreservingRollback(): Omit<RollbackProof,
  'flagDisabledIsolation'
  | 'flagDisabledRootInLightDom'
  | 'flagDisabledShadowRoot'
  | 'isolationLightIsolation'
  | 'isolationLightRootInLightDom'> {
  const host = document.getElementById('s19-runtime-plugin-rollback-host');
  if (!host) {
    throw new Error('Missing route-preserving rollback host');
  }

  // Set the route before mounting. `replaceState` keeps the document alive:
  // any real reload would wipe `window.__s19RouteMarker`.
  history.replaceState(null, '', ROLLBACK_ROUTE);
  window.__s19RouteMarker = ROLLBACK_MARKER;
  const navigationEntriesBefore = performance.getEntriesByType('navigation').length;

  setShadowDomFlag(true);
  const firstMount = mountPlugin(host, ROLLBACK_PLUGIN_KEY, rollbackMountOptions(), ROLLBACK_DATA_TEXT);
  const before = rollbackStage(host, firstMount);

  // Feature flag off -> the same host remounts in Light DOM without a reload.
  setShadowDomFlag(false);
  const lightMount = remountPlugin(host, ROLLBACK_PLUGIN_KEY, rollbackMountOptions(), ROLLBACK_DATA_TEXT);
  const light = rollbackStage(host, lightMount);

  // Feature flag on again -> back to Open Shadow DOM on the same host.
  setShadowDomFlag(true);
  const shadowMount = remountPlugin(host, ROLLBACK_PLUGIN_KEY, rollbackMountOptions(), ROLLBACK_DATA_TEXT);
  const after = rollbackStage(host, shadowMount);

  const reloadCount = performance.getEntriesByType('navigation').length - navigationEntriesBefore;
  return {
    routeBefore: before.route,
    routeAfter: after.route,
    routeAfterLight: light.route,
    routeAfterShadow: after.route,
    queryBefore: before.query,
    queryAfter: after.query,
    dataBefore: before.dataText,
    dataAfter: after.dataText,
    dataAfterLight: light.dataText,
    dataAfterShadow: after.dataText,
    dataRowsBefore: before.dataRows,
    dataRowsAfter: after.dataRows,
    markerBefore: before.marker,
    markerAfter: after.marker,
    reloadCount,
    flagBefore: before.flag,
    flagAfterLight: light.flag,
    flagAfterShadow: after.flag,
    shadowBefore: before.shadow,
    shadowAfterLight: light.shadow,
    shadowAfterShadow: after.shadow,
    lightBefore: before.light,
    lightAfterLight: light.light,
    lightAfterShadow: after.light,
    lightRootCountBefore: before.lightRootCount,
    lightRootCountAfterLight: light.lightRootCount,
    lightRootCountAfterShadow: after.lightRootCount,
  };
}

function probeLightDomRollback(): RollbackProof {
  const flagHost = document.getElementById('s19-runtime-plugin-light-flag-host');
  const isolationHost = document.getElementById('s19-runtime-plugin-light-isolation-host');
  if (!flagHost || !isolationHost) {
    throw new Error('Missing Light DOM rollback hosts');
  }

  const flagMount = mountPlugin(flagHost, 's19-runtime-plugin-light-flag', {
    isolation: 'shadow',
    shadowDomEnabled: false,
    hostShadowDomEnabled: true,
  });
  const isolationMount = mountPlugin(isolationHost, 's19-runtime-plugin-light-isolation', {
    isolation: 'light',
    shadowDomEnabled: true,
    hostShadowDomEnabled: true,
  });

  return {
    flagDisabledIsolation: flagHost.dataset.pluginIsolation ?? '',
    flagDisabledRootInLightDom: flagHost.querySelector('#s19-runtime-plugin-light-flag-root') === flagMount.root,
    flagDisabledShadowRoot: flagHost.shadowRoot !== null,
    isolationLightIsolation: isolationHost.dataset.pluginIsolation ?? '',
    isolationLightRootInLightDom:
      isolationHost.querySelector('#s19-runtime-plugin-light-isolation-root') === isolationMount.root,
    ...probeRoutePreservingRollback(),
  };
}

function probeOverflow(): OverflowProof {
  const hosts = Array.from(
    document.querySelectorAll<HTMLElement>('[data-runtime-shadow-host]'),
  );
  const widestShadowRoot = hosts.reduce((widest, host) => {
    const shadowRoot = host.shadowRoot;
    const root = shadowRoot?.firstElementChild as HTMLElement | null;
    const width = root ? root.getBoundingClientRect().width : 0;
    return Math.max(widest, width);
  }, 0);

  return {
    documentOverflow:
      Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - window.innerWidth,
    widestShadowRoot: Math.round(widestShadowRoot),
    viewportWidth: window.innerWidth,
  };
}

async function runProof(): Promise<void> {
  try {
    const sharedRuntime = await probeSharedRuntime();
    const shadow = probeShadowMounts();
    const rollback = probeLightDomRollback();
    const overflow = probeOverflow();
    const status = {
      status: 'done' as const,
      viewport: { width: window.innerWidth, height: window.innerHeight },
      sharedRuntime,
      shadow,
      rollback,
      overflow,
    };
    window.__s19RuntimeProof = status;
    const marker = document.getElementById('s19-runtime-proof-status');
    if (marker) {
      marker.dataset.status = 'done';
      marker.textContent = `done: ${sharedRuntime.firstVersion}`;
    }
  } catch (error) {
    const failure: RuntimeProofResult = {
      status: 'failed',
      error: {
        message: error instanceof Error ? error.message : String(error),
        stack: error instanceof Error ? error.stack : undefined,
      },
    };
    window.__s19RuntimeProof = failure;
    const marker = document.getElementById('s19-runtime-proof-status');
    if (marker) {
      marker.dataset.status = 'failed';
      marker.textContent = `failed: ${failure.error?.message ?? 'unknown'}`;
    }
  }
}

void runProof();
