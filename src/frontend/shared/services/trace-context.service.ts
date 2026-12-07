import { Injectable } from '@angular/core';

/**
 * W3C Trace Context (traceparent) for browser -> Core/plugin-runtime requests
 * (Sprint 19 / AC-S19-31).
 *
 * The browser starts the trace: one 32-hex trace id per tab flow (kept in
 * sessionStorage so F5 keeps the same trace), a fresh 16-hex span id per
 * request. The header is the W3C `traceparent` value Quarkus OpenTelemetry
 * consumes to continue the server span:
 *
 *   `00-<32 hex trace_id>-<16 hex span_id>-01`
 *
 * Only opaque ids are ever sent: no token, email, tenant or document content.
 * Plugin UIs run in the same document/origin as the host, so they observe the
 * same sessionStorage trace id and stay in the same trace.
 */
const TRACE_STORAGE_KEY = 'openerp.trace.id';
const TRACE_ID_PATTERN = /^[0-9a-f]{32}$/;
const TRACE_VERSION = '00';
const TRACE_FLAGS_SAMPLED = '01';
const ZERO_TRACE_ID = '0'.repeat(32);
const ZERO_SPAN_ID = '0'.repeat(16);
const TRACE_HEADER = 'traceparent';
const QUERY_ID_HEADER = 'X-Query-Id';
const PLUGIN_KEY_HEADER = 'X-Plugin-Key';
const PLUGIN_RUNTIME_PATTERN = /\/(?:plugins\/runtime|plugins-runtime)\/([a-zA-Z0-9_-]+)/;
const TRACED_PATH_PREFIXES = ['/api/', '/plugins-runtime/'];

type TraceHeaders = Record<string, string>;

function randomHex(length: number): string {
  const bytes = new Uint8Array(Math.ceil(length / 2));
  const cryptoObject = typeof globalThis !== 'undefined' ? globalThis.crypto : undefined;
  if (cryptoObject && typeof cryptoObject.getRandomValues === 'function') {
    cryptoObject.getRandomValues(bytes);
  } else {
    for (let index = 0; index < bytes.length; index += 1) {
      bytes[index] = Math.floor(Math.random() * 256);
    }
  }
  let value = '';
  for (const byte of bytes) {
    value += byte.toString(16).padStart(2, '0');
  }
  return value.slice(0, length);
}

function nonZeroHex(length: number, zeroValue: string): string {
  let value = randomHex(length);
  while (value === zeroValue) {
    value = randomHex(length);
  }
  return value;
}

@Injectable({ providedIn: 'root' })
export class TraceContextService {
  private traceIdValue: string | null = null;

  /** Stable trace id for the current tab flow (F5 keeps it). */
  traceId(): string {
    if (this.traceIdValue) {
      return this.traceIdValue;
    }
    const stored = this.readStoredTraceId();
    this.traceIdValue = stored ?? nonZeroHex(32, ZERO_TRACE_ID);
    this.storeTraceId(this.traceIdValue);
    return this.traceIdValue;
  }

  /** New span id for one request (never reused). */
  spanId(): string {
    return nonZeroHex(16, ZERO_SPAN_ID);
  }

  /** W3C `traceparent` header value for one request. */
  traceparent(): string {
    return `${TRACE_VERSION}-${this.traceId()}-${this.spanId()}-${TRACE_FLAGS_SAMPLED}`;
  }

  /** Per-request correlation id consumed by `RequestTraceFilter`. */
  queryId(): string {
    return `ui-${randomHex(16)}`;
  }

  /**
   * Trade headers for one request. Returns an empty object for static assets
   * and for cross-origin URLs: the Core CORS allowlist does not yet include
   * the trace headers, so never break a cross-origin call (mobile dev).
   */
  headersFor(url: string, body?: unknown): TraceHeaders {
    if (!this.shouldTrace(url)) {
      return {};
    }
    const headers: TraceHeaders = {
      [TRACE_HEADER]: this.traceparent(),
      [QUERY_ID_HEADER]: this.queryId(),
    };
    const pluginKey = this.pluginKeyFor(url, body);
    if (pluginKey) {
      headers[PLUGIN_KEY_HEADER] = pluginKey;
    }
    return headers;
  }

  /** Adds headers only when the caller has not already set them. */
  mergeHeaders(headers: TraceHeaders, url: string, body?: unknown): TraceHeaders {
    const traceHeaders = this.headersFor(url, body);
    for (const [key, value] of Object.entries(traceHeaders)) {
      if (!Object.keys(headers).some((existing) => existing.toLowerCase() === key.toLowerCase())) {
        headers[key] = value;
      }
    }
    return headers;
  }

  /** Only `/api/**` and `/plugins-runtime/**` same-origin calls are traced. */
  private shouldTrace(url: string): boolean {
    if (!url) {
      return false;
    }
    let path = url;
    if (/^https?:\/\//i.test(url)) {
      let parsed: URL;
      try {
        parsed = new URL(url);
      } catch {
        return false;
      }
      if (typeof window !== 'undefined' && parsed.origin !== window.location.origin) {
        return false;
      }
      path = parsed.pathname;
    } else {
      const queryIndex = path.indexOf('?');
      if (queryIndex >= 0) {
        path = path.slice(0, queryIndex);
      }
      if (!path.startsWith('/')) {
        path = `/${path}`;
      }
    }
    return TRACED_PATH_PREFIXES.some((prefix) => path.startsWith(prefix));
  }

  private pluginKeyFor(url: string, body?: unknown): string | null {
    const match = PLUGIN_RUNTIME_PATTERN.exec(url);
    if (match) {
      return match[1];
    }
    if (body && typeof body === 'object' && !(body instanceof FormData)) {
      const pluginKey = (body as Record<string, unknown>)['plugin_key'];
      if (typeof pluginKey === 'string' && pluginKey.trim()) {
        return pluginKey.trim().slice(0, 100);
      }
    }
    return null;
  }

  private readStoredTraceId(): string | null {
    try {
      if (typeof sessionStorage === 'undefined') {
        return null;
      }
      const stored = sessionStorage.getItem(TRACE_STORAGE_KEY);
      return stored && TRACE_ID_PATTERN.test(stored) ? stored : null;
    } catch {
      return null;
    }
  }

  private storeTraceId(traceId: string): void {
    try {
      if (typeof sessionStorage !== 'undefined') {
        sessionStorage.setItem(TRACE_STORAGE_KEY, traceId);
      }
    } catch {
      // Storage can be blocked (privacy mode); the in-memory id still works.
    }
  }
}
