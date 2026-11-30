/**
 * Contrast helpers for the Word dark canvas.
 *
 * Document colours come from the .docx (theme colours, direct run colours), so
 * they cannot be tokenised. In dark mode the page background becomes #292929
 * while a run keeps e.g. Word's Heading 1 blue #1f4e79, which is 1.68:1 against
 * that background. Instead of guessing "very dark" hex values, lift the colour
 * just enough to reach the WCAG AA ratio and leave legible colours untouched.
 */
export interface RgbColor {
  r: number;
  g: number;
  b: number;
}

export function parseHexColor(value: string | null | undefined): RgbColor | null {
  if (!value) return null;
  const match = /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(value.trim());
  if (!match) return null;
  const hex = match[1].length === 3
    ? match[1].split('').map((char) => char + char).join('')
    : match[1];
  return {
    r: parseInt(hex.slice(0, 2), 16),
    g: parseInt(hex.slice(2, 4), 16),
    b: parseInt(hex.slice(4, 6), 16),
  };
}

export function rgbToHex(color: RgbColor): string {
  const channel = (value: number): string => Math.max(0, Math.min(255, Math.round(value)))
    .toString(16)
    .padStart(2, '0');
  return `#${channel(color.r)}${channel(color.g)}${channel(color.b)}`;
}

export function relativeLuminance(color: RgbColor): number {
  const linear = (value: number): number => {
    const channel = value / 255;
    return channel <= 0.03928 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4;
  };
  return 0.2126 * linear(color.r) + 0.7152 * linear(color.g) + 0.0722 * linear(color.b);
}

/** WCAG 2.x contrast ratio between two opaque colours (1…21). */
export function contrastRatio(foreground: RgbColor, background: RgbColor): number {
  const a = relativeLuminance(foreground);
  const b = relativeLuminance(background);
  const lighter = Math.max(a, b);
  const darker = Math.min(a, b);
  return (lighter + 0.05) / (darker + 0.05);
}

function mix(from: RgbColor, to: RgbColor, amount: number): RgbColor {
  return {
    r: from.r + (to.r - from.r) * amount,
    g: from.g + (to.g - from.g) * amount,
    b: from.b + (to.b - from.b) * amount,
  };
}

/**
 * Returns `color` unchanged when it already reaches `min` against
 * `background`; otherwise moves it toward white (dark background) or black
 * (light background) in 5 % steps until it does.
 */
export function ensureContrast(color: string, background: string, min = 4.5): string {
  const foreground = parseHexColor(color);
  const backdrop = parseHexColor(background);
  if (!foreground || !backdrop) return color;
  if (contrastRatio(foreground, backdrop) >= min) return color;
  const lighten = relativeLuminance(backdrop) < 0.5;
  const target: RgbColor = lighten ? { r: 255, g: 255, b: 255 } : { r: 0, g: 0, b: 0 };
  for (let step = 1; step <= 20; step++) {
    const candidate = mix(foreground, target, step / 20);
    if (contrastRatio(candidate, backdrop) >= min) return rgbToHex(candidate);
  }
  return lighten ? '#f3f4f6' : '#1f1f1f';
}
