/**
 * PDF font decoding: simple fonts (Type1/TrueType), composite Type0 fonts and
 * ToUnicode CMaps. Glyphs are drawn with CSS system fonts, so this module
 * exposes Unicode text plus glyph advances instead of vector outlines.
 */

import {
  PdfDocument, PdfDict, PdfName, PdfStream, PdfString, PdfValue, decodeTextString, latin1Decode,
} from './pdf-objects';

export interface PdfGlyph {
  code: number;
  text: string;
  /** Glyph advance in text-space units (already divided by 1000). */
  width: number;
  isSpace: boolean;
}

export interface PdfFont {
  family: string;
  bold: boolean;
  italic: boolean;
  /** Ascent/descent in 1/1000 em. */
  ascent: number;
  descent: number;
  codeLength: 1 | 2;
  decode(bytes: Uint8Array): PdfGlyph[];
}

const GLYPH_NAMES: Record<string, string> = {
  space: ' ', exclam: '!', quotedbl: '"', numbersign: '#', dollar: '$', percent: '%',
  ampersand: '&', quotesingle: "'", parenleft: '(', parenright: ')', asterisk: '*',
  plus: '+', comma: ',', hyphen: '-', period: '.', slash: '/', zero: '0', one: '1',
  two: '2', three: '3', four: '4', five: '5', six: '6', seven: '7', eight: '8',
  nine: '9', colon: ':', semicolon: ';', less: '<', equal: '=', greater: '>',
  question: '?', at: '@', bracketleft: '[', backslash: '\\', bracketright: ']',
  asciicircum: '^', underscore: '_', grave: '`', braceleft: '{', bar: '|',
  braceright: '}', asciitilde: '~', exclamdown: '¡', cent: '¢', sterling: '£',
  currency: '¤', yen: '¥', brokenbar: '¦', section: '§', dieresis: '¨',
  copyright: '©', ordfeminine: 'ª', guillemotleft: '«', logicalnot: '¬',
  sfthyphen: '­', registered: '®', macron: '¯', degree: '°', plusminus: '±',
  twosuperior: '²', threesuperior: '³', acute: '´', mu: 'µ', paragraph: '¶',
  periodcentered: '·', cedilla: '¸', onesuperior: '¹', ordmasculine: 'º',
  guillemotright: '»', onequarter: '¼', onehalf: '½', threequarters: '¾',
  questiondown: '¿', AE: 'Æ', Eth: 'Ð', multiply: '×', Oslash: 'Ø', Thorn: 'Þ',
  germandbls: 'ß', ae: 'æ', eth: 'ð', divide: '÷', oslash: 'ø', thorn: 'þ',
  ydieresis: 'ÿ', Ydieresis: 'Ÿ', dotlessi: 'ı', Lslash: 'Ł', lslash: 'ł',
  OE: 'Œ', oe: 'œ', florin: 'ƒ', circumflex: 'ˆ', caron: 'ˇ', breve: '˘',
  dotaccent: '˙', ring: '˚', ogonek: '˛', tilde: '˜', hungarumlaut: '˝',
  endash: '–', emdash: '—', quotesinglbase: '‚', quotedblbase: '„',
  quoteright: '’', quoteleft: '‘', quotedblright: '”', quotedblleft: '“',
  bullet: '•', ellipsis: '…', perthousand: '‰', guilsinglleft: '‹',
  guilsinglright: '›', fraction: '⁄', Euro: '€', trademark: '™', dagger: '†',
  daggerdbl: '‡', notequal: '≠', lessequal: '≤', greaterequal: '≥',
  infinity: '∞', summation: '∑', product: '∏', radical: '√', integral: '∫',
  partialdiff: '∂', lozenge: '◊', minus: '−', approxequal: '≈', Delta: '∆',
  Omega: 'Ω', pi: 'π', fi: 'fi', fl: 'fl', ff: 'ff', ffi: 'ffi', ffl: 'ffl',
  nbspace: ' ', nonbreakingspace: ' ', softhyphen: '­',
  A: 'A', B: 'B', C: 'C', D: 'D', E: 'E', F: 'F', G: 'G', H: 'H', I: 'I',
  J: 'J', K: 'K', L: 'L', M: 'M', N: 'N', O: 'O', P: 'P', Q: 'Q', R: 'R',
  S: 'S', T: 'T', U: 'U', V: 'V', W: 'W', X: 'X', Y: 'Y', Z: 'Z',
  a: 'a', b: 'b', c: 'c', d: 'd', e: 'e', f: 'f', g: 'g', h: 'h', i: 'i',
  j: 'j', k: 'k', l: 'l', m: 'm', n: 'n', o: 'o', p: 'p', q: 'q', r: 'r',
  s: 's', t: 't', u: 'u', v: 'v', w: 'w', x: 'x', y: 'y', z: 'z',
};

let cp1252Decoder: TextDecoder | null = null;
function decodeWinAnsi(byte: number): string {
  if (!cp1252Decoder) cp1252Decoder = new TextDecoder('windows-1252');
  return cp1252Decoder.decode(Uint8Array.of(byte));
}

function glyphNameToUnicode(name: string): string | null {
  if (GLYPH_NAMES[name]) return GLYPH_NAMES[name];
  const uni = /^uni([0-9A-Fa-f]{4,6})$/.exec(name);
  if (uni) {
    const value = parseInt(uni[1], 16);
    return value <= 0x10ffff ? String.fromCodePoint(value) : null;
  }
  const u = /^u([0-9A-Fa-f]{4,6})$/.exec(name);
  if (u) {
    const value = parseInt(u[1], 16);
    return value <= 0x10ffff ? String.fromCodePoint(value) : null;
  }
  if (name.length === 1) return name;
  return null;
}

function hexToUnicode(hex: string): string {
  const clean = hex.replace(/[^0-9A-Fa-f]/g, '');
  if (clean.length % 4 !== 0 && clean.length % 2 === 0) {
    // Some producers emit one-byte destinations; treat as Latin-1 code points.
    let text = '';
    for (let index = 0; index < clean.length; index += 2) text += String.fromCharCode(parseInt(clean.slice(index, index + 2), 16));
    return text;
  }
  let text = '';
  for (let index = 0; index + 3 < clean.length; index += 4) {
    text += String.fromCharCode(parseInt(clean.slice(index, index + 4), 16));
  }
  return text;
}

export function parseToUnicode(bytes: Uint8Array): Map<number, string> {
  const source = latin1Decode(bytes);
  const map = new Map<number, string>();
  const bfchar = /beginbfchar([\s\S]*?)endbfchar/g;
  let section: RegExpExecArray | null;
  while ((section = bfchar.exec(source)) !== null) {
    const pairs = /<\s*([0-9A-Fa-f]+)\s*>\s*<\s*([0-9A-Fa-f\s]*)>/g;
    let pair: RegExpExecArray | null;
    while ((pair = pairs.exec(section[1])) !== null) {
      map.set(parseInt(pair[1], 16), hexToUnicode(pair[2]));
    }
  }
  const bfrange = /beginbfrange([\s\S]*?)endbfrange/g;
  while ((section = bfrange.exec(source)) !== null) {
    const body = section[1];
    const triples = /<\s*([0-9A-Fa-f]+)\s*>\s*<\s*([0-9A-Fa-f]+)\s*>\s*(<\s*[0-9A-Fa-f\s]*\s*>|\[[^\]]*\])/g;
    let triple: RegExpExecArray | null;
    while ((triple = triples.exec(body)) !== null) {
      const low = parseInt(triple[1], 16);
      const high = parseInt(triple[2], 16);
      const destination = triple[3].trim();
      if (destination.startsWith('[')) {
        const items = [...destination.matchAll(/<\s*([0-9A-Fa-f\s]*)>/g)].map((item) => hexToUnicode(item[1]));
        for (let code = low; code <= high && code - low < items.length; code++) map.set(code, items[code - low]);
      } else {
        const text = hexToUnicode(destination.slice(1, -1));
        if (!text) continue;
        const base = text.charCodeAt(text.length - 1);
        const prefix = text.slice(0, -1);
        for (let code = low; code <= high; code++) {
          map.set(code, prefix + String.fromCharCode(base + (code - low)));
        }
      }
    }
  }
  return map;
}

function isName(value: PdfValue | undefined, name: string): boolean {
  return value instanceof PdfName && value.name === name;
}

function fontFlags(dict: PdfDict, descriptor: PdfDict | null, baseFont: string): { bold: boolean; italic: boolean } {
  const flags = descriptor ? dictFlag(descriptor, 'Flags') : 0;
  const bold = Boolean(flags & (1 << 18)) || /bold|black|heavy|semibold|demi/i.test(baseFont);
  const italic = Boolean(flags & (1 << 6)) || /italic|oblique/i.test(baseFont);
  return { bold, italic };
}

function dictFlag(dict: PdfDict, key: string): number {
  const value = dict.get(key);
  return typeof value === 'number' ? value : 0;
}

function familyFor(baseFont: string): string {
  const name = baseFont.replace(/^[A-Z]{6}\+/, '');
  if (/courier|mono|consolas/i.test(name)) return '"Courier New", Courier, monospace';
  if (/times|serif|georgia|garamond|book/i.test(name)) return '"Times New Roman", Times, serif';
  if (/symbol/i.test(name)) return 'Symbol, "Times New Roman", serif';
  if (/zapf|dingbat|wingding/i.test(name)) return '"Segoe UI Symbol", serif';
  return 'Arial, Helvetica, "Segoe UI", sans-serif';
}

function descriptorOf(doc: PdfDocument, fontDict: PdfDict): PdfDict | null {
  return doc.getDict(fontDict, 'FontDescriptor');
}

function simpleWidths(doc: PdfDocument, fontDict: PdfDict, descriptor: PdfDict | null): { first: number; widths: number[]; missing: number } {
  const first = doc.getNumber(fontDict, 'FirstChar', 0);
  const widths = doc.getArray(fontDict, 'Widths').map((value) => (typeof value === 'number' ? value : 0));
  const missing = descriptor ? doc.getNumber(descriptor, 'MissingWidth', 0) : 0;
  return { first, widths, missing };
}

function compositeWidths(doc: PdfDocument, descendant: PdfDict | null): { widths: Map<number, number>; defaultWidth: number } {
  const widths = new Map<number, number>();
  const defaultWidth = descendant ? doc.getNumber(descendant, 'DW', 1000) : 1000;
  if (!descendant) return { widths, defaultWidth };
  const list = doc.getArray(descendant, 'W');
  let index = 0;
  while (index < list.length) {
    const first = doc.resolve(list[index]);
    if (typeof first !== 'number') { index++; continue; }
    const next = doc.resolve(list[index + 1]);
    if (Array.isArray(next)) {
      next.forEach((value, offset) => {
        const width = doc.resolve(value);
        if (typeof width === 'number') widths.set(first + offset, width);
      });
      index += 2;
      continue;
    }
    const last = typeof next === 'number' ? next : first;
    const widthValue = doc.resolve(list[index + 2]);
    const width = typeof widthValue === 'number' ? widthValue : defaultWidth;
    for (let code = first; code <= last && code - first < 65536; code++) widths.set(code, width);
    index += 3;
  }
  return { widths, defaultWidth };
}

function simpleEncoding(doc: PdfDocument, fontDict: PdfDict): Map<number, string> {
  const map = new Map<number, string>();
  const encoding = doc.getDict(fontDict, 'Encoding');
  const differences = encoding ? doc.getArray(encoding, 'Differences') : [];
  let current = 0;
  for (const item of differences) {
    const value = doc.resolve(item);
    if (typeof value === 'number') { current = value; continue; }
    if (value instanceof PdfName) {
      const unicode = glyphNameToUnicode(value.name);
      if (unicode !== null) map.set(current, unicode);
      current++;
    }
  }
  return map;
}

function decodeCmapUnicode(bytes: Uint8Array): Map<number, string> {
  // A predefined CMap (Identity-H, UniGB-UCS2-H...) carries no ToUnicode data.
  // ASCII CMap streams are handled by parseToUnicode when present.
  return parseToUnicode(bytes);
}

export function loadPdfFont(doc: PdfDocument, fontValue: PdfValue | undefined): PdfFont {
  const dict = doc.resolve(fontValue);
  if (!(dict instanceof Map)) return fallbackFont();
  const subtype = doc.getName(dict, 'Subtype') ?? '';
  const baseFont = doc.getName(dict, 'BaseFont') ?? '';
  const descriptor = descriptorOf(doc, dict);
  const { bold, italic } = fontFlags(dict, descriptor, baseFont);
  const family = familyFor(baseFont);
  const ascent = descriptor ? doc.getNumber(descriptor, 'Ascent', 800) : 800;
  const descent = descriptor ? doc.getNumber(descriptor, 'Descent', -200) : -200;
  const toUnicodeValue = doc.resolve(dict.get('ToUnicode'));

  const type0 = subtype === 'Type0';
  const encodingValue = doc.resolve(dict.get('Encoding'));
  const isCidFont = type0 || subtype === 'CIDFontType0' || subtype === 'CIDFontType2';

  if (!isCidFont) {
    const { first, widths, missing } = simpleWidths(doc, fontDictWithDescriptor(dict, descriptor), descriptor);
    const encoding = simpleEncoding(doc, dict);
    return {
      family,
      bold,
      italic,
      ascent,
      descent,
      codeLength: 1,
      decode(bytes: Uint8Array): PdfGlyph[] {
        const glyphs: PdfGlyph[] = [];
        for (const byte of bytes) {
          const text = encoding.get(byte) ?? decodeWinAnsi(byte);
          const width = (widths[byte - first] ?? missing ?? 0) / 1000 || estimateWidth(text);
          glyphs.push({ code: byte, text, width, isSpace: byte === 32 || text === ' ' });
        }
        return glyphs;
      },
    };
  }

  const descendants = doc.getArray(dict, 'DescendantFonts');
  const descendant = descendants.length ? doc.resolve(descendants[0]) : null;
  const descendantDict = descendant instanceof Map ? descendant : null;
  const { widths, defaultWidth } = compositeWidths(doc, descendantDict);
  const descAscent = descendantDict ? doc.getNumber(descendantDict, 'Ascent', ascent) : ascent;
  const descDescent = descendantDict ? doc.getNumber(descendantDict, 'Descent', descent) : descent;
  const encodingDict = encodingValue instanceof Map ? encodingValue : null;
  // Encoding CMaps are normally streams; their codespace is two bytes for the
  // Identity and UCS2 families used by Office documents.
  const codeLength: 1 | 2 = encodingDict ? 2 : 2;
  return {
    family,
    bold,
    italic,
    ascent: descAscent,
    descent: descDescent,
    codeLength,
    decode(bytes: Uint8Array): PdfGlyph[] {
      const glyphs: PdfGlyph[] = [];
      for (let index = 0; index + 1 < bytes.length; index += codeLength) {
        const code = codeLength === 2 ? (bytes[index] << 8) | bytes[index + 1] : bytes[index];
        const text = String.fromCharCode(code);
        const width = (widths.get(code) ?? defaultWidth) / 1000 || estimateWidth(text);
        glyphs.push({ code, text, width, isSpace: code === 32 });
      }
      return glyphs;
    },
  };
}

function fontDictWithDescriptor(source: PdfDict, _descriptor: PdfDict | null): PdfDict {
  return source;
}

/**
 * Asynchronous font loader that pre-decodes the ToUnicode CMap. `loadPdfFont`
 * returns a font without it, which is fine for simple fonts but loses Unicode
 * for composite fonts, so the renderer always uses this entry point.
 */
export async function loadPdfFontAsync(doc: PdfDocument, fontValue: PdfValue | undefined): Promise<PdfFont> {
  const font = loadPdfFont(doc, fontValue);
  const dict = doc.resolve(fontValue);
  if (!(dict instanceof Map)) return font;
  const toUnicodeValue = doc.resolve(dict.get('ToUnicode'));
  if (!(toUnicodeValue instanceof PdfStream)) return font;
  let toUnicode: Map<number, string>;
  try {
    toUnicode = decodeCmapUnicode(await doc.decodeStream(toUnicodeValue));
  } catch {
    return font;
  }
  if (!toUnicode.size) return font;
  const originalDecode = font.decode.bind(font);
  if (font.codeLength === 2) {
    return {
      ...font,
      decode(bytes: Uint8Array): PdfGlyph[] {
        const glyphs = originalDecode(bytes);
        return glyphs.map((glyph) => ({
          ...glyph,
          text: toUnicode.get(glyph.code) ?? glyph.text,
        }));
      },
    };
  }
  return {
    ...font,
    decode(bytes: Uint8Array): PdfGlyph[] {
      const glyphs = originalDecode(bytes);
      return glyphs.map((glyph) => ({
        ...glyph,
        text: toUnicode.get(glyph.code) ?? glyph.text,
      }));
    },
  };
}

export function decodePdfText(value: PdfString | PdfValue): string {
  return value instanceof PdfString ? decodeTextString(value) : '';
}

function estimateWidth(text: string): number {
  if (!text) return 0.5;
  if (text === ' ') return 0.28;
  return /[A-Z0-9]/.test(text) ? 0.62 : 0.5;
}

function fallbackFont(): PdfFont {
  return {
    family: 'Arial, Helvetica, sans-serif',
    bold: false,
    italic: false,
    ascent: 800,
    descent: -200,
    codeLength: 1,
    decode(bytes: Uint8Array): PdfGlyph[] {
      return [...bytes].map((byte) => ({
        code: byte,
        text: decodeWinAnsi(byte),
        width: estimateWidth(decodeWinAnsi(byte)),
        isSpace: byte === 32,
      }));
    },
  };
}

/** Standard-14 fallback for fonts referenced without an embedded descriptor. */
export function standardFontWidth(fontName: string, text: string): number {
  if (/courier/i.test(fontName)) return 0.6;
  if (text === ' ') return 0.278;
  if (/[ilI.,:;'!|]/.test(text)) return 0.28;
  if (/[MW@%]/.test(text)) return 0.9;
  return 0.556;
}

export function isStandardEncoding(name: string): boolean {
  return name === 'WinAnsiEncoding' || name === 'StandardEncoding' || name === 'MacRomanEncoding';
}

export function nameOf(value: PdfValue | undefined): string | null {
  return value instanceof PdfName ? value.name : null;
}
