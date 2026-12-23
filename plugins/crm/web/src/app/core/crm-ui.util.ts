/** Focus + clipboard helpers shared by CRM drawers and context menus. */

export function focusCrmElement(id: string | null | undefined): void {
  if (!id || typeof document === 'undefined') {
    return;
  }
  setTimeout(() => {
    const element = document.getElementById(id);
    if (element instanceof HTMLElement) {
      element.focus();
    }
  }, 0);
}

export function focusFirstCrmError(
  errors: Record<string, string>,
  order: ReadonlyArray<readonly [field: string, elementId: string]>,
): void {
  for (const [field, elementId] of order) {
    if (errors[field]) {
      focusCrmElement(elementId);
      return;
    }
  }
}

export function copyCrmText(value: unknown): void {
  const text = value === null || value === undefined ? '' : String(value).trim();
  if (!text || typeof navigator === 'undefined' || !navigator.clipboard) {
    return;
  }
  try {
    void navigator.clipboard.writeText(text).catch(() => undefined);
  } catch {
    /* clipboard unavailable — non-blocking */
  }
}

/** Generates a non-sensitive idempotency key for create/convert/approve calls. */
export function crmIdempotencyKey(prefix: string): string {
  const random = typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  return `${prefix}-${random}`;
}

/** Converts a `dd/mm/yyyy` or ISO date into an ISO date string (yyyy-mm-dd). */
export function toIsoDate(value: string): string {
  const text = (value ?? '').trim();
  if (!text) {
    return '';
  }
  if (/^\d{4}-\d{2}-\d{2}$/.test(text)) {
    return text;
  }
  const match = /^(\d{1,2})[/-](\d{1,2})[/-](\d{4})$/.exec(text);
  if (!match) {
    return '';
  }
  const day = match[1].padStart(2, '0');
  const month = match[2].padStart(2, '0');
  return `${match[3]}-${month}-${day}`;
}

/** Converts an ISO date/datetime to a `datetime-local` value in local time. */
export function toLocalDateTimeInput(value: unknown): string {
  if (!value) {
    return '';
  }
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  const pad = (num: number): string => String(num).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** Converts a `datetime-local` value into an ISO-8601 instant (or null). */
export function fromLocalDateTimeInput(value: string): string | null {
  const text = (value ?? '').trim();
  if (!text) {
    return null;
  }
  const date = new Date(text);
  if (Number.isNaN(date.getTime())) {
    return null;
  }
  return date.toISOString();
}

/** Trims a form value; returns null for empty strings. */
export function nullIfEmpty(value: string | null | undefined): string | null {
  const text = (value ?? '').trim();
  return text ? text : null;
}

/** Triggers a browser download for an in-memory Blob (authenticated export). */
export function downloadCrmBlob(blob: Blob, filename: string): void {
  if (typeof document === 'undefined' || typeof URL === 'undefined') {
    return;
  }
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  anchor.style.display = 'none';
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  setTimeout(() => URL.revokeObjectURL(url), 0);
}

/** Parses a numeric text into number|null (keeps decimal strings clean). */
export function parseCrmNumberInput(value: string | number | null | undefined): number | null {
  if (value === null || value === undefined) {
    return null;
  }
  const text = String(value).trim();
  if (!text) {
    return null;
  }
  const parsed = Number(text.replace(',', '.'));
  return Number.isFinite(parsed) ? parsed : null;
}
