import { Injectable } from '@angular/core';
import { VERSION } from '@angular/core';

/** RxJS does not export a runtime version constant; keep in sync with the lockfile. */
const RXJS_VERSION = '7.8.0';

/**
 * One webpack Module Federation share-scope entry.
 * Shape matches `__webpack_require__.S[package][version]` so a remote container
 * can `init()` against the host-provided singleton instead of bundling Angular.
 */
export interface SharedRuntimeScopeEntry {
  get: () => Promise<() => unknown>;
  loaded: boolean;
  from: string;
  eager: boolean;
  singleton: boolean;
  requiredVersion: string;
}

export type SharedRuntimeScope = Record<string, Record<string, SharedRuntimeScopeEntry>>;

export interface SharedRuntimeNegotiation {
  ok: boolean;
  /** Package names whose required major differs from the host major. */
  rejected: string[];
  scope: SharedRuntimeScope;
}

interface SharedRuntimeModule {
  name: string;
  version: string;
  requiredVersion: string;
  load: () => Promise<unknown>;
}

/**
 * Dynamic imports keep every framework package out of the initial host chunk.
 * Webpack Module Federation only calls `get()` when a remote actually asks for
 * the shared module, so a Light-DOM-only session pays no extra bytes.
 */
const SHARED_MODULES: SharedRuntimeModule[] = [
  {
    name: '@angular/core',
    version: VERSION.full,
    requiredVersion: `^${VERSION.major}.0.0`,
    load: () => import('@angular/core'),
  },
  {
    name: '@angular/common',
    version: VERSION.full,
    requiredVersion: `^${VERSION.major}.0.0`,
    load: () => import('@angular/common'),
  },
  {
    name: '@angular/common/http',
    version: VERSION.full,
    requiredVersion: `^${VERSION.major}.0.0`,
    load: () => import('@angular/common/http'),
  },
  {
    name: '@angular/forms',
    version: VERSION.full,
    requiredVersion: `^${VERSION.major}.0.0`,
    load: () => import('@angular/forms'),
  },
  {
    name: '@angular/router',
    version: VERSION.full,
    requiredVersion: `^${VERSION.major}.0.0`,
    load: () => import('@angular/router'),
  },
  {
    name: '@angular/platform-browser',
    version: VERSION.full,
    requiredVersion: `^${VERSION.major}.0.0`,
    load: () => import('@angular/platform-browser'),
  },
  {
    name: 'rxjs',
    version: RXJS_VERSION,
    requiredVersion: '^7.8.0',
    load: () => import('rxjs'),
  },
  {
    name: 'rxjs/operators',
    version: RXJS_VERSION,
    requiredVersion: '^7.8.0',
    load: () => import('rxjs/operators'),
  },
];

function majorOf(version: string | undefined): string {
  if (!version) {
    return '';
  }
  const match = version.match(/(\d+)/);
  return match ? match[1] : '';
}

/**
 * Builds the host-side shared scope and negotiates the major version declared
 * by a module. Retained for compatibility with modules that still inspect the
 * shared runtime descriptor; the module host mounts static same-origin bundles
 * and no longer exposes the Module Federation loader.
 */
@Injectable({ providedIn: 'root' })
export class ModuleSharedRuntimeService {
  readonly hostMajor = VERSION.major;

  /** Host scope, including every shared singleton the host can provide. */
  scope(): SharedRuntimeScope {
    const scope: SharedRuntimeScope = {};
    for (const shared of SHARED_MODULES) {
      scope[shared.name] = {
        [shared.version]: {
          get: async () => {
            const module = await shared.load();
            return () => module;
          },
          loaded: true,
          from: 'open-erp-host',
          eager: true,
          singleton: true,
          requiredVersion: shared.requiredVersion,
        },
      };
    }
    return scope;
  }

  /**
   * Negotiates the module-declared requirements against the host versions.
   * Unknown packages are left to the module (webpack will resolve them).
   */
  negotiate(requiredVersions: Record<string, string> = {}): SharedRuntimeNegotiation {
    const rejected: string[] = [];
    for (const [name, required] of Object.entries(requiredVersions)) {
      const host = SHARED_MODULES.find((item) => item.name === name);
      if (!host) {
        continue;
      }
      const requiredMajor = majorOf(required);
      if (requiredMajor && requiredMajor !== VERSION.major) {
        rejected.push(name);
      }
    }
    return { ok: rejected.length === 0, rejected, scope: this.scope() };
  }

  /** Shared package names the host can satisfy. */
  sharedPackages(): string[] {
    return SHARED_MODULES.map((item) => item.name);
  }
}
