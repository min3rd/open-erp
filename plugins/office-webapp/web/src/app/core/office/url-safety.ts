/** Restricts extracted or user-entered document links to safe HTTP(S)/mailto/tel/anchor targets. */
export function sanitizeLinkUrl(raw: string | undefined | null): string | undefined {
  if (!raw) return undefined;
  const trimmed = raw.trim();
  if (!trimmed) return undefined;
  if (trimmed.startsWith('#')) return trimmed;
  // Remove whitespace/control characters that browsers ignore when sniffing URL schemes
  const stripped = trimmed.replace(/[\x00-\x20\u007F]+/g, '');
  if (!stripped) return undefined;
  const schemeMatch = /^([a-zA-Z][a-zA-Z0-9+.-]*):/.exec(stripped);
  if (!schemeMatch) {
    // Disallow scheme-relative "//host" spoofing? Standard relative anchors aren't external links,
    // allow only if no colon or treat as https only when explicitly valid; reject control/script tricks.
    return stripped.startsWith('//') ? undefined : trimmed;
  }
  const scheme = schemeMatch[1].toLowerCase();
  if (scheme === 'http' || scheme === 'https' || scheme === 'mailto' || scheme === 'tel') {
    return trimmed;
  }
  return undefined;
}

/** Escapes all HTML text and attribute delimiter characters (&, <, >, ", '). */
export function escapeHtmlAttr(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

/** Validates a CSS color token to block style-attribute breakouts and CSS expressions. */
export function sanitizeCssColor(value: string | undefined | null): string | null {
  if (!value) return null;
  const trimmed = value.trim();
  if (!trimmed) return null;
  if (/^#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$/.test(trimmed)) return trimmed;
  if (/^rgba?\(\s*\d{1,3}\s*,\s*\d{1,3}\s*,\s*\d{1,3}(?:\s*,\s*(?:0|1|0?\.\d+))?\s*\)$/.test(trimmed)) return trimmed;
  if (/^[a-zA-Z]{3,20}$/.test(trimmed)) return trimmed;
  return null;
}

/** Validates a font family name for inline CSS style output. */
export function sanitizeCssFont(value: string | undefined | null): string | null {
  if (!value) return null;
  const stripped = value.replace(/['"\r\n\t\x00-\x1f\u007f]/g, '').trim();
  if (!stripped || stripped.length > 80) return null;
  if (/^[A-Za-z0-9 _.,-]+$/.test(stripped)) return stripped;
  return null;
}

/** Strips active script/handler/external-use payloads from untrusted SVG image bytes. */
export function sanitizeSvgBytes(bytes: Uint8Array): Uint8Array {
  let svg = new TextDecoder('utf-8', { fatal: false }).decode(bytes);
  svg = svg.replace(/<script\b[^>]*>[\s\S]*?<\/script>/gi, '');
  svg = svg.replace(/<script\b[^>]*\/>/gi, '');
  svg = svg.replace(/<foreignObject\b[^>]*>[\s\S]*?<\/foreignObject>/gi, '');
  svg = svg.replace(/<foreignObject\b[^>]*\/>/gi, '');
  svg = svg.replace(/<(?:iframe|object|embed)\b[^>]*>[\s\S]*?<\/(?:iframe|object|embed)>/gi, '');
  svg = svg.replace(/<(?:iframe|object|embed)\b[^>]*\/>/gi, '');
  svg = svg.replace(/\s+on[a-z]+\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '');
  svg = svg.replace(/\s+(?:xlink:)?href\s*=\s*(["'])\s*(?:javascript:|vbscript:|data:text\/html)[\s\S]*?\1/gi, '');
  svg = svg.replace(/\s+src\s*=\s*(["'])\s*(?:javascript:|vbscript:|data:text\/html)[\s\S]*?\1/gi, '');
  svg = svg.replace(/(<use\b[^>]*?)\s+(?:xlink:)?href\s*=\s*(["'])\s*https?:[^"']*\2/gi, '$1');
  return new TextEncoder().encode(svg);
}
