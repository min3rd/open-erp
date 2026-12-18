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

export const legacyModuleRedirectGuard: CanActivateFn = (_route, state) => {
  const router = inject(Router);
  const url = state.url.replace(/^\/apps\//, '/settings/apps/');
  const match = /^\/settings\/apps\/([^/?#]+)(.*)$/.exec(url);
  if (!match) {
    return router.parseUrl(url);
  }
  const canonicalKey = LEGACY_MODULE_ALIASES[match[1]] ?? match[1];
  return router.parseUrl(`/settings/apps/${canonicalKey}${match[2]}`);
};
