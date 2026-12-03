/**
 * Pure TypeScript PDF object model and parser (no third-party libraries).
 *
 * Supports classic cross-reference PDFs, cross-reference streams, object
 * streams, the common stream filters (Flate/LZW/ASCIIHex/ASCII85/RunLength)
 * and the page tree with inherited attributes. Rendering lives in
 * `pdf-render.ts`.
 */

import { OfficeBinaryError } from '../binary/magic-bytes';

export class PdfName {
  constructor(readonly name: string) {}
}

export class PdfString {
  constructor(readonly bytes: Uint8Array) {}
}

export class PdfRef {
  constructor(readonly num: number, readonly gen = 0) {}
}

export class PdfStream {
  constructor(readonly dict: PdfDict, readonly raw: Uint8Array) {}
}

export type PdfDict = Map<string, PdfValue>;
export type PdfValue = null | boolean | number | PdfName | PdfString | PdfRef | PdfStream | PdfValue[] | PdfDict;

export type PdfBox = [number, number, number, number];

export interface PdfPage {
  dict: PdfDict;
  resources: PdfDict;
  mediaBox: PdfBox;
  cropBox: PdfBox;
  rotate: number;
  contents: PdfRef[];
}

export interface PdfPageSize {
  widthPt: number;
  heightPt: number;
  widthPx: number;
  heightPx: number;
  rotate: number;
}

const DEFAULT_MEDIA_BOX: PdfBox = [0, 0, 612, 792];
const WHITESPACE = new Set(['\0', '\t', '\n', '\f', '\r', ' ']);

function isWhitespace(char: string): boolean {
  return WHITESPACE.has(char);
}

function isDelimiter(char: string): boolean {
  return char === '(' || char === ')' || char === '<' || char === '>' || char === '[' || char === ']'
    || char === '{' || char === '}' || char === '/' || char === '%';
}

class PdfValueParser {
  constructor(private readonly source: string, public pos: number) {}

  parseValue(): PdfValue {
    this.skipWhitespace();
    const char = this.source[this.pos];
    if (char === undefined) return null;
    if (char === '/') return this.parseName();
    if (char === '(') return this.parseLiteralString();
    if (char === '<' && this.source[this.pos + 1] === '<') return this.parseDict();
    if (char === '<') return this.parseHexString();
    if (char === '[') return this.parseArray();
    if (char === '+' || char === '-' || char === '.' || (char >= '0' && char <= '9')) return this.parseNumberOrRef();
    if (this.source.startsWith('true', this.pos)) { this.pos += 4; return true; }
    if (this.source.startsWith('false', this.pos)) { this.pos += 5; return false; }
    if (this.source.startsWith('null', this.pos)) { this.pos += 4; return null; }
    this.pos++;
    return null;
  }

  skipWhitespace(): void {
    for (;;) {
      while (isWhitespace(this.source[this.pos] ?? '')) this.pos++;
      if (this.source[this.pos] !== '%') return;
      while (this.pos < this.source.length && this.source[this.pos] !== '\n' && this.source[this.pos] !== '\r') this.pos++;
    }
  }

  private parseName(): PdfName {
    this.pos++; // '/'
    let value = '';
    while (this.pos < this.source.length) {
      const char = this.source[this.pos];
      if (isWhitespace(char) || isDelimiter(char)) break;
      if (char === '#') {
        const hex = this.source.slice(this.pos + 1, this.pos + 3);
        if (/^[0-9a-fA-F]{2}$/.test(hex)) {
          value += String.fromCharCode(parseInt(hex, 16));
          this.pos += 3;
          continue;
        }
      }
      value += char;
      this.pos++;
    }
    return new PdfName(value);
  }

  private parseNumber(): number {
    const start = this.pos;
    if (this.source[this.pos] === '+' || this.source[this.pos] === '-') this.pos++;
    while ((this.source[this.pos] ?? '') >= '0' && (this.source[this.pos] ?? '') <= '9') this.pos++;
    if (this.source[this.pos] === '.') {
      this.pos++;
      while ((this.source[this.pos] ?? '') >= '0' && (this.source[this.pos] ?? '') <= '9') this.pos++;
    }
    const value = Number(this.source.slice(start, this.pos));
    return Number.isFinite(value) ? value : 0;
  }

  private parseNumberOrRef(): PdfValue {
    const value = this.parseNumber();
    if (!Number.isInteger(value) || value < 0) return value;
    const afterNumber = this.pos;
    this.skipWhitespace();
    const generationStart = this.pos;
    while ((this.source[this.pos] ?? '') >= '0' && (this.source[this.pos] ?? '') <= '9') this.pos++;
    if (this.pos === generationStart) { this.pos = afterNumber; return value; }
    const generation = Number(this.source.slice(generationStart, this.pos));
    this.skipWhitespace();
    if (this.source[this.pos] === 'R' && !/[A-Za-z0-9]/.test(this.source[this.pos + 1] ?? '')) {
      this.pos++;
      return new PdfRef(value, generation);
    }
    this.pos = afterNumber;
    return value;
  }

  private parseLiteralString(): PdfString {
    this.pos++; // '('
    const bytes: number[] = [];
    let depth = 1;
    while (this.pos < this.source.length && depth > 0) {
      const char = this.source[this.pos++];
      if (char === '\\') {
        const escaped = this.source[this.pos];
        if (escaped === undefined) break;
        this.pos++;
        if (escaped === 'n') bytes.push(10);
        else if (escaped === 'r') bytes.push(13);
        else if (escaped === 't') bytes.push(9);
        else if (escaped === 'b') bytes.push(8);
        else if (escaped === 'f') bytes.push(12);
        else if (escaped === '(' || escaped === ')' || escaped === '\\') bytes.push(escaped.charCodeAt(0));
        else if (escaped === '\r') {
          if (this.source[this.pos] === '\n') this.pos++;
        } else if (escaped === '\n') {
          // line continuation
        } else if (escaped >= '0' && escaped <= '7') {
          let octal = escaped;
          for (let index = 0; index < 2; index++) {
            const next = this.source[this.pos];
            if (next !== undefined && next >= '0' && next <= '7') { octal += next; this.pos++; } else break;
          }
          bytes.push(parseInt(octal, 8) & 0xff);
        } else {
          bytes.push(escaped.charCodeAt(0) & 0xff);
        }
        continue;
      }
      if (char === '(') depth++;
      else if (char === ')') { depth--; if (depth === 0) break; }
      bytes.push(char.charCodeAt(0) & 0xff);
    }
    return new PdfString(Uint8Array.from(bytes));
  }

  private parseHexString(): PdfString {
    this.pos++; // '<'
    let hex = '';
    while (this.pos < this.source.length && this.source[this.pos] !== '>') {
      const char = this.source[this.pos++];
      if (/[0-9a-fA-F]/.test(char)) hex += char;
    }
    this.pos++; // '>'
    if (hex.length % 2) hex += '0';
    const bytes = new Uint8Array(hex.length / 2);
    for (let index = 0; index < bytes.length; index++) bytes[index] = parseInt(hex.slice(index * 2, index * 2 + 2), 16);
    return new PdfString(bytes);
  }

  private parseArray(): PdfValue[] {
    this.pos++; // '['
    const values: PdfValue[] = [];
    for (;;) {
      this.skipWhitespace();
      if (this.source[this.pos] === ']') { this.pos++; break; }
      if (this.pos >= this.source.length) break;
      const before = this.pos;
      values.push(this.parseValue());
      if (this.pos === before) { this.pos++; }
    }
    return values;
  }

  private parseDict(): PdfDict {
    this.pos += 2; // '<<'
    const dict: PdfDict = new Map();
    for (;;) {
      this.skipWhitespace();
      if (this.source.startsWith('>>', this.pos)) { this.pos += 2; break; }
      if (this.pos >= this.source.length) break;
      if (this.source[this.pos] !== '/') { this.pos++; continue; }
      const key = this.parseName().name;
      const before = this.pos;
      const value = this.parseValue();
      dict.set(key, value);
      if (this.pos === before) this.pos++;
    }
    return dict;
  }
}

/** Parse the value that starts at `pos`; `pos` is advanced past it. */
export function parsePdfValue(source: string, pos = 0): { value: PdfValue; pos: number } {
  const parser = new PdfValueParser(source, pos);
  const value = parser.parseValue();
  return { value, pos: parser.pos };
}

function stringToBytes(value: string): Uint8Array {
  const bytes = new Uint8Array(value.length);
  for (let index = 0; index < value.length; index++) bytes[index] = value.charCodeAt(index) & 0xff;
  return bytes;
}

export function latin1Decode(bytes: Uint8Array): string {
  let text = '';
  const chunk = 8192;
  for (let index = 0; index < bytes.length; index += chunk) {
    text += String.fromCharCode(...bytes.subarray(index, index + chunk));
  }
  return text;
}

export function latin1Encode(text: string): Uint8Array {
  const bytes = new Uint8Array(text.length);
  for (let index = 0; index < text.length; index++) bytes[index] = text.charCodeAt(index) & 0xff;
  return bytes;
}

function dictNumber(dict: PdfDict, key: string, fallback: number): number {
  const value = dict.get(key);
  return typeof value === 'number' ? value : fallback;
}

function dictName(dict: PdfDict, key: string): string | null {
  const value = dict.get(key);
  return value instanceof PdfName ? value.name : null;
}

function dictBox(value: PdfValue | undefined): PdfBox | null {
  if (!Array.isArray(value)) return null;
  const numbers = value.filter((item): item is number => typeof item === 'number');
  if (numbers.length < 4) return null;
  const [a, b, c, d] = numbers;
  return [Math.min(a, c), Math.min(b, d), Math.max(a, c), Math.max(b, d)];
}

export class PdfDocument {
  readonly objects: Map<number, PdfValue>;
  readonly pages: PdfPage[];
  readonly trailer: PdfDict;
  private readonly streamCache = new Map<PdfStream, Promise<Uint8Array>>();
  private readonly pageContentCache = new Map<number, Promise<Uint8Array>>();

  private constructor(objects: Map<number, PdfValue>, trailer: PdfDict, pages: PdfPage[]) {
    this.objects = objects;
    this.trailer = trailer;
    this.pages = pages;
  }

  static async open(input: ArrayBuffer | Uint8Array): Promise<PdfDocument> {
    const bytes = input instanceof Uint8Array ? input : new Uint8Array(input);
    if (bytes.length < 5 || latin1Decode(bytes.subarray(0, 5)) !== '%PDF-') {
      throw new OfficeBinaryError('OFFICE_INVALID_MAGIC_BYTES', { extension: 'pdf' });
    }
    const source = latin1Decode(bytes);
    const objects = new Map<number, PdfValue>();
    const objectPattern = /(\d+)\s+(\d+)\s+obj\b/g;
    let cursor = 0;
    while (cursor < source.length) {
      objectPattern.lastIndex = cursor;
      const match = objectPattern.exec(source);
      if (!match) break;
      const objectNumber = Number(match[1]);
      let parsed = parsePdfValue(source, objectPattern.lastIndex);
      let value = parsed.value;
      const parser = new PdfValueParser(source, parsed.pos);
      parser.skipWhitespace();
      if (value instanceof Map && source.startsWith('stream', parser.pos)) {
        parsed = { value: readStreamValue(source, parser.pos, value), pos: streamEndPosition(source, parser.pos) };
        value = parsed.value;
      }
      if (!objects.has(objectNumber)) objects.set(objectNumber, value);
      cursor = Math.max(parsed.pos, objectPattern.lastIndex);
    }

    const documentShell = new PdfDocument(objects, new Map(), []);
    await documentShell.expandObjectStreams();
    const trailer = documentShell.readTrailer(source);
    if (trailer.has('Encrypt')) {
      throw new OfficeBinaryError('OFFICE_ENCRYPTED_FILE_UNSUPPORTED', { extension: 'pdf' });
    }
    const pages = documentShell.collectPages(trailer);
    if (!pages.length) {
      throw new OfficeBinaryError('OFFICE_INVALID_FILE', { extension: 'pdf' });
    }
    return new PdfDocument(objects, trailer, pages);
  }

  resolve(value: PdfValue | undefined): PdfValue {
    let current = value ?? null;
    for (let guard = 0; guard < 32; guard++) {
      if (!(current instanceof PdfRef)) return current;
      current = this.objects.get(current.num) ?? null;
    }
    return null;
  }

  get(dict: PdfDict, key: string): PdfValue {
    return this.resolve(dict.get(key));
  }

  getDict(dict: PdfDict, key: string): PdfDict | null {
    const value = this.get(dict, key);
    return value instanceof Map ? value : null;
  }

  getArray(dict: PdfDict, key: string): PdfValue[] {
    const value = this.get(dict, key);
    return Array.isArray(value) ? value : [];
  }

  getNumber(dict: PdfDict, key: string, fallback = 0): number {
    const value = this.get(dict, key);
    return typeof value === 'number' ? value : fallback;
  }

  getName(dict: PdfDict, key: string): string | null {
    const value = this.get(dict, key);
    return value instanceof PdfName ? value.name : null;
  }

  get streams(): PdfStream[] {
    return [...this.objects.values()].filter((value): value is PdfStream => value instanceof PdfStream);
  }

  get pageCount(): number {
    return this.pages.length;
  }

  getPage(index: number): PdfPage {
    return this.pages[Math.max(0, Math.min(this.pages.length - 1, index))];
  }

  pageSize(index: number): PdfPageSize {
    const page = this.getPage(index);
    const crop = page.cropBox;
    const widthPt = Math.max(1, crop[2] - crop[0]);
    const heightPt = Math.max(1, crop[3] - crop[1]);
    const rotate = ((page.rotate % 360) + 360) % 360;
    const swap = rotate === 90 || rotate === 270;
    const viewWidth = swap ? heightPt : widthPt;
    const viewHeight = swap ? widthPt : heightPt;
    return {
      widthPt: viewWidth,
      heightPt: viewHeight,
      widthPx: (viewWidth * 96) / 72,
      heightPx: (viewHeight * 96) / 72,
      rotate,
    };
  }

  pageContent(index: number): Promise<Uint8Array> {
    const cached = this.pageContentCache.get(index);
    if (cached) {
      this.pageContentCache.delete(index);
      this.pageContentCache.set(index, cached);
      return cached;
    }
    const pending = this.pageContentUncached(index);
    this.pageContentCache.set(index, pending);
    if (this.pageContentCache.size > 16) {
      const oldest = this.pageContentCache.keys().next().value;
      if (oldest !== undefined) this.pageContentCache.delete(oldest);
    }
    return pending;
  }

  private async pageContentUncached(index: number): Promise<Uint8Array> {
    const page = this.getPage(index);
    const chunks: Uint8Array[] = [];
    for (const ref of page.contents) {
      const value = this.objects.get(ref.num);
      if (!(value instanceof PdfStream)) continue;
      try {
        chunks.push(await this.decodeStream(value));
      } catch {
        // A damaged content stream should not take the whole page down.
      }
    }
    const total = chunks.reduce((sum, chunk) => sum + chunk.length + 1, 0);
    const merged = new Uint8Array(total);
    let offset = 0;
    for (const chunk of chunks) {
      merged.set(chunk, offset);
      offset += chunk.length;
      merged[offset++] = 10;
    }
    return merged;
  }

  decodeStream(stream: PdfStream): Promise<Uint8Array> {
    const cached = this.streamCache.get(stream);
    if (cached) return cached;
    const pending = this.decodeStreamUncached(stream);
    this.streamCache.set(stream, pending);
    return pending;
  }

  private async decodeStreamUncached(stream: PdfStream): Promise<Uint8Array> {
    const filters = this.filterList(stream.dict);
    const parms = this.parmList(stream.dict, filters.length);
    let data = stream.raw;
    for (let index = 0; index < filters.length; index++) {
      const filter = filters[index];
      const parm = parms[index];
      if (filter === 'FlateDecode' || filter === 'Fl') {
        data = applyPredictor(await inflate(data), parm);
      } else if (filter === 'LZWDecode' || filter === 'LZW') {
        data = applyPredictor(lzwDecode(data, parm), parm);
      } else if (filter === 'ASCIIHexDecode' || filter === 'AHx') {
        data = asciiHexDecode(data);
      } else if (filter === 'ASCII85Decode' || filter === 'A85') {
        data = ascii85Decode(data);
      } else if (filter === 'RunLengthDecode' || filter === 'RL') {
        data = runLengthDecode(data);
      } else if (filter === 'Crypt') {
        // Identity crypt filter: nothing to do.
      } else {
        // DCTDecode/JPXDecode/CCITTFaxDecode are consumed directly by the image renderer.
        break;
      }
    }
    return data;
  }

  private filterList(dict: PdfDict): string[] {
    const value = this.get(dict, 'Filter');
    const names = Array.isArray(value) ? value : [value];
    return names
      .map((item) => (item instanceof PdfName ? item.name : null))
      .filter((item): item is string => Boolean(item));
  }

  private parmList(dict: PdfDict, count: number): Array<PdfDict | null> {
    const value = this.get(dict, 'DecodeParms') ?? this.get(dict, 'DP');
    if (Array.isArray(value)) {
      return Array.from({ length: count }, (_, index) => {
        const item = value[index];
        return item instanceof Map ? item : null;
      });
    }
    return Array.from({ length: count }, () => (value instanceof Map ? value : null));
  }

  predictorParams(parm: PdfDict | null): { predictor: number; colors: number; bits: number; columns: number } {
    if (!parm) return { predictor: 1, colors: 1, bits: 8, columns: 1 };
    return {
      predictor: this.getNumber(parm, 'Predictor', 1),
      colors: this.getNumber(parm, 'Colors', 1),
      bits: this.getNumber(parm, 'BitsPerComponent', 8),
      columns: this.getNumber(parm, 'Columns', 1),
    };
  }

  private async expandObjectStreams(): Promise<void> {
    for (const stream of this.streams) {
      if (this.getName(stream.dict, 'Type') !== 'ObjStm') continue;
      let decoded: Uint8Array;
      try {
        decoded = await this.decodeStream(stream);
      } catch {
        continue;
      }
      const text = latin1Decode(decoded);
      const count = this.getNumber(stream.dict, 'N', 0);
      const first = this.getNumber(stream.dict, 'First', 0);
      let headerPos = 0;
      const header = new PdfValueParser(text, 0);
      const entries: Array<{ num: number; offset: number }> = [];
      for (let index = 0; index < count; index++) {
        header.skipWhitespace();
        headerPos = header.pos;
        const numberValue = header.parseValue();
        header.skipWhitespace();
        const offsetValue = header.parseValue();
        if (typeof numberValue !== 'number' || typeof offsetValue !== 'number') break;
        entries.push({ num: numberValue, offset: offsetValue });
        headerPos = header.pos;
        if (headerPos <= 0) break;
      }
      for (const entry of entries) {
        if (this.objects.has(entry.num)) continue;
        const parsed = parsePdfValue(text, first + entry.offset);
        this.objects.set(entry.num, parsed.value);
      }
    }
    this.streamCache.clear();
  }

  private readTrailer(source: string): PdfDict {
    const candidates: PdfDict[] = [];
    const pattern = /trailer/g;
    let match: RegExpExecArray | null;
    while ((match = pattern.exec(source)) !== null) {
      const parsed = parsePdfValue(source, match.index + 'trailer'.length);
      if (parsed.value instanceof Map) candidates.push(parsed.value);
    }
    for (const stream of this.streams) {
      if (this.getName(stream.dict, 'Type') === 'XRef' && stream.dict.has('Root')) candidates.push(stream.dict);
    }
    const trailer = candidates.length ? candidates[candidates.length - 1] : new Map<string, PdfValue>();
    if (!trailer.has('Root')) {
      const catalog = this.findCatalog();
      if (catalog) {
        const entry = [...this.objects.entries()].find(([, value]) => value === catalog);
        if (entry) trailer.set('Root', new PdfRef(entry[0]));
      }
    }
    const encrypt = this.resolve(trailer.get('Encrypt'));
    if (encrypt instanceof Map) trailer.set('Encrypt', encrypt);
    return trailer;
  }

  private findCatalog(): PdfDict | null {
    for (const value of this.objects.values()) {
      if (!(value instanceof Map)) continue;
      if (this.getName(value, 'Type') === 'Catalog') return value;
    }
    return null;
  }

  private collectPages(trailer: PdfDict): PdfPage[] {
    const pages: PdfPage[] = [];
    const root = trailer.get('Root');
    const catalog = root instanceof PdfRef ? this.objects.get(root.num) : root;
    const rootDict = catalog instanceof Map ? catalog : this.findCatalog();
    const visited = new Set<PdfDict>();
    const walk = (
      node: PdfValue,
      inherited: { mediaBox: PdfBox; cropBox: PdfBox | null; rotate: number; resources: PdfDict | null },
    ): void => {
      const dict = this.resolve(node);
      if (!(dict instanceof Map) || visited.has(dict)) return;
      visited.add(dict);
      const type = this.getName(dict, 'Type');
      const mediaBox = dictBox(this.get(dict, 'MediaBox')) ?? inherited.mediaBox;
      const cropValue = dictBox(this.get(dict, 'CropBox'));
      const cropBox = cropValue ?? inherited.cropBox;
      const rotate = this.getNumber(dict, 'Rotate', inherited.rotate);
      const resources = this.getDict(dict, 'Resources') ?? inherited.resources;
      if (type === 'Pages') {
        for (const kid of this.getArray(dict, 'Kids')) walk(kid, { mediaBox, cropBox, rotate, resources });
        return;
      }
      if (type === 'Page') {
        const box = cropBox ?? mediaBox;
        pages.push({
          dict,
          resources: resources ?? new Map(),
          mediaBox,
          cropBox: box,
          rotate,
          contents: this.contentRefs(dict),
        });
      }
    };
    if (rootDict) {
      const rootPages = this.get(rootDict, 'Pages');
      walk(rootPages, { mediaBox: DEFAULT_MEDIA_BOX, cropBox: null, rotate: 0, resources: null });
    }
    if (!pages.length) {
      for (const [objectNumber, value] of this.objects.entries()) {
        if (!(value instanceof Map) || this.getName(value, 'Type') !== 'Page') continue;
        const resources = this.getDict(value, 'Resources');
        const mediaBox = dictBox(this.get(value, 'MediaBox')) ?? DEFAULT_MEDIA_BOX;
        const cropBox = dictBox(this.get(value, 'CropBox')) ?? mediaBox;
        pages.push({ dict: value, resources: resources ?? new Map(), mediaBox, cropBox, rotate: this.getNumber(value, 'Rotate', 0), contents: this.contentRefs(value), objectNumber } as PdfPage);
      }
    }
    return pages;
  }

  private contentRefs(dict: PdfDict): PdfRef[] {
    const value = dict.get('Contents');
    const list = Array.isArray(value) ? value : [value];
    return list.filter((item): item is PdfRef => item instanceof PdfRef);
  }
}

function streamEndPosition(source: string, streamKeywordPos: number): number {
  const end = source.indexOf('endstream', streamKeywordPos);
  if (end < 0) return source.length;
  return end + 'endstream'.length;
}

function readStreamValue(source: string, keywordPos: number, dict: PdfDict): PdfStream {
  let start = keywordPos + 'stream'.length;
  if (source[start] === '\r') start++;
  if (source[start] === '\n') start++;
  let length = typeof dict.get('Length') === 'number' ? dict.get('Length') as number : -1;
  let end = start + length;
  if (length < 0 || end > source.length) {
    end = source.indexOf('endstream', start);
    if (end < 0) end = source.length;
    if (source[end - 1] === '\n') end--;
    if (source[end - 1] === '\r') end--;
  }
  return new PdfStream(dict, stringToBytes(source.slice(start, Math.max(start, end))));
}

/* ------------------------------------------------------------------ */
/* Stream filters                                                      */
/* ------------------------------------------------------------------ */

async function inflate(data: Uint8Array): Promise<Uint8Array> {
  let lastError: unknown = null;
  for (const format of ['deflate', 'deflate-raw'] as const) {
    try {
      const stream = new Blob([data as BlobPart]).stream().pipeThrough(new DecompressionStream(format as CompressionFormat));
      return new Uint8Array(await new Response(stream).arrayBuffer());
    } catch (error) {
      lastError = error;
    }
  }
  throw lastError instanceof Error ? lastError : new Error('PDF_INFLATE_FAILED');
}

function applyPredictor(data: Uint8Array, parm: PdfDict | null): Uint8Array {
  const predictor = numberFromDict(parm, 'Predictor', 1);
  if (predictor <= 1) return data;
  const colors = Math.max(1, numberFromDict(parm, 'Colors', 1));
  const bits = Math.max(1, numberFromDict(parm, 'BitsPerComponent', 8));
  const columns = Math.max(1, numberFromDict(parm, 'Columns', 1));
  const bytesPerPixel = Math.max(1, Math.ceil((colors * bits) / 8));
  const rowLength = Math.ceil((colors * columns * bits) / 8);
  if (predictor === 2) {
    const output = new Uint8Array(data);
    if (bits !== 8) return output;
    for (let rowStart = 0; rowStart + rowLength <= output.length; rowStart += rowLength) {
      for (let index = bytesPerPixel; index < rowLength; index++) {
        output[rowStart + index] = (output[rowStart + index] + output[rowStart + index - bytesPerPixel]) & 0xff;
      }
    }
    return output;
  }
  if (predictor < 10) return data;
  const rows = Math.floor(data.length / (rowLength + 1));
  const output = new Uint8Array(rows * rowLength);
  const prior = new Uint8Array(rowLength);
  let inputPos = 0;
  for (let row = 0; row < rows; row++) {
    const filterType = data[inputPos++];
    const current = data.subarray(inputPos, inputPos + rowLength);
    inputPos += rowLength;
    const target = output.subarray(row * rowLength, (row + 1) * rowLength);
    for (let index = 0; index < rowLength; index++) {
      const left = index >= bytesPerPixel ? target[index - bytesPerPixel] : 0;
      const up = prior[index];
      const upLeft = index >= bytesPerPixel ? prior[index - bytesPerPixel] : 0;
      let value = current[index];
      if (filterType === 1) value = (value + left) & 0xff;
      else if (filterType === 2) value = (value + up) & 0xff;
      else if (filterType === 3) value = (value + Math.floor((left + up) / 2)) & 0xff;
      else if (filterType === 4) value = (value + paeth(left, up, upLeft)) & 0xff;
      target[index] = value;
    }
    prior.set(target);
  }
  return output;
}

function paeth(left: number, up: number, upLeft: number): number {
  const estimate = left + up - upLeft;
  const distanceLeft = Math.abs(estimate - left);
  const distanceUp = Math.abs(estimate - up);
  const distanceUpLeft = Math.abs(estimate - upLeft);
  if (distanceLeft <= distanceUp && distanceLeft <= distanceUpLeft) return left;
  return distanceUp <= distanceUpLeft ? up : upLeft;
}

function numberFromDict(dict: PdfDict | null, key: string, fallback: number): number {
  if (!dict) return fallback;
  const value = dict.get(key);
  return typeof value === 'number' ? value : fallback;
}

function asciiHexDecode(data: Uint8Array): Uint8Array {
  let hex = '';
  for (const byte of data) {
    const char = String.fromCharCode(byte);
    if (char === '>') break;
    if (/[0-9a-fA-F]/.test(char)) hex += char;
  }
  if (hex.length % 2) hex += '0';
  const output = new Uint8Array(hex.length / 2);
  for (let index = 0; index < output.length; index++) output[index] = parseInt(hex.slice(index * 2, index * 2 + 2), 16);
  return output;
}

function ascii85Decode(data: Uint8Array): Uint8Array {
  const input = latin1Decode(data).replace(/[\r\n\t ]/g, '');
  const output: number[] = [];
  let index = 0;
  if (input.startsWith('<~')) index = 2;
  const tuples: number[] = [];
  const flush = (count: number): void => {
    if (!count) return;
    let value = 0;
    for (let item = 0; item < 5; item++) value = value * 85 + (item < count ? (tuples[item] ?? 84) : 84);
    const bytes = [(value >>> 24) & 0xff, (value >>> 16) & 0xff, (value >>> 8) & 0xff, value & 0xff];
    for (let item = 0; item < count - 1; item++) output.push(bytes[item]);
    tuples.length = 0;
  };
  for (; index < input.length; index++) {
    const char = input[index];
    if (char === '~') break;
    if (char === 'z' && tuples.length === 0) { output.push(0, 0, 0, 0); continue; }
    const code = char.charCodeAt(0) - 33;
    if (code < 0 || code > 84) continue;
    tuples.push(code);
    if (tuples.length === 5) flush(5);
  }
  flush(tuples.length);
  return Uint8Array.from(output);
}

function runLengthDecode(data: Uint8Array): Uint8Array {
  const output: number[] = [];
  let index = 0;
  while (index < data.length) {
    const length = data[index++];
    if (length === 128) break;
    if (length < 128) {
      for (let item = 0; item <= length && index < data.length; item++) output.push(data[index++]);
    } else {
      const value = data[index++];
      for (let item = 0; item < 257 - length; item++) output.push(value);
    }
  }
  return Uint8Array.from(output);
}

function lzwDecode(data: Uint8Array, parm: PdfDict | null): Uint8Array {
  const earlyChange = parm ? numberFromDict(parm, 'EarlyChange', 1) : 1;
  const output: number[] = [];
  let dictionary: Array<number[]> = [];
  let codeSize = 9;
  const reset = (): void => {
    dictionary = [];
    for (let index = 0; index < 256; index++) dictionary.push([index]);
    dictionary.push([]); // clear
    dictionary.push([]); // end
    codeSize = 9;
  };
  reset();
  let bitBuffer = 0;
  let bitCount = 0;
  let index = 0;
  let previous: number[] | null = null;
  const readCode = (): number | null => {
    while (bitCount < codeSize) {
      if (index >= data.length) return null;
      bitBuffer = (bitBuffer << 8) | data[index++];
      bitCount += 8;
    }
    const code = (bitBuffer >>> (bitCount - codeSize)) & ((1 << codeSize) - 1);
    bitCount -= codeSize;
    bitBuffer &= (1 << bitCount) - 1;
    return code;
  };
  for (;;) {
    const code = readCode();
    if (code === null || code === 257) break;
    if (code === 256) { reset(); previous = null; continue; }
    let entry: number[];
    if (code < dictionary.length && dictionary[code].length) entry = dictionary[code];
    else if (previous) entry = [...previous, previous[0]];
    else break;
    output.push(...entry);
    if (previous) dictionary.push([...previous, entry[0]]);
    previous = entry;
    if (dictionary.length + earlyChange === (1 << codeSize) && codeSize < 12) codeSize++;
  }
  return Uint8Array.from(output);
}

export function decodeTextString(string: PdfString): string {
  const bytes = string.bytes;
  if (bytes.length >= 2 && bytes[0] === 0xfe && bytes[1] === 0xff) {
    let text = '';
    for (let index = 2; index + 1 < bytes.length; index += 2) text += String.fromCharCode((bytes[index] << 8) | bytes[index + 1]);
    return text;
  }
  return latin1Decode(bytes);
}

export function escapePdfName(name: string): string {
  return name.replace(/[#\s()<>[\]{}/%]/g, (char) => `#${char.charCodeAt(0).toString(16).padStart(2, '0')}`);
}
