import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

/**
 * Legacy `/apps/*` URLs used by the first module host. Module screens live
 * inside the core settings layout; keep old bookmarks and deep links working.
 */
const LEGACY_MODULE_ALIASES: Record<string, string> = {
  organization: 'org-structure',
  office: 'office-webapp',
};

/**
 * BUG-803: when a module root is entered through its legacy bare URL (with or
 * without a trailing slash) normalize directly to the canonical default screen
 * so the module host never has to push a second history entry for the default
 * redirect. Query params (for example `?warehouse=CODE`) are preserved.
 */
const LEGACY_MODULE_DEFAULT_SEGMENTS: Record<string, string> = {
  inventory: '/home',
};

export const legacyModuleRedirectGuard: CanActivateFn = (_route, state) => {
  const router = inject(Router);
  const url = state.url.replace(/^\/apps\//, '/settings/apps/');
  const queryIndex = url.indexOf('?');
  const pathPart = queryIndex >= 0 ? url.slice(0, queryIndex) : url;
  const queryPart = queryIndex >= 0 ? url.slice(queryIndex) : '';
  const match = /^\/settings\/apps\/([^/?#]+)(.*)$/.exec(pathPart);
  if (!match) {
    return router.parseUrl(`${url}`);
  }
  const canonicalKey = LEGACY_MODULE_ALIASES[match[1]] ?? match[1];
  let subPath = match[2] ?? '';
  const defaultSegment = LEGACY_MODULE_DEFAULT_SEGMENTS[canonicalKey];
  if (defaultSegment && (subPath === '' || subPath === '/')) {
    subPath = defaultSegment;
  }
  return router.parseUrl(`/settings/apps/${canonicalKey}${subPath}${queryPart}`);
};
