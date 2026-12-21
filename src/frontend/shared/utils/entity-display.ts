/**
 * Canonical display helper for "mã - tên" (BUG-763 / ADR-S13-010 D5).
 * `code` is the stable business key, `name` is the human label. Falls back to
 * the code alone when the name is missing or identical; never emits a UUID or
 * a placeholder.
 */
export function entityLabel(code?: string | null, name?: string | null): string {
  const c = (code ?? '').trim();
  const n = (name ?? '').trim();
  if (!c) {
    return n;
  }
  return n && n !== c ? `${c} - ${n}` : c;
}

/** `mã - tên` with an explicit fallback when both are empty. */
export function entityLabelOr(code: string | null | undefined, name: string | null | undefined, fallback: string): string {
  const label = entityLabel(code, name);
  return label || fallback;
}
