/**
 * Runtime configuration for the office webapp (Sprint 19, FEAT-63).
 *
 * The plugin is served as a standalone Angular application inside the ERP
 * shell, so deployment-specific limits are not build-time constants. A host or
 * deployment can configure them through:
 *
 * - `window.__OPEN_ERP_OFFICE_CONFIG__ = { pdfMaxBytes, fileMaxBytes, pdfWorker, pdfServerFallbackUrl, pdfDecryptUrl }`
 * - meta tags (`open-erp-office-pdf-max-bytes`, `open-erp-office-file-max-bytes`,
 *   `open-erp-office-pdf-worker`, `open-erp-office-pdf-server-url`,
 *   `open-erp-office-pdf-decrypt-url`)
 * - an environment shim exposing `OFFICE_PDF_MAX_BYTES`, `OFFICE_FILE_MAX_BYTES`
 *
 * The 25 MB limit that used to be hardcoded in the component is gone; 100 MB is
 * only the fallback when the deployer does not configure anything.
 */

export const OFFICE_CONFIG_GLOBAL_KEY = '__OPEN_ERP_OFFICE_CONFIG__';
export const OFFICE_PDF_MAX_BYTES_ENV = 'OFFICE_PDF_MAX_BYTES';
export const OFFICE_FILE_MAX_BYTES_ENV = 'OFFICE_FILE_MAX_BYTES';

export const DEFAULT_OFFICE_PDF_MAX_BYTES = 100 * 1024 * 1024;
export const DEFAULT_OFFICE_FILE_MAX_BYTES = 100 * 1024 * 1024;
export const MIN_OFFICE_FILE_BYTES = 1024 * 1024;
export const MAX_OFFICE_FILE_BYTES = 2 * 1024 * 1024 * 1024;

export interface OfficeRuntimeConfig {
  /** Maximum PDF payload accepted for local/ERP open. */
  readonly pdfMaxBytes: number;
  /** Maximum non-PDF office payload accepted for local/ERP open. */
  readonly fileMaxBytes: number;
  /** Allows QA/deployments to force the main-thread renderer. */
  readonly pdfWorkerEnabled: boolean;
  /** Optional server fallback endpoint; null keeps the feature disabled. */
  readonly pdfServerFallbackUrl: string | null;
  /** Optional server-side password decrypt endpoint; null disables it. */
  readonly pdfDecryptUrl: string | null;
}

interface OfficeRuntimeConfigInput {
  readonly pdfMaxBytes?: unknown;
  readonly fileMaxBytes?: unknown;
  readonly pdfWorker?: unknown;
  readonly pdfServerFallbackUrl?: unknown;
  readonly pdfDecryptUrl?: unknown;
}

export interface OfficeConfigSources {
  /** Usually `globalThis`; injectable for Node harnesses. */
  readonly globalScope?: Record<string, unknown>;
  /** Usually the environment shim; injectable for Node harnesses. */
  readonly env?: Record<string, string | undefined>;
  /** Usually a `<meta name="...">` lookup; injectable for Node harnesses. */
  readonly meta?: (name: string) => string | null;
}

export function resolveOfficeRuntimeConfig(sources: OfficeConfigSources = {}): OfficeRuntimeConfig {
  const globalScope = sources.globalScope ?? (globalThis as unknown as Record<string, unknown>);
  const rawConfig = readObject(globalScope[OFFICE_CONFIG_GLOBAL_KEY]);
  const env = sources.env ?? readEnvironment(globalScope);
  const meta = sources.meta ?? readMetaTag;

  const pdfMaxBytes = clampBytes(
    firstDefined(
      rawConfig?.pdfMaxBytes,
      env[OFFICE_PDF_MAX_BYTES_ENV],
      meta('open-erp-office-pdf-max-bytes'),
    ),
    DEFAULT_OFFICE_PDF_MAX_BYTES,
  );
  const fileMaxBytes = clampBytes(
    firstDefined(
      rawConfig?.fileMaxBytes,
      env[OFFICE_FILE_MAX_BYTES_ENV],
      meta('open-erp-office-file-max-bytes'),
    ),
    DEFAULT_OFFICE_FILE_MAX_BYTES,
  );
  const pdfWorkerEnabled = readBoolean(
    firstDefined(rawConfig?.pdfWorker, meta('open-erp-office-pdf-worker')),
    true,
  );
  const serverRaw = firstDefined(rawConfig?.pdfServerFallbackUrl, meta('open-erp-office-pdf-server-url'));
  const pdfServerFallbackUrl = typeof serverRaw === 'string' && serverRaw.trim().length ? serverRaw.trim() : null;
  const decryptRaw = firstDefined(rawConfig?.pdfDecryptUrl, meta('open-erp-office-pdf-decrypt-url'));
  const pdfDecryptUrl = typeof decryptRaw === 'string' && decryptRaw.trim().length ? decryptRaw.trim() : null;

  return { pdfMaxBytes, fileMaxBytes, pdfWorkerEnabled, pdfServerFallbackUrl, pdfDecryptUrl };
}

/** True when the file extension routes to the PDF viewer. */
export function isPdfFileName(fileName: string): boolean {
  return fileName.toLowerCase().endsWith('.pdf');
}

function readObject(value: unknown): OfficeRuntimeConfigInput | null {
  return value && typeof value === 'object' ? value as OfficeRuntimeConfigInput : null;
}

function readEnvironment(globalScope: Record<string, unknown>): Record<string, string | undefined> {
  const processLike = globalScope['process'] as { env?: Record<string, string | undefined> } | undefined;
  return processLike?.env ?? {};
}

function readMetaTag(name: string): string | null {
  if (typeof document === 'undefined') return null;
  const element = document.querySelector(`meta[name="${name}"]`);
  return element?.getAttribute('content') ?? null;
}

function firstDefined(...values: unknown[]): unknown {
  for (const value of values) {
    if (value !== undefined && value !== null && value !== '') return value;
  }
  return undefined;
}

function clampBytes(raw: unknown, fallback: number): number {
  const parsed = typeof raw === 'number' ? raw : typeof raw === 'string' ? Number(raw.trim()) : Number.NaN;
  if (!Number.isFinite(parsed) || parsed <= 0) return fallback;
  return Math.min(MAX_OFFICE_FILE_BYTES, Math.max(MIN_OFFICE_FILE_BYTES, Math.floor(parsed)));
}

function readBoolean(raw: unknown, fallback: boolean): boolean {
  if (typeof raw === 'boolean') return raw;
  if (typeof raw === 'string') {
    const normalized = raw.trim().toLowerCase();
    if (normalized === 'true' || normalized === '1' || normalized === 'yes' || normalized === 'on') return true;
    if (normalized === 'false' || normalized === '0' || normalized === 'no' || normalized === 'off') return false;
  }
  return fallback;
}
