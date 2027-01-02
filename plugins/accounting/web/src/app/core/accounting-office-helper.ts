import { buildOfficeOpenUrl, openOfficeTarget } from '@shared';

/** Opens a same-origin file URL directly inside the in-app Office WebApp module. */
export function openInOfficeWebApp(fileUrl: string, fileName: string): { opened: boolean; url: string | null } {
  const abs = toAbsoluteSameOriginUrl(fileUrl);
  if (!abs) return { opened: false, url: null };
  const target = { fileUrl: abs, fileName };
  const url = buildOfficeOpenUrl(target);
  const opened = openOfficeTarget(target);
  return { opened, url };
}

export function buildOfficePreviewHref(fileUrl: string, fileName: string): string | null {
  const abs = toAbsoluteSameOriginUrl(fileUrl);
  if (!abs) return null;
  return buildOfficeOpenUrl({ fileUrl: abs, fileName });
}

export function toAbsoluteSameOriginUrl(rawUrl: string): string | null {
  if (!rawUrl || typeof location === 'undefined') return null;
  try {
    const u = new URL(rawUrl, location.origin);
    if (u.origin !== location.origin) {
      if (u.pathname.startsWith('/api/')) {
        return `${location.origin}${u.pathname}${u.search}`;
      }
      return null;
    }
    return u.toString();
  } catch {
    return null;
  }
}

export function triggerDownload(rawUrl: string, fileName: string): void {
  const abs = toAbsoluteSameOriginUrl(rawUrl);
  if (!abs || typeof document === 'undefined') return;
  const a = document.createElement('a');
  a.href = abs;
  a.download = fileName || 'document';
  a.rel = 'noopener';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
}

/** Navigates to another module screen inside the host app shell. */
export function moduleAppUrl(moduleKey: string): string {
  if (typeof location === 'undefined') return `/settings/apps/${moduleKey}`;
  const marker = '/settings/apps/';
  const idx = location.pathname.indexOf(marker);
  const prefix = idx >= 0 ? location.pathname.slice(0, idx) : '';
  return `${prefix}${marker}${moduleKey}`;
}
