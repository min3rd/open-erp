/**
 * BUG-789: cache-bust helper for un-hashed module assets such as
 * `/modules/<key>/styles.css`.
 *
 * `scripts/build-web-sme.mjs` hashes the built module stylesheets and injects
 * the result into the built `index.html` as
 * `<meta name="openerp-build-token" content="...">`. Appending `?v=<token>`
 * gives every build a new stylesheet URL, so browsers that cached an old
 * stylesheet (even with a long max-age) fetch the current one after a deploy.
 *
 * When the meta tag is absent (dev server / `ng serve` / mobile shell), the
 * helper returns the original URL unchanged.
 */
export const MODULE_BUILD_TOKEN_META = 'openerp-build-token';

/** Reads the build token injected into the host `index.html`, or `''`. */
export function readModuleBuildToken(
  doc: Document | null = typeof document === 'undefined' ? null : document,
): string {
  if (!doc) {
    return '';
  }
  const meta = doc.querySelector<HTMLMetaElement>(`meta[name="${MODULE_BUILD_TOKEN_META}"]`);
  const token = meta?.content?.trim() ?? '';
  return token;
}

/**
 * Adds (or replaces) `v=<buildToken>` on a module asset URL. Existing query
 * parameters and fragments are preserved; the URL is returned untouched when
 * no build token meta tag is present.
 */
export function versionModuleAssetUrl(
  url: string,
  doc: Document | null = typeof document === 'undefined' ? null : document,
): string {
  if (!url) {
    return url;
  }
  const token = readModuleBuildToken(doc);
  if (!token) {
    return url;
  }
  const hashIndex = url.indexOf('#');
  const withoutHash = hashIndex >= 0 ? url.slice(0, hashIndex) : url;
  const hash = hashIndex >= 0 ? url.slice(hashIndex) : '';
  const queryIndex = withoutHash.indexOf('?');
  const path = queryIndex >= 0 ? withoutHash.slice(0, queryIndex) : withoutHash;
  const query = queryIndex >= 0 ? withoutHash.slice(queryIndex + 1) : '';
  const params = query
    .split('&')
    .filter((part) => part.length > 0 && part.split('=')[0] !== 'v');
  params.push(`v=${encodeURIComponent(token)}`);
  return `${path}?${params.join('&')}${hash}`;
}
