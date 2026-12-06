/** Display helpers for technical identifiers (never render a raw UUID). */

const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** True when the value is a canonical UUID string. */
export function isUuid(value: string | null | undefined): boolean {
  return UUID_PATTERN.test(String(value ?? ''));
}

/**
 * Deterministic ASCII `kebab-case` fragment for DOM ids built from business keys
 * (e.g. `branch.name` -> `branch-name`). Never returns an empty fragment so
 * `#id` selectors stay valid; dotted keys would otherwise be parsed as classes.
 */
export function safeIdPart(value: string | null | undefined): string {
  const slug = String(value ?? '')
    .toLowerCase()
    .replace(/[^a-z0-9-]+/g, '-')
    .replace(/-+/g, '-')
    .replace(/^-+|-+$/g, '');
  return slug || 'x';
}

export function maskId(value: string | null | undefined, length = 8): string {
  if (!value) {
    return '';
  }
  const text = String(value);
  if (text.length <= length) {
    return text;
  }
  return `${text.slice(0, length)}…`;
}

/** Deterministic, ASCII kebab-case DOM id from a persisted business id. */
export function domId(value: string | null | undefined): string {
  return String(value ?? '')
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

/** `v{n}` label for pinned versions; empty when the value is missing. */
export function versionLabel(value: number | null | undefined): string {
  return value != null ? `v${value}` : '';
}

export function friendlyMime(value: string | null | undefined): string {
  const mime = String(value ?? '').toLowerCase();
  if (mime.includes('png')) return 'PNG';
  if (mime.includes('jpeg') || mime.includes('jpg')) return 'JPEG';
  if (mime.includes('svg')) return 'SVG';
  if (mime.includes('pdf')) return 'PDF';
  return value ? String(value).split('/').pop()?.toUpperCase() ?? String(value) : '';
}

/** Flatten provenance/error objects into readable key/value rows. */
export function readablePairs(value: unknown): Array<{ key: string; value: string }> {
  if (!value || typeof value !== 'object') {
    return [];
  }
  const rows: Array<{ key: string; value: string }> = [];
  for (const [key, item] of Object.entries(value as Record<string, unknown>)) {
    let display: string;
    if (item === null || item === undefined) {
      display = '';
    } else if (Array.isArray(item)) {
      display = item.map((entry) => readableValue(entry)).join(', ');
    } else if (typeof item === 'object') {
      display = readableValue(item);
    } else {
      display = String(item);
    }
    rows.push({ key, value: display });
  }
  return rows;
}

function readableValue(item: unknown): string {
  if (item === null || item === undefined) return '';
  if (typeof item === 'object') {
    const pairs = readablePairs(item);
    return pairs.length ? pairs.map((pair) => `${pair.key}: ${pair.value}`).join('; ') : '';
  }
  return String(item);
}
