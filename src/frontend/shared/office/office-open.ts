/**
 * Cross-plugin entry point for opening a file in the Office WebApp.
 *
 * The contract is intentionally URL-only: a source plugin (employee documents,
 * attachments, search results, ...) does not call Office REST APIs. It opens
 * the Office screen in a new tab and lets Office fetch the source URL with the
 * current user session (same-origin only).
 */
export interface OfficeOpenTarget {
  /** Document id in the Office ERP storage. */
  docId?: string;
  /** Optional Office document version. */
  version?: number;
  /** Same-origin URL of the source file (signed download URL). */
  fileUrl?: string;
  /** File name including extension; required for `fileUrl`. */
  fileName?: string;
}

const OFFICE_PLUGIN_KEY = 'office-webapp';
const OFFICE_EXTENSIONS = /\.(docx?|dotx?|rtf|odt|xml|xlsx?|csv|pptx?|pdf)$/i;

/** Locale/base-path aware route of the Office screen. */
export function officeAppPath(): string {
  if (typeof location === 'undefined') return `/settings/apps/${OFFICE_PLUGIN_KEY}`;
  const marker = '/settings/apps/';
  const index = location.pathname.indexOf(marker);
  const prefix = index >= 0 ? location.pathname.slice(0, index) : '';
  return `${prefix}${marker}${OFFICE_PLUGIN_KEY}`;
}

export function isOfficeFileName(fileName: string | null | undefined): boolean {
  return Boolean(fileName && OFFICE_EXTENSIONS.test(fileName.trim()));
}

/**
 * Resolves a source file URL with the session's origin. Only `http(s)` URLs on
 * the same origin are accepted, so a crafted link cannot make the browser fetch
 * internal or third-party endpoints.
 */
export function resolveSameOriginFileUrl(rawUrl: string): string | null {
  try {
    const url = new URL(rawUrl, location.origin);
    if (!/^https?:$/.test(url.protocol) || url.origin !== location.origin) return null;
    return url.toString();
  } catch {
    return null;
  }
}

/**
 * Resolves an `<a>` target to an Office open target. Signed download URLs often
 * have no extension, so the anchor download/text label is used as a fallback.
 */
export function officeTargetFromLink(
  href: string,
  download?: string | null,
  text?: string | null,
): { fileUrl: string; fileName: string } | null {
  if (typeof location === 'undefined') return null;
  let url: URL;
  try { url = new URL(href, location.origin); } catch { return null; }
  if (url.origin !== location.origin) return null;
  const fromPath = decodeURIComponent(url.pathname.split('/').pop() ?? '');
  const fromText = (download || text || '').trim();
  const fileName = isOfficeFileName(fromPath) ? fromPath : isOfficeFileName(fromText) ? fromText : '';
  return fileName ? { fileUrl: url.toString(), fileName } : null;
}

export function buildOfficeOpenUrl(target: OfficeOpenTarget): string | null {
  if (target.docId) {
    const url = new URL(officeAppPath(), location.origin);
    url.searchParams.set('docId', target.docId);
    if (target.version && target.version > 0) url.searchParams.set('version', String(target.version));
    return url.toString();
  }
  if (target.fileUrl && target.fileName) {
    const url = new URL(officeAppPath(), location.origin);
    url.searchParams.set('fileUrl', target.fileUrl);
    url.searchParams.set('fileName', target.fileName);
    return url.toString();
  }
  return null;
}

/**
 * Opens the target in a new tab. Returns `false` when the tab was blocked or
 * the target is incomplete, so callers can surface their own toast/error.
 */
export function openOfficeTarget(target: OfficeOpenTarget): boolean {
  if (typeof window === 'undefined') return false;
  const href = buildOfficeOpenUrl(target);
  if (!href) return false;
  // Do not pass "noopener" in the feature string: Chromium then returns null
  // even when the tab opened, which would be reported as a blocked popup.
  const opened = window.open(href, '_blank');
  if (!opened) return false;
  try { opened.opener = null; } catch { /* cross-origin window */ }
  return true;
}
