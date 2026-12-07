/**
 * `op:route-change` payload normalisation and host-side validation.
 *
 * Two payload generations are accepted:
 * - v1: `{ path: '/orders?status=new' }` (legacy plugins).
 * - v2: versioned `{ version: 2, pluginKey, path, query|queryParams, params,
 *   source, history, replaceQuery }` (ADR-S19-004 + Stop-hook alias).
 *
 * The host never trusts the payload: it validates the path/query allowlist and
 * only navigates inside the mounted plugin's base route.
 */
export type PluginRouteSource = 'web-component' | 'module-federation' | 'sdk';

export interface PluginRouteChangeV1 {
  path: string;
}

export interface PluginRouteChangeV2 {
  version: 2;
  /** Host fills/verifies this against the mounted plugin. */
  pluginKey?: string;
  /** Starts with `/`; the host prefixes `/settings/apps/<pluginKey>`. */
  path: string;
  /** ADR shape: explicit query replaces the browser query. */
  query?: Record<string, string | number | boolean | null>;
  /** Stop-hook alias for `query`; `replaceQuery` controls merge/replace. */
  queryParams?: Record<string, string>;
  /** Reserved route params; validated and kept in the event, not substituted. */
  params?: Record<string, string>;
  source?: PluginRouteSource;
  /** `push` (default) keeps Back/Forward working. */
  history?: 'push' | 'replace';
  /** Only meaningful with `queryParams`: true = replace, false = merge. */
  replaceQuery?: boolean;
}

export type PluginRouteChangePayload = PluginRouteChangeV1 | PluginRouteChangeV2;

export type PluginRouteErrorCode =
  | 'PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED'
  | 'PLUGIN_ROUTE_PLUGIN_MISMATCH'
  | 'PLUGIN_ROUTE_PATH_FORBIDDEN'
  | 'PLUGIN_ROUTE_PAYLOAD_INVALID';

export interface PluginRouteTarget {
  /** Normalised path, always starts with `/` and never contains `?`. */
  path: string;
  /** `null` = keep the current browser query. */
  query: Record<string, string> | null;
  /** True = explicit query replaces the browser query. */
  replaceQuery: boolean;
  history: 'push' | 'replace';
  version: 1 | 2;
  source?: PluginRouteSource;
}

export type PluginRouteValidation =
  | { ok: true; target: PluginRouteTarget }
  | { ok: false; code: PluginRouteErrorCode; detail?: string };

const QUERY_KEY_PATTERN = /^[a-zA-Z][a-zA-Z0-9_-]{0,63}$/;
const PARAM_KEY_PATTERN = /^[a-z][a-zA-Z0-9_]{0,63}$/;
const CONTROL_CHARACTER_PATTERN = /[\u0000-\u001f\u007f]/;
const MAX_PATH_LENGTH = 512;
const MAX_QUERY_KEYS = 32;
const MAX_QUERY_STRING_LENGTH = 2048;
const MAX_PARAM_KEYS = 16;
const MAX_PARAM_LENGTH = 256;
const FORBIDDEN_SCHEMES = ['javascript:', 'data:', 'vbscript:', 'file:'];

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isOwn(object: Record<string, unknown>, key: string): boolean {
  return Object.prototype.hasOwnProperty.call(object, key);
}

/**
 * Validates the plugin path and splits the legacy `?query` suffix.
 * Rejects schemes, protocol-relative paths, traversal and control characters.
 */
function splitAndValidatePath(rawPath: string): { path: string; query: Record<string, string> | null } | null {
  if (rawPath.length > MAX_PATH_LENGTH || CONTROL_CHARACTER_PATTERN.test(rawPath)) {
    return null;
  }
  const queryIndex = rawPath.indexOf('?');
  const rawSubPath = queryIndex >= 0 ? rawPath.slice(0, queryIndex) : rawPath;
  let decoded = rawSubPath;
  try {
    decoded = decodeURIComponent(rawSubPath);
  } catch {
    return null;
  }
  // v1 plugins may omit the leading slash; normalize instead of rejecting so
  // the compatibility window does not break existing attachments.
  const normalized = decoded.startsWith('/') ? decoded : `/${decoded}`;
  const lower = normalized.toLowerCase();
  if (lower.includes('://') || lower.includes('\\') || lower.includes('//') || lower.includes('..')) {
    return null;
  }
  // Scheme check must run on the de-slashed candidate: normalisation adds the
  // leading `/`, so checking `normalized` would never match `javascript:`.
  const schemeCandidate = lower.replace(/^\/+/, '');
  if (FORBIDDEN_SCHEMES.some((scheme) => schemeCandidate.startsWith(scheme))) {
    return null;
  }
  if (queryIndex < 0) {
    return { path: rawSubPath.startsWith('/') ? rawSubPath : `/${rawSubPath}`, query: null };
  }
  const parsedQuery: Record<string, string> = {};
  new URLSearchParams(rawPath.slice(queryIndex + 1)).forEach((value, key) => {
    parsedQuery[key] = value;
  });
  const query = normalizeQuery(parsedQuery);
  return query === null ? null : {
    path: normalized.startsWith('/') ? normalized : `/${normalized}`,
    query,
  };
}

function normalizeValue(value: unknown): string | null {
  if (value === null || value === undefined) {
    return null;
  }
  if (typeof value === 'string') {
    return value;
  }
  if (typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  return null;
}

/** Returns null when the record contains an invalid key/type/size. */
function normalizeQuery(source: unknown): Record<string, string> | null {
  if (!isRecord(source)) {
    return null;
  }
  const entries = Object.entries(source);
  if (entries.length > MAX_QUERY_KEYS) {
    return null;
  }
  const query: Record<string, string> = {};
  for (const [key, value] of entries) {
    if (!QUERY_KEY_PATTERN.test(key)) {
      return null;
    }
    const normalized = normalizeValue(value);
    if (normalized === null) {
      // null = omit (ADR); other types are rejected.
      if (value !== null && value !== undefined) {
        return null;
      }
      continue;
    }
    query[key] = normalized;
  }
  const search = new URLSearchParams(query);
  return search.toString().length <= MAX_QUERY_STRING_LENGTH ? query : null;
}

function normalizeParams(source: unknown): Record<string, string> | null {
  if (!isRecord(source)) {
    return null;
  }
  const entries = Object.entries(source);
  if (entries.length > MAX_PARAM_KEYS) {
    return null;
  }
  const params: Record<string, string> = {};
  for (const [key, value] of entries) {
    if (!PARAM_KEY_PATTERN.test(key) || typeof value !== 'string' || value.length > MAX_PARAM_LENGTH) {
      return null;
    }
    params[key] = value;
  }
  return params;
}

function normalizeSource(value: unknown): PluginRouteSource | undefined {
  return value === 'web-component' || value === 'module-federation' || value === 'sdk'
    ? value
    : undefined;
}

/**
 * Validates an `op:route-change` detail. `expectedPluginKey` must be the plugin
 * currently mounted by the host.
 */
export function validatePluginRoute(
  payload: unknown,
  expectedPluginKey: string,
): PluginRouteValidation {
  if (!isRecord(payload) || typeof payload['path'] !== 'string' || !payload['path']) {
    return { ok: false, code: 'PLUGIN_ROUTE_PAYLOAD_INVALID', detail: 'path' };
  }

  const rawVersion = payload['version'];
  let version: 1 | 2;
  if (rawVersion === undefined || rawVersion === 1 || rawVersion === '1') {
    version = 1;
  } else if (rawVersion === 2 || rawVersion === '2') {
    version = 2;
  } else {
    return { ok: false, code: 'PLUGIN_ROUTE_PAYLOAD_UNSUPPORTED', detail: 'version' };
  }

  const pluginKey = payload['pluginKey'];
  if (pluginKey !== undefined && pluginKey !== null && pluginKey !== expectedPluginKey) {
    return { ok: false, code: 'PLUGIN_ROUTE_PLUGIN_MISMATCH', detail: 'pluginKey' };
  }

  const split = splitAndValidatePath(payload['path']);
  if (!split) {
    return { ok: false, code: 'PLUGIN_ROUTE_PATH_FORBIDDEN', detail: 'path' };
  }

  let query: Record<string, string> | null = split.query;
  let replaceQuery = split.query !== null;
  if (isOwn(payload, 'query')) {
    const normalized = normalizeQuery(payload['query']);
    if (!normalized) {
      return { ok: false, code: 'PLUGIN_ROUTE_PAYLOAD_INVALID', detail: 'query' };
    }
    query = normalized;
    replaceQuery = payload['replaceQuery'] !== false;
  } else if (isOwn(payload, 'queryParams')) {
    const normalized = normalizeQuery(payload['queryParams']);
    if (!normalized) {
      return { ok: false, code: 'PLUGIN_ROUTE_PAYLOAD_INVALID', detail: 'queryParams' };
    }
    query = normalized;
    replaceQuery = payload['replaceQuery'] !== false;
  } else if (payload['replaceQuery'] === true) {
    // Explicit clear: e.g. closing a drawer.
    query = {};
    replaceQuery = true;
  }

  if (isOwn(payload, 'params')) {
    const params = normalizeParams(payload['params']);
    if (!params) {
      return { ok: false, code: 'PLUGIN_ROUTE_PAYLOAD_INVALID', detail: 'params' };
    }
  }

  const history = payload['history'] === 'replace' ? 'replace' : 'push';
  const source = normalizeSource(payload['source']);

  return {
    ok: true,
    target: { path: split.path, query, replaceQuery, history, version, source },
  };
}

/**
 * Builds the final host URL for a validated target. Query is merged with the
 * current browser query when the plugin did not ask for replacement.
 */
export function buildPluginRouteUrl(
  pluginBasePath: string,
  target: PluginRouteTarget,
  currentQuery: URLSearchParams,
): string {
  const base = pluginBasePath.replace(/\/$/, '');
  const path = target.path === '/' ? base : `${base}${target.path}`;
  let query: URLSearchParams;
  if (target.query === null) {
    query = new URLSearchParams(currentQuery);
  } else if (target.replaceQuery) {
    query = new URLSearchParams(target.query);
  } else {
    query = new URLSearchParams(currentQuery);
    for (const [key, value] of Object.entries(target.query)) {
      query.set(key, value);
    }
  }
  const search = query.toString();
  return search ? `${path}?${search}` : path;
}

/** Flat `path?query` string for shell-level plugin navigation (`op:navigate`). */
export function pluginRouteHref(payload: PluginRouteChangePayload): string {
  const path = payload.path || '/';
  if (path.includes('?')) {
    return path;
  }
  const query = (payload as PluginRouteChangeV2).query ?? (payload as PluginRouteChangeV2).queryParams;
  if (!query) {
    return path;
  }
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== null && value !== undefined) {
      search.set(key, String(value));
    }
  }
  const serialized = search.toString();
  return serialized ? `${path}?${serialized}` : path;
}

/**
 * Emits a v2 `op:route-change` event. Plugin SDK/adapters should prefer this
 * helper so `version`, `source` and `composed` are always correct.
 */
export function emitPluginRouteChange(
  host: HTMLElement,
  payload: Omit<PluginRouteChangeV2, 'version'> & { version?: 2 },
): void {
  const detail: PluginRouteChangeV2 = {
    ...payload,
    version: 2,
    source: payload.source ?? 'sdk',
  };
  host.dispatchEvent(new CustomEvent('op:route-change', {
    bubbles: true,
    composed: true,
    detail,
  }));
}
