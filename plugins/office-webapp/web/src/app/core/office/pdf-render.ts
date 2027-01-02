/**
 * Canvas PDF renderer. Interprets page content streams directly (no PDF.js):
 * paths, fills/strokes, text, images, form XObjects, inline images, clipping
 * and the common colour spaces. Text runs are also returned in normalized
 * page coordinates so the UI can build a selectable/searchable text layer.
 */

import {
  PdfDocument, PdfDict, PdfName, PdfRef, PdfStream, PdfString, PdfValue,
  latin1Decode, latin1Encode,
} from './pdf-objects';
import { loadPdfFontAsync, type PdfFont, type PdfGlyph } from './pdf-fonts';

export interface PdfTextRun {
  text: string;
  /** Normalized 0..1 box relative to the displayed page. */
  x: number;
  y: number;
  width: number;
  height: number;
  /** Font size as a fraction of the displayed page height. */
  fontSize: number;
  /** Clockwise rotation in radians. */
  angle: number;
  fontFamily: string;
  bold: boolean;
  italic: boolean;
  color: string;
  index: number;
}

export interface PdfRenderResult {
  widthPx: number;
  heightPx: number;
  textRuns: PdfTextRun[];
  hasText: boolean;
}

/**
 * Canvas target shared by the main-thread renderer and the PDF worker.
 * `OffscreenCanvas` exists in dedicated workers; the DOM canvas is used by the
 * legacy fallback path and by the visible viewer.
 */
export type PdfCanvasTarget = HTMLCanvasElement | OffscreenCanvas;

/**
 * Structural context type covering the 2D APIs used by this renderer. Both
 * `CanvasRenderingContext2D` and `OffscreenCanvasRenderingContext2D` implement
 * this surface, which lets the same content interpreter run in a worker.
 */
export type PdfCanvas2DContext = CanvasRenderingContext2D | OffscreenCanvasRenderingContext2D;

/** Creates the correct canvas type for the current environment. */
export function createPdfCanvas(width: number, height: number): PdfCanvasTarget {
  if (typeof document !== 'undefined') {
    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    return canvas;
  }
  return new OffscreenCanvas(width, height);
}

interface Matrix {
  a: number; b: number; c: number; d: number; e: number; f: number;
}

const IDENTITY: Matrix = { a: 1, b: 0, c: 0, d: 1, e: 0, f: 0 };

function multiply(first: Matrix, second: Matrix): Matrix {
  return {
    a: first.a * second.a + first.b * second.c,
    b: first.a * second.b + first.b * second.d,
    c: first.c * second.a + first.d * second.c,
    d: first.c * second.b + first.d * second.d,
    e: first.e * second.a + first.f * second.c + second.e,
    f: first.e * second.b + first.f * second.d + second.f,
  };
}

function translate(x: number, y: number): Matrix {
  return { a: 1, b: 0, c: 0, d: 1, e: x, f: y };
}

function applyMatrix(matrix: Matrix, x: number, y: number): { x: number; y: number } {
  return { x: matrix.a * x + matrix.c * y + matrix.e, y: matrix.b * x + matrix.d * y + matrix.f };
}

interface GraphicsState {
  ctm: Matrix;
  fill: string;
  stroke: string;
  lineWidth: number;
  lineCap: CanvasLineCap;
  lineJoin: CanvasLineJoin;
  miterLimit: number;
  dash: number[];
  dashPhase: number;
  fillAlpha: number;
  strokeAlpha: number;
  font: PdfFont | null;
  fontSize: number;
  charSpacing: number;
  wordSpacing: number;
  hScale: number;
  leading: number;
  rise: number;
  renderMode: number;
  textMatrix: Matrix;
  textLineMatrix: Matrix;
  clipPending: boolean;
  clipEvenOdd: boolean;
}

function initialGraphicsState(ctm: Matrix): GraphicsState {
  return {
    ctm,
    fill: '#000000',
    stroke: '#000000',
    lineWidth: 1,
    lineCap: 'butt',
    lineJoin: 'miter',
    miterLimit: 10,
    dash: [],
    dashPhase: 0,
    fillAlpha: 1,
    strokeAlpha: 1,
    font: null,
    fontSize: 0,
    charSpacing: 0,
    wordSpacing: 0,
    hScale: 1,
    leading: 0,
    rise: 0,
    renderMode: 0,
    textMatrix: { ...IDENTITY },
    textLineMatrix: { ...IDENTITY },
    clipPending: false,
    clipEvenOdd: false,
  };
}

interface Token {
  kind: 'value' | 'op';
  value: PdfValue | string;
}

class ContentLexer {
  constructor(private readonly source: string, public pos = 0) {}

  next(): Token | null {
    for (;;) {
      while (this.pos < this.source.length && isPdfSpace(this.source[this.pos])) this.pos++;
      if (this.source[this.pos] !== '%') break;
      while (this.pos < this.source.length && this.source[this.pos] !== '\n' && this.source[this.pos] !== '\r') this.pos++;
    }
    if (this.pos >= this.source.length) return null;
    const char = this.source[this.pos];
    if (char === '[' || char === '<' || char === '(' || char === '/' || char === '+' || char === '-'
      || char === '.' || (char >= '0' && char <= '9') || (char === '<' && this.source[this.pos + 1] === '<')) {
      const parsed = parseContentValue(this.source, this.pos);
      this.pos = parsed.pos;
      return { kind: 'value', value: parsed.value };
    }
    if (char === "'" || char === '"') {
      this.pos++;
      return { kind: 'op', value: char };
    }
    const start = this.pos;
    while (this.pos < this.source.length && !isPdfSpace(this.source[this.pos]) && !isPdfDelimiter(this.source[this.pos])) this.pos++;
    if (this.pos === start) { this.pos++; return this.next(); }
    return { kind: 'op', value: this.source.slice(start, this.pos) };
  }

  /** Reads the inline-image dictionary up to the `ID` operator. */
  readInlineImage(): { dict: PdfDict; data: Uint8Array } {
    const dict: PdfDict = new Map();
    for (;;) {
      const key = this.next();
      if (!key) return { dict, data: new Uint8Array() };
      if (key.kind === 'op' && key.value === 'ID') break;
      if (key.kind === 'op' && key.value === 'EI') return { dict, data: new Uint8Array() };
      if (key.kind !== 'value' || !(key.value instanceof PdfName)) continue;
      const value = this.next();
      if (!value || value.kind !== 'value') continue;
      dict.set(key.value.name, value.value as PdfValue);
    }
    let start = this.pos;
    while (start < this.source.length && isPdfSpace(this.source[start])) start++;
    let end = start;
    while (end < this.source.length) {
      if (this.source[end] === 'E' && this.source[end + 1] === 'I'
        && (end === start || isPdfSpace(this.source[end - 1]))) {
        break;
      }
      end++;
    }
    const data = latin1Encode(this.source.slice(start, end));
    this.pos = Math.min(this.source.length, end + 2);
    return { dict, data };
  }
}

function isPdfSpace(char: string | undefined): boolean {
  return char === undefined ? true : char === '\0' || char === '\t' || char === '\n' || char === '\f' || char === '\r' || char === ' ';
}

function isPdfDelimiter(char: string): boolean {
  return char === '(' || char === ')' || char === '<' || char === '>' || char === '[' || char === ']'
    || char === '{' || char === '}' || char === '/' || char === '%';
}

/** Minimal value parser for content streams (reuses no dictionary refs). */
function parseContentValue(source: string, pos: number): { value: PdfValue; pos: number } {
  const char = source[pos];
  if (char === '/') {
    let end = pos + 1;
    let name = '';
    while (end < source.length && !isPdfSpace(source[end]) && !isPdfDelimiter(source[end])) {
      if (source[end] === '#' && /^[0-9a-fA-F]{2}$/.test(source.slice(end + 1, end + 3))) {
        name += String.fromCharCode(parseInt(source.slice(end + 1, end + 3), 16));
        end += 3;
        continue;
      }
      name += source[end++];
    }
    return { value: new PdfName(name), pos: end };
  }
  if (char === '(') {
    const bytes: number[] = [];
    let depth = 1;
    let index = pos + 1;
    while (index < source.length && depth > 0) {
      const current = source[index++];
      if (current === '\\') {
        const escaped = source[index++];
        if (escaped === 'n') bytes.push(10);
        else if (escaped === 'r') bytes.push(13);
        else if (escaped === 't') bytes.push(9);
        else if (escaped === 'b') bytes.push(8);
        else if (escaped === 'f') bytes.push(12);
        else if (escaped === '\r') { if (source[index] === '\n') index++; }
        else if (escaped === '\n') { /* continuation */ }
        else if (escaped >= '0' && escaped <= '7') {
          let octal = escaped;
          for (let extra = 0; extra < 2; extra++) {
            if (source[index] >= '0' && source[index] <= '7') octal += source[index++];
            else break;
          }
          bytes.push(parseInt(octal, 8) & 0xff);
        } else bytes.push((escaped ?? '').charCodeAt(0) & 0xff);
        continue;
      }
      if (current === '(') depth++;
      else if (current === ')') { depth--; if (depth === 0) break; }
      bytes.push(current.charCodeAt(0) & 0xff);
    }
    return { value: new PdfString(Uint8Array.from(bytes)), pos: index };
  }
  if (char === '<' && source[pos + 1] === '<') {
    const dict: PdfDict = new Map();
    let index = pos + 2;
    for (;;) {
      while (index < source.length && isPdfSpace(source[index])) index++;
      if (source.startsWith('>>', index)) { index += 2; break; }
      if (source[index] !== '/') { index++; continue; }
      const key = parseContentValue(source, index);
      if (!(key.value instanceof PdfName)) { index = key.pos; continue; }
      const value = parseContentValue(source, key.pos);
      dict.set(key.value.name, value.value);
      index = value.pos;
    }
    return { value: dict, pos: index };
  }
  if (char === '<') {
    let index = pos + 1;
    let hex = '';
    while (index < source.length && source[index] !== '>') {
      if (/[0-9A-Fa-f]/.test(source[index])) hex += source[index];
      index++;
    }
    if (hex.length % 2) hex += '0';
    const bytes = new Uint8Array(hex.length / 2);
    for (let item = 0; item < bytes.length; item++) bytes[item] = parseInt(hex.slice(item * 2, item * 2 + 2), 16);
    return { value: new PdfString(bytes), pos: index + 1 };
  }
  if (char === '[') {
    const values: PdfValue[] = [];
    let index = pos + 1;
    for (;;) {
      while (index < source.length && isPdfSpace(source[index])) index++;
      if (source[index] === ']') { index++; break; }
      if (index >= source.length) break;
      const parsed = parseContentValue(source, index);
      values.push(parsed.value);
      index = parsed.pos;
    }
    return { value: values, pos: index };
  }
  if (source.startsWith('true', pos)) return { value: true, pos: pos + 4 };
  if (source.startsWith('false', pos)) return { value: false, pos: pos + 5 };
  if (source.startsWith('null', pos)) return { value: null, pos: pos + 4 };
  const match = /^[+-]?(?:\d+\.?\d*|\.\d+)/.exec(source.slice(pos));
  if (match) return { value: Number(match[0]), pos: pos + match[0].length };
  return { value: null, pos: pos + 1 };
}

interface ColorSpace {
  kind: 'gray' | 'rgb' | 'cmyk' | 'indexed' | 'pattern';
  components: number;
  base?: ColorSpace;
  lookup?: Uint8Array;
  highValue?: number;
}

const DEVICE_GRAY: ColorSpace = { kind: 'gray', components: 1 };
const DEVICE_RGB: ColorSpace = { kind: 'rgb', components: 3 };
const DEVICE_CMYK: ColorSpace = { kind: 'cmyk', components: 4 };
const PATTERN_SPACE: ColorSpace = { kind: 'pattern', components: 0 };

interface ImageAsset {
  source: CanvasImageSource;
  width: number;
  height: number;
  data?: Uint8ClampedArray;
}

/** Renders one PDF page. Safe to reuse across pages and zoom changes. */
export class PdfPageRenderer {
  private readonly fontCache = new Map<PdfDict, Promise<PdfFont>>();
  private readonly imageCache = new Map<PdfStream, Promise<ImageAsset | null>>();
  private readonly resourceCache = new Map<PdfDict, PdfDict>();

  constructor(private readonly doc: PdfDocument) {}

  async render(pageIndex: number, canvas: PdfCanvasTarget, cssWidth: number, devicePixelRatio = 1, rotationOffset = 0): Promise<PdfRenderResult> {
    const page = this.doc.getPage(pageIndex);
    const rotate = (((page.rotate + rotationOffset) % 360) + 360) % 360;
    const box = page.cropBox;
    const boxWidth = Math.max(1, box[2] - box[0]);
    const boxHeight = Math.max(1, box[3] - box[1]);
    const swap = rotate === 90 || rotate === 270;
    const viewWidthPt = swap ? boxHeight : boxWidth;
    const viewHeightPt = swap ? boxWidth : boxHeight;
    const width = Math.max(32, Math.round(cssWidth));
    const height = Math.max(32, Math.round((width * viewHeightPt) / viewWidthPt));
    const dpr = Math.max(1, Math.min(4, devicePixelRatio || 1));
    canvas.width = Math.round(width * dpr);
    canvas.height = Math.round(height * dpr);
    const context = (canvas as HTMLCanvasElement).getContext('2d', { alpha: false }) as PdfCanvas2DContext | null;
    if (!context) return { widthPx: width, heightPx: height, textRuns: [], hasText: false };
    context.save();
    context.setTransform(1, 0, 0, 1, 0, 0);
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.restore();
    const scale = canvas.width / (swap ? boxHeight : boxWidth);
    const base = this.baseMatrix(rotate, box, scale);
    const state = initialGraphicsState(base);
    const runs: PdfTextRun[] = [];
    const resources = this.pageResources(page.resources);
    await this.interpret(await this.doc.pageContent(pageIndex), resources, context, state, runs, canvas.width, canvas.height, 0);
    return { widthPx: width, heightPx: height, textRuns: runs, hasText: runs.length > 0 };
  }

  async renderThumbnail(pageIndex: number, targetWidth = 96): Promise<string> {
    const canvas = createPdfCanvas(Math.max(1, targetWidth), 1);
    await this.render(pageIndex, canvas, targetWidth, 1);
    if (!('toDataURL' in canvas)) {
      // Offscreen thumbnails are produced by the worker through
      // transferToImageBitmap/convertToBlob, not by this DOM-only helper.
      throw new Error('OFFICE_PDF_RENDER_FAILED');
    }
    return canvas.toDataURL('image/png');
  }

  /** Extracts positioned runs without touching a canvas (used for search). */
  async collectText(pageIndex: number): Promise<PdfTextRun[]> {
    const page = this.doc.getPage(pageIndex);
    const size = this.doc.pageSize(pageIndex);
    const widthPx = Math.max(1, Math.round(size.widthPx));
    const heightPx = Math.max(1, Math.round(size.heightPx));
    const runs: PdfTextRun[] = [];
    const rotate = ((page.rotate % 360) + 360) % 360;
    const swap = rotate === 90 || rotate === 270;
    const box = page.cropBox;
    const boxWidth = Math.max(1, box[2] - box[0]);
    const boxHeight = Math.max(1, box[3] - box[1]);
    const scale = widthPx / (swap ? boxHeight : boxWidth);
    const state = initialGraphicsState(this.baseMatrix(rotate, box, scale));
    const resources = this.pageResources(page.resources);
    await this.interpret(await this.doc.pageContent(pageIndex), resources, null, state, runs, widthPx, heightPx, 0);
    return runs;
  }

  /** Plain-text extraction in reading order. */
  async pageText(pageIndex: number): Promise<string> {
    const runs = await this.collectText(pageIndex);
    const lines: string[] = [];
    let current = '';
    let lastY: number | null = null;
    let lastBottom = 0;
    for (const run of runs) {
      if (!run.text.trim()) continue;
      if (lastY !== null && Math.abs(run.y - lastY) > Math.max(0.004, run.height * 0.6)) {
        if (current.trim()) lines.push(current.trim());
        current = '';
      }
      current += (current ? ' ' : '') + run.text;
      lastY = run.y;
      lastBottom = Math.max(lastBottom, run.y + run.height);
    }
    if (current.trim()) lines.push(current.trim());
    void lastBottom;
    return lines.join('\n');
  }

  private baseMatrix(rotate: number, box: [number, number, number, number], scale: number): Matrix {
    const [x0, y0, x1, y1] = box;
    if (rotate === 90) return { a: 0, b: scale, c: scale, d: 0, e: -y0 * scale, f: -x0 * scale };
    if (rotate === 180) return { a: -scale, b: 0, c: 0, d: scale, e: x1 * scale, f: -y0 * scale };
    if (rotate === 270) return { a: 0, b: -scale, c: -scale, d: 0, e: y1 * scale, f: x1 * scale };
    return { a: scale, b: 0, c: 0, d: -scale, e: -x0 * scale, f: y1 * scale };
  }

  private pageResources(resources: PdfDict): PdfDict {
    const cached = this.resourceCache.get(resources);
    if (cached) return cached;
    this.resourceCache.set(resources, resources);
    return resources;
  }

  private async interpret(
    content: Uint8Array,
    resources: PdfDict,
    context: PdfCanvas2DContext | null,
    initialState: GraphicsState,
    runs: PdfTextRun[],
    widthPx: number,
    heightPx: number,
    depth: number,
  ): Promise<void> {
    if (depth > 8) return;
    const lexer = new ContentLexer(latin1Decode(content));
    let state = initialState;
    const stack: GraphicsState[] = [];
    const operands: PdfValue[] = [];
    const path = createPathCollector();

    for (;;) {
      const token = lexer.next();
      if (!token) break;
      if (token.kind === 'value') {
        operands.push(token.value as PdfValue);
        continue;
      }
      const operator = token.value as string;
      if (operator === 'BI') {
        const inline = lexer.readInlineImage();
        await this.drawInlineImage(inline.dict, inline.data, resources, context, state);
        operands.length = 0;
        continue;
      }
      try {
        switch (operator) {
          case 'q':
            stack.push(cloneState(state));
            context?.save();
            break;
          case 'Q':
            state = stack.pop() ?? state;
            context?.restore();
            break;
          case 'cm': {
            const matrix = matrixFromOperands(operands);
            if (matrix) state.ctm = multiply(matrix, state.ctm);
            break;
          }
          case 'w': state.lineWidth = numberOperand(operands, 0, 1); break;
          case 'J': state.lineCap = capFor(numberOperand(operands, 0, 0)); break;
          case 'j': state.lineJoin = joinFor(numberOperand(operands, 0, 0)); break;
          case 'M': state.miterLimit = numberOperand(operands, 0, 10); break;
          case 'd': {
            const values = arrayOperand(operands, 0);
            state.dash = values.filter((value): value is number => typeof value === 'number');
            state.dashPhase = numberOperand(operands, 1, 0);
            break;
          }
          case 'ri':
          case 'i':
          case 'gs':
            this.applyExtGState(operands, resources, state);
            break;
          case 'G': state.stroke = grayColor(numberOperand(operands, 0, 0)); break;
          case 'g': state.fill = grayColor(numberOperand(operands, 0, 0)); break;
          case 'RG': state.stroke = rgbColor(operands); break;
          case 'rg': state.fill = rgbColor(operands); break;
          case 'K': state.stroke = cmykColor(operands); break;
          case 'k': state.fill = cmykColor(operands); break;
          case 'CS':
          case 'cs': this.setColorSpace(operands, resources, state, operator === 'CS'); break;
          case 'SC':
          case 'SCN':
          case 'sc':
          case 'scn': this.setColor(operands, resources, state, operator === operator.toUpperCase()); break;
          case 'm': {
            const point = applyMatrix(state.ctm, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            path.moveTo(point.x, point.y);
            break;
          }
          case 'l': {
            const point = applyMatrix(state.ctm, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            path.lineTo(point.x, point.y);
            break;
          }
          case 'c': {
            const c1 = applyMatrix(state.ctm, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            const c2 = applyMatrix(state.ctm, numberOperand(operands, 2, 0), numberOperand(operands, 3, 0));
            const to = applyMatrix(state.ctm, numberOperand(operands, 4, 0), numberOperand(operands, 5, 0));
            path.curveTo(c1.x, c1.y, c2.x, c2.y, to.x, to.y);
            break;
          }
          case 'v': {
            const c2 = applyMatrix(state.ctm, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            const to = applyMatrix(state.ctm, numberOperand(operands, 2, 0), numberOperand(operands, 3, 0));
            path.curveToSameStart(c2.x, c2.y, to.x, to.y);
            break;
          }
          case 'y': {
            const c1 = applyMatrix(state.ctm, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            const to = applyMatrix(state.ctm, numberOperand(operands, 2, 0), numberOperand(operands, 3, 0));
            path.curveTo(c1.x, c1.y, to.x, to.y, to.x, to.y);
            break;
          }
          case 'h': path.close(); break;
          case 're': {
            const x = numberOperand(operands, 0, 0);
            const y = numberOperand(operands, 1, 0);
            const width = numberOperand(operands, 2, 0);
            const height = numberOperand(operands, 3, 0);
            const corners = [
              applyMatrix(state.ctm, x, y),
              applyMatrix(state.ctm, x + width, y),
              applyMatrix(state.ctm, x + width, y + height),
              applyMatrix(state.ctm, x, y + height),
            ];
            path.polygon(corners);
            break;
          }
          case 'W': state.clipPending = true; state.clipEvenOdd = false; break;
          case 'W*': state.clipPending = true; state.clipEvenOdd = true; break;
          case 'S': this.paintPath(context, state, path, 'stroke', false); path.reset(); break;
          case 's': path.close(); this.paintPath(context, state, path, 'stroke', false); path.reset(); break;
          case 'f':
          case 'F': this.paintPath(context, state, path, 'fill', false); path.reset(); break;
          case 'f*': this.paintPath(context, state, path, 'fill', true); path.reset(); break;
          case 'B': this.paintPath(context, state, path, 'both', false); path.reset(); break;
          case 'B*': this.paintPath(context, state, path, 'both', true); path.reset(); break;
          case 'b': path.close(); this.paintPath(context, state, path, 'both', false); path.reset(); break;
          case 'b*': path.close(); this.paintPath(context, state, path, 'both', true); path.reset(); break;
          case 'n':
            if (state.clipPending && context) {
              context.setTransform(1, 0, 0, 1, 0, 0);
              context.clip(path.path2d(), state.clipEvenOdd ? 'evenodd' : 'nonzero');
            }
            path.reset();
            state.clipPending = false;
            break;
          case 'BT':
            state.textMatrix = { ...IDENTITY };
            state.textLineMatrix = { ...IDENTITY };
            break;
          case 'ET':
            break;
          case 'BMC':
          case 'BDC':
          case 'EMC':
          case 'MP':
          case 'DP':
            break;
          case 'Tf':
            state.font = await this.fontFor(operands, resources);
            state.fontSize = numberOperand(operands, 1, 0);
            break;
          case 'Tc': state.charSpacing = numberOperand(operands, 0, 0); break;
          case 'Tw': state.wordSpacing = numberOperand(operands, 0, 0); break;
          case 'Tz': state.hScale = numberOperand(operands, 0, 100) / 100; break;
          case 'TL': state.leading = numberOperand(operands, 0, 0); break;
          case 'Ts': state.rise = numberOperand(operands, 0, 0); break;
          case 'Tr': state.renderMode = numberOperand(operands, 0, 0); break;
          case 'Td':
            this.moveText(state, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            break;
          case 'TD':
            state.leading = -numberOperand(operands, 1, 0);
            this.moveText(state, numberOperand(operands, 0, 0), numberOperand(operands, 1, 0));
            break;
          case 'Tm': {
            const matrix = matrixFromOperands(operands);
            if (matrix) {
              state.textMatrix = matrix;
              state.textLineMatrix = matrix;
            }
            break;
          }
          case 'T*':
            this.moveText(state, 0, -state.leading);
            break;
          case 'Tj':
            this.showText(stringOperand(operands, 0), state, runs, context, widthPx, heightPx);
            break;
          case "'":
            this.moveText(state, 0, -state.leading);
            this.showText(stringOperand(operands, 0), state, runs, context, widthPx, heightPx);
            break;
          case '"':
            state.wordSpacing = numberOperand(operands, 0, 0);
            state.charSpacing = numberOperand(operands, 1, 0);
            this.moveText(state, 0, -state.leading);
            this.showText(stringOperand(operands, 2), state, runs, context, widthPx, heightPx);
            break;
          case 'TJ': {
            const values = arrayOperand(operands, 0);
            for (const value of values) {
              if (typeof value === 'string') {
                this.showText(value, state, runs, context, widthPx, heightPx);
              } else if (value instanceof PdfString) {
                this.showText(value, state, runs, context, widthPx, heightPx);
              } else if (typeof value === 'number') {
                this.advanceText(state, (-value / 1000) * state.fontSize * state.hScale);
              }
            }
            break;
          }
          case 'Do': {
            const name = operands[0];
            if (name instanceof PdfName) {
              await this.drawXObject(name.name, resources, context, state, runs, widthPx, heightPx, depth + 1);
            }
            break;
          }
          case 'sh': {
            const name = operands[0];
            if (name instanceof PdfName && context) {
              this.drawShading(name.name, resources, context, state, widthPx, heightPx);
            }
            break;
          }
          default:
            break;
        }
      } catch {
        // Keep rendering the rest of the page when a single operator is invalid.
      }
      operands.length = 0;
    }
  }

  private moveText(state: GraphicsState, tx: number, ty: number): void {
    state.textLineMatrix = multiply(translate(tx, ty), state.textLineMatrix);
    state.textMatrix = state.textLineMatrix;
  }

  private advanceText(state: GraphicsState, amount: number): void {
    state.textMatrix = multiply(translate(amount, 0), state.textMatrix);
  }

  private showText(
    value: PdfValue,
    state: GraphicsState,
    runs: PdfTextRun[],
    context: PdfCanvas2DContext | null,
    widthPx: number,
    heightPx: number,
  ): void {
    const string = value instanceof PdfString ? value : null;
    if (!string) return;
    const font = state.font ?? FALLBACK_RENDER_FONT;
    const fontSize = state.fontSize || 12;
    const glyphs = font.decode(string.bytes);
    if (!glyphs.length) return;
    const text = glyphs.map((glyph) => glyph.text).join('');
    let advance = 0;
    for (const glyph of glyphs) {
      advance += glyph.width * fontSize + state.charSpacing + (glyph.isSpace ? state.wordSpacing : 0);
    }
    advance *= state.hScale;
    const matrix = multiply(state.textMatrix, state.ctm);
    const scaleX = Math.hypot(matrix.a, matrix.b);
    const scaleY = Math.hypot(matrix.c, matrix.d);
    const angle = Math.atan2(matrix.b, matrix.a);
    const ascent = (font.ascent / 1000) * fontSize;
    const descent = (font.descent / 1000) * fontSize;
    const widthDevice = advance * scaleX;
    const ascentDevice = ascent * scaleY;
    const descentDevice = Math.abs(descent) * scaleY;
    const origin = { x: matrix.e, y: matrix.f };
    const end = { x: origin.x + Math.cos(angle) * widthDevice, y: origin.y + Math.sin(angle) * widthDevice };
    const up = { x: Math.sin(angle), y: -Math.cos(angle) };
    const corners = [
      { x: origin.x + up.x * ascentDevice, y: origin.y + up.y * ascentDevice },
      { x: end.x + up.x * ascentDevice, y: end.y + up.y * ascentDevice },
      { x: end.x - up.x * descentDevice, y: end.y - up.y * descentDevice },
      { x: origin.x - up.x * descentDevice, y: origin.y - up.y * descentDevice },
    ];
    const minX = Math.min(...corners.map((point) => point.x));
    const maxX = Math.max(...corners.map((point) => point.x));
    const minY = Math.min(...corners.map((point) => point.y));
    const maxY = Math.max(...corners.map((point) => point.y));
    const width = widthPx;
    const height = heightPx;
    const run: PdfTextRun = {
      text,
      x: minX / width,
      y: minY / height,
      width: Math.max(1e-5, (maxX - minX) / width),
      height: Math.max(1e-5, (maxY - minY) / height),
      fontSize: (fontSize * scaleY) / height,
      angle,
      fontFamily: font.family,
      bold: font.bold,
      italic: font.italic,
      color: state.fill,
      index: runs.length,
    };
    const previous = runs[runs.length - 1];
    if (previous && previous.text && text && sameStyle(previous, run) && Math.abs(previous.y - run.y) < run.height * 0.35
      && Math.abs(previous.x + previous.width - run.x) < Math.max(0.004, run.fontSize * 0.5)) {
      previous.text += text;
      const right = Math.max(previous.x + previous.width, run.x + run.width);
      const bottom = Math.max(previous.y + previous.height, run.y + run.height);
      previous.y = Math.min(previous.y, run.y);
      previous.height = bottom - previous.y;
      previous.width = right - previous.x;
    } else {
      runs.push(run);
    }
    if (context && state.renderMode !== 3) {
      context.save();
      const renderMatrix = multiply(state.textMatrix, state.ctm);
      const riseMatrix = state.rise ? multiply(translate(0, state.rise), renderMatrix) : renderMatrix;
      context.setTransform(riseMatrix.a, riseMatrix.b, riseMatrix.c, riseMatrix.d, riseMatrix.e, riseMatrix.f);
      if (state.hScale !== 1) context.transform(state.hScale, 0, 0, 1, 0, 0);
      context.scale(1, -1);
      context.font = `${font.italic ? 'italic ' : ''}${font.bold ? '700 ' : '400 '}${Math.max(0.1, fontSize)}px ${font.family}`;
      context.textBaseline = 'alphabetic';
      context.fillStyle = state.fill;
      context.globalAlpha = state.fillAlpha;
      if (state.renderMode === 0 || state.renderMode === 2) context.fillText(text, 0, 0);
      if (state.renderMode === 1 || state.renderMode === 2) {
        context.lineWidth = Math.max(0.4, state.lineWidth);
        context.strokeStyle = state.stroke;
        context.strokeText(text, 0, 0);
      }
      context.restore();
    }
    this.advanceText(state, advance);
  }

  private async fontFor(operands: PdfValue[], resources: PdfDict): Promise<PdfFont | null> {
    const name = operands[0];
    if (!(name instanceof PdfName)) return null;
    const fonts = this.doc.getDict(resources, 'Font');
    if (!fonts) return null;
    const value = this.doc.resolve(fonts.get(name.name));
    if (!(value instanceof Map)) return null;
    const cached = this.fontCache.get(value);
    if (cached) return cached;
    const pending = loadPdfFontAsync(this.doc, value);
    this.fontCache.set(value, pending);
    return pending;
  }

  private paintPath(
    context: PdfCanvas2DContext | null,
    state: GraphicsState,
    path: PathCollector,
    mode: 'stroke' | 'fill' | 'both',
    evenOdd: boolean,
  ): void {
    if (!context) { state.clipPending = false; return; }
    const path2d = path.path2d();
    if (state.clipPending) {
      context.setTransform(1, 0, 0, 1, 0, 0);
      context.clip(path2d, state.clipEvenOdd ? 'evenodd' : 'nonzero');
      state.clipPending = false;
    }
    context.save();
    context.setTransform(1, 0, 0, 1, 0, 0);
    const lineScale = Math.sqrt(Math.abs(state.ctm.a * state.ctm.d - state.ctm.b * state.ctm.c)) || 1;
    if (mode === 'fill' || mode === 'both') {
      context.fillStyle = state.fill;
      context.globalAlpha = state.fillAlpha;
      context.fill(path2d, evenOdd ? 'evenodd' : 'nonzero');
    }
    if (mode === 'stroke' || mode === 'both') {
      context.strokeStyle = state.stroke;
      context.globalAlpha = state.strokeAlpha;
      context.lineWidth = Math.max(0.2, state.lineWidth * lineScale);
      context.lineCap = state.lineCap;
      context.lineJoin = state.lineJoin;
      context.miterLimit = state.miterLimit;
      if (state.dash.length) {
        context.setLineDash(state.dash.map((value) => value * lineScale));
        context.lineDashOffset = state.dashPhase * lineScale;
      } else {
        context.setLineDash([]);
      }
      context.stroke(path2d);
    }
    context.restore();
  }

  private async drawXObject(
    name: string,
    resources: PdfDict,
    context: PdfCanvas2DContext | null,
    state: GraphicsState,
    runs: PdfTextRun[],
    widthPx: number,
    heightPx: number,
    depth: number,
  ): Promise<void> {
    const xobjects = this.doc.getDict(resources, 'XObject');
    if (!xobjects) return;
    const value = this.doc.resolve(xobjects.get(name));
    if (!(value instanceof PdfStream)) return;
    const subtype = this.doc.getName(value.dict, 'Subtype');
    if (subtype === 'Image') {
      if (context) await this.drawImage(value, context, state);
      return;
    }
    if (subtype !== 'Form') return;
    let decoded: Uint8Array;
    try {
      decoded = await this.doc.decodeStream(value);
    } catch {
      return;
    }
    const matrix = matrixFromArray(this.doc.getArray(value.dict, 'Matrix'));
    const formState = cloneState(state);
    if (matrix) formState.ctm = multiply(matrix, formState.ctm);
    const formResources = this.doc.getDict(value.dict, 'Resources') ?? resources;
    context?.save();
    if (context) {
      const bbox = boxFromArray(this.doc.getArray(value.dict, 'BBox'));
      if (bbox) {
        const [x0, y0, x1, y1] = bbox;
        context.setTransform(1, 0, 0, 1, 0, 0);
        context.beginPath();
        const points = [
          applyMatrix(formState.ctm, x0, y0), applyMatrix(formState.ctm, x1, y0),
          applyMatrix(formState.ctm, x1, y1), applyMatrix(formState.ctm, x0, y1),
        ];
        context.moveTo(points[0].x, points[0].y);
        for (const point of points.slice(1)) context.lineTo(point.x, point.y);
        context.closePath();
        context.clip();
      }
    }
    await this.interpret(decoded, formResources, context, formState, runs, widthPx, heightPx, depth);
    context?.restore();
  }

  private drawShading(
    name: string,
    resources: PdfDict,
    context: PdfCanvas2DContext,
    state: GraphicsState,
    widthPx: number,
    heightPx: number,
  ): void {
    const shadings = this.doc.getDict(resources, 'Shading');
    if (!shadings) return;
    const raw = this.doc.resolve(shadings.get(name));
    const dict = raw instanceof PdfStream ? raw.dict : raw instanceof Map ? raw : null;
    if (!dict) return;
    const shadingType = this.doc.getNumber(dict, 'ShadingType', 0);
    if (shadingType !== 2 && shadingType !== 3) return;
    const coords = this.doc.getArray(dict, 'Coords');
    if (!coords) return;
    const colorSpace = this.resolveColorSpace(this.doc.get(dict, 'ColorSpace'), resources);
    const fnRaw = this.doc.resolve(dict.get('Function'));
    const fnDict = fnRaw instanceof PdfStream ? fnRaw.dict : fnRaw instanceof Map ? fnRaw : null;
    if (!fnDict) return;

    const evalFn = (tRaw: number, fd: PdfDict): number[] | null => {
      const t = Math.max(0, Math.min(1, tRaw));
      const fType = this.doc.getNumber(fd, 'FunctionType', 0);
      if (fType === 2) {
        const c0Arr = this.doc.getArray(fd, 'C0') ?? [0];
        const c1Arr = this.doc.getArray(fd, 'C1') ?? [1];
        const n = this.doc.getNumber(fd, 'N', 1);
        const factor = Math.pow(t, n);
        const len = Math.max(c0Arr.length, c1Arr.length);
        const out: number[] = [];
        for (let i = 0; i < len; i++) {
          const a = typeof c0Arr[i] === 'number' ? (c0Arr[i] as number) : 0;
          const b = typeof c1Arr[i] === 'number' ? (c1Arr[i] as number) : 1;
          out.push(a + factor * (b - a));
        }
        return out;
      }
      if (fType === 3) {
        const fns = this.doc.getArray(fd, 'Functions');
        const bounds = this.doc.getArray(fd, 'Bounds') ?? [];
        const encode = this.doc.getArray(fd, 'Encode') ?? [];
        if (!fns?.length) return null;
        let idx = 0;
        let segLow = 0;
        let segHigh = 1;
        for (let i = 0; i < bounds.length; i++) {
          const b = typeof bounds[i] === 'number' ? (bounds[i] as number) : 1;
          if (t < b) { segHigh = b; break; }
          segLow = b;
          idx = i + 1;
        }
        if (idx === bounds.length) segHigh = 1;
        const subRaw = this.doc.resolve(fns[Math.min(idx, fns.length - 1)]);
        const subDict = subRaw instanceof PdfStream ? subRaw.dict : subRaw instanceof Map ? subRaw : null;
        if (!subDict) return null;
        const eLow = typeof encode[idx * 2] === 'number' ? (encode[idx * 2] as number) : 0;
        const eHigh = typeof encode[idx * 2 + 1] === 'number' ? (encode[idx * 2 + 1] as number) : 1;
        const localT = segHigh > segLow ? eLow + ((t - segLow) / (segHigh - segLow)) * (eHigh - eLow) : eLow;
        return evalFn(localT, subDict);
      }
      return null;
    };

    const stops = [0, 0.25, 0.5, 0.75, 1];
    context.save();
    context.setTransform(state.ctm.a, state.ctm.b, state.ctm.c, state.ctm.d, state.ctm.e, state.ctm.f);
    context.globalAlpha = state.fillAlpha;
    let gradient: CanvasGradient | null = null;
    if (shadingType === 2 && coords.length >= 4) {
      const [x0, y0, x1, y1] = coords.map((v) => (typeof v === 'number' ? v : 0));
      gradient = context.createLinearGradient(x0, y0, x1, y1);
    } else if (shadingType === 3 && coords.length >= 6) {
      const [x0, y0, r0, x1, y1, r1] = coords.map((v) => (typeof v === 'number' ? v : 0));
      gradient = context.createRadialGradient(x0, y0, Math.max(0, r0), x1, y1, Math.max(0, r1));
    }
    if (!gradient) { context.restore(); return; }
    for (const stop of stops) {
      const sample = evalFn(stop, fnDict);
      if (!sample) continue;
      const sampleBytes = new Uint8Array(sample.map((v) => Math.round(Math.max(0, Math.min(1, v)) * 255)));
      const rgba = sampleToRgba(colorSpace, sampleBytes, 0, []);
      gradient.addColorStop(stop, `rgb(${rgba[0]}, ${rgba[1]}, ${rgba[2]})`);
    }
    context.fillStyle = gradient;
    const bbox = this.doc.getArray(dict, 'BBox');
    if (bbox && bbox.length >= 4) {
      const [bx0, by0, bx1, by1] = bbox.map((v) => (typeof v === 'number' ? v : 0));
      context.fillRect(bx0, by0, bx1 - bx0, by1 - by0);
    } else {
      context.setTransform(1, 0, 0, 1, 0, 0);
      context.fillRect(0, 0, widthPx, heightPx);
    }
    context.restore();
  }

  private async drawInlineImage(
    dict: PdfDict,
    data: Uint8Array,
    resources: PdfDict,
    context: PdfCanvas2DContext | null,
    state: GraphicsState,
  ): Promise<void> {
    if (!context) return;
    const normalized: PdfDict = new Map();
    const map: Record<string, string> = {
      W: 'Width', H: 'Height', BPC: 'BitsPerComponent', CS: 'ColorSpace', F: 'Filter', DP: 'DecodeParms',
      IM: 'ImageMask', D: 'Decode', I: 'Interpolate',
    };
    for (const [key, value] of dict) normalized.set(map[key] ?? key, value);
    const stream = new PdfStream(normalized, data);
    await this.drawImage(stream, context, state);
  }

  private async drawImage(stream: PdfStream, context: PdfCanvas2DContext, state: GraphicsState): Promise<void> {
    const asset = await this.loadImage(stream);
    if (!asset) return;
    context.save();
    context.setTransform(state.ctm.a, state.ctm.b, state.ctm.c, state.ctm.d, state.ctm.e, state.ctm.f);
    context.translate(0, 1);
    context.scale(1, -1);
    context.globalAlpha = state.fillAlpha;
    context.drawImage(asset.source, 0, 0, 1, 1);
    context.restore();
  }

  private loadImage(stream: PdfStream): Promise<ImageAsset | null> {
    const cached = this.imageCache.get(stream);
    if (cached) return cached;
    const pending = this.loadImageUncached(stream);
    this.imageCache.set(stream, pending);
    return pending;
  }

  private async loadImageUncached(stream: PdfStream): Promise<ImageAsset | null> {
    const dict = stream.dict;
    const width = this.doc.getNumber(dict, 'Width', 0);
    const height = this.doc.getNumber(dict, 'Height', 0);
    if (!width || !height) return null;
    const filters = this.filterNames(dict);
    const lastFilter = filters[filters.length - 1] ?? '';
    if (lastFilter === 'DCTDecode' || lastFilter === 'DCT') {
      try {
        const bitmap = await createImageBitmap(new Blob([stream.raw as BlobPart], { type: 'image/jpeg' }));
        return { source: bitmap, width, height };
      } catch {
        return null;
      }
    }
    if (lastFilter === 'JPXDecode') {
      try {
        const bitmap = await createImageBitmap(new Blob([stream.raw as BlobPart], { type: 'image/jp2' }));
        return { source: bitmap, width, height };
      } catch {
        return null;
      }
    }
    let bytes: Uint8Array;
    try {
      bytes = filters.length ? await this.doc.decodeStream(stream) : stream.raw;
    } catch {
      return null;
    }
    const bits = this.doc.getNumber(dict, 'BitsPerComponent', 8);
    const imageMask = this.doc.get(dict, 'ImageMask') === true;
    if (imageMask) {
      const pixels = unpackSamples(bytes, width, height, 1, 1);
      const rgba = new Uint8ClampedArray(width * height * 4);
      const fill = parseCssColor(stateColorFallback(this.doc.getArray(dict, 'Decode')));
      void fill;
      for (let index = 0; index < width * height; index++) {
        const on = pixels[index] ?? 0;
        const alpha = on ? 0 : 255;
        rgba[index * 4] = 0;
        rgba[index * 4 + 1] = 0;
        rgba[index * 4 + 2] = 0;
        rgba[index * 4 + 3] = alpha;
      }
      const imageData = new ImageData(rgba, width, height);
      return { source: imageDataToCanvas(imageData), data: rgba, width, height };
    }
    const colorSpace = this.resolveColorSpace(this.doc.get(dict, 'ColorSpace'), this.doc.getDict(stream.dict, 'Resources') ?? new Map());
    const components = colorSpace.components || 1;
    const samples = unpackSamples(bytes, width, height, bits, components);
    const rgba = new Uint8ClampedArray(width * height * 4);
    const decode = this.doc.getArray(dict, 'Decode');
    for (let index = 0; index < width * height; index++) {
      const offset = index * components;
      const componentsOut = sampleToRgba(colorSpace, samples, offset, decode);
      rgba[index * 4] = componentsOut[0];
      rgba[index * 4 + 1] = componentsOut[1];
      rgba[index * 4 + 2] = componentsOut[2];
      rgba[index * 4 + 3] = 255;
    }
    const mask = this.doc.resolve(dict.get('SMask'));
    if (mask instanceof PdfStream) {
      const maskAsset = await this.loadImage(mask);
      if (maskAsset?.data) {
        const maskData = maskAsset.data;
        for (let index = 0; index < width * height; index++) {
          rgba[index * 4 + 3] = maskData[index * 4] ?? 255;
        }
      }
    }
    const imageData = new ImageData(rgba, width, height);
    return { source: imageDataToCanvas(imageData), data: rgba, width, height };
  }

  private filterNames(dict: PdfDict): string[] {
    const value = this.doc.get(dict, 'Filter');
    const values = Array.isArray(value) ? value : [value];
    return values.map((item) => (item instanceof PdfName ? item.name : '')).filter(Boolean);
  }

  private resolveColorSpace(value: PdfValue, resources: PdfDict): ColorSpace {
    const resolved = this.doc.resolve(value);
    if (resolved instanceof PdfName) {
      if (resolved.name === 'DeviceGray' || resolved.name === 'CalGray') return DEVICE_GRAY;
      if (resolved.name === 'DeviceRGB' || resolved.name === 'CalRGB') return DEVICE_RGB;
      if (resolved.name === 'DeviceCMYK') return DEVICE_CMYK;
      if (resolved.name === 'Pattern') return PATTERN_SPACE;
      const named = this.doc.getDict(resources, 'ColorSpace');
      if (named?.has(resolved.name)) return this.resolveColorSpace(named.get(resolved.name)!, resources);
      return DEVICE_RGB;
    }
    if (!Array.isArray(resolved)) return DEVICE_RGB;
    const family = resolved[0];
    if (family instanceof PdfName) {
      if (family.name === 'Indexed' && resolved.length >= 4) {
        const base = this.resolveColorSpace(resolved[1], resources);
        const high = typeof this.doc.resolve(resolved[2]) === 'number' ? this.doc.resolve(resolved[2]) as number : 255;
        const lookupValue = this.doc.resolve(resolved[3]);
        const lookup = lookupValue instanceof PdfString ? lookupValue.bytes
          : lookupValue instanceof PdfStream ? lookupValue.raw : new Uint8Array();
        return { kind: 'indexed', components: 1, base, lookup, highValue: high };
      }
      if (family.name === 'ICCBased' && resolved[1] instanceof PdfRef) {
        const profile = this.doc.resolve(resolved[1]);
        const count = profile instanceof PdfStream ? this.doc.getNumber(profile.dict, 'N', 3) : 3;
        return count === 1 ? DEVICE_GRAY : count === 4 ? DEVICE_CMYK : DEVICE_RGB;
      }
      if (family.name === 'Separation' || family.name === 'DeviceN') {
        const alternate = resolved.length > 2 ? this.resolveColorSpace(resolved[2], resources) : DEVICE_GRAY;
        return alternate;
      }
      if (family.name === 'CalRGB') return DEVICE_RGB;
      if (family.name === 'CalGray') return DEVICE_GRAY;
    }
    return DEVICE_RGB;
  }

  private setColorSpace(operands: PdfValue[], resources: PdfDict, state: GraphicsState, stroke: boolean): void {
    const value = operands[0];
    if (value instanceof PdfName) {
      const space = this.resolveColorSpace(value, resources);
      (state as GraphicsState & { fillSpace?: ColorSpace; strokeSpace?: ColorSpace })[stroke ? 'strokeSpace' : 'fillSpace'] = space;
    }
  }

  private setColor(operands: PdfValue[], resources: PdfDict, state: GraphicsState, stroke: boolean): void {
    const numbers = operands.filter((value): value is number => typeof value === 'number');
    const space = (state as GraphicsState & { fillSpace?: ColorSpace; strokeSpace?: ColorSpace })[stroke ? 'strokeSpace' : 'fillSpace']
      ?? (numbers.length === 4 ? DEVICE_CMYK : numbers.length === 1 ? DEVICE_GRAY : DEVICE_RGB);
    const color = colorFromComponents(space, numbers);
    if (stroke) state.stroke = color;
    else state.fill = color;
  }

  private applyExtGState(operands: PdfValue[], resources: PdfDict, state: GraphicsState): void {
    if (operands.length < 2) return;
    const name = operands[0];
    if (!(name instanceof PdfName)) return;
    const states = this.doc.getDict(resources, 'ExtGState');
    if (!states) return;
    const dict = this.doc.resolve(states.get(name.name));
    if (!(dict instanceof Map)) return;
    const fillAlpha = this.doc.get(dict, 'ca');
    const strokeAlpha = this.doc.get(dict, 'CA');
    if (typeof fillAlpha === 'number') state.fillAlpha = fillAlpha;
    if (typeof strokeAlpha === 'number') state.strokeAlpha = strokeAlpha;
  }
}

const FALLBACK_RENDER_FONT: PdfFont = {
  family: 'Arial, Helvetica, sans-serif',
  bold: false,
  italic: false,
  ascent: 800,
  descent: -200,
  codeLength: 1,
  decode(bytes: Uint8Array): PdfGlyph[] {
    return [...bytes].map((byte) => {
      const text = String.fromCharCode(byte);
      return {
        code: byte,
        text,
        width: byte === 32 ? 0.278 : /[A-Z0-9]/.test(text) ? 0.62 : 0.5,
        isSpace: byte === 32,
      };
    });
  },
};

function cloneState(state: GraphicsState): GraphicsState {
  return { ...state, textMatrix: { ...state.textMatrix }, textLineMatrix: { ...state.textLineMatrix } };
}

function matrixFromOperands(operands: PdfValue[]): Matrix | null {
  return matrixFromArray(operands);
}

function matrixFromArray(values: PdfValue[]): Matrix | null {
  if (values.length < 6) return null;
  const numbers = values.slice(0, 6).map((value) => (typeof value === 'number' ? value : NaN));
  if (numbers.some((value) => Number.isNaN(value))) return null;
  return { a: numbers[0], b: numbers[1], c: numbers[2], d: numbers[3], e: numbers[4], f: numbers[5] };
}

function boxFromArray(values: PdfValue[]): [number, number, number, number] | null {
  if (values.length < 4) return null;
  const numbers = values.slice(0, 4).map((value) => (typeof value === 'number' ? value : NaN));
  if (numbers.some((value) => Number.isNaN(value))) return null;
  return [Math.min(numbers[0], numbers[2]), Math.min(numbers[1], numbers[3]), Math.max(numbers[0], numbers[2]), Math.max(numbers[1], numbers[3])];
}

function numberOperand(operands: PdfValue[], index: number, fallback: number): number {
  const value = operands[index];
  return typeof value === 'number' ? value : fallback;
}

function arrayOperand(operands: PdfValue[], index: number): PdfValue[] {
  const value = operands[index];
  return Array.isArray(value) ? value : [];
}

function stringOperand(operands: PdfValue[], index: number): PdfValue {
  return operands[index] ?? null;
}

function capFor(value: number): CanvasLineCap {
  return value === 1 ? 'round' : value === 2 ? 'square' : 'butt';
}

function joinFor(value: number): CanvasLineJoin {
  return value === 1 ? 'round' : value === 2 ? 'bevel' : 'miter';
}

function clamp01(value: number): number {
  return Math.max(0, Math.min(1, value));
}

function grayColor(value: number): string {
  const level = Math.round(clamp01(value) * 255);
  return `rgb(${level},${level},${level})`;
}

function rgbColor(operands: PdfValue[]): string {
  return `rgb(${Math.round(clamp01(numberOperand(operands, 0, 0)) * 255)},${Math.round(clamp01(numberOperand(operands, 1, 0)) * 255)},${Math.round(clamp01(numberOperand(operands, 2, 0)) * 255)})`;
}

function cmykColor(operands: PdfValue[]): string {
  const c = clamp01(numberOperand(operands, 0, 0));
  const m = clamp01(numberOperand(operands, 1, 0));
  const y = clamp01(numberOperand(operands, 2, 0));
  const k = clamp01(numberOperand(operands, 3, 0));
  const r = Math.round(255 * (1 - c) * (1 - k));
  const g = Math.round(255 * (1 - m) * (1 - k));
  const b = Math.round(255 * (1 - y) * (1 - k));
  return `rgb(${r},${g},${b})`;
}

function colorFromComponents(space: ColorSpace, values: number[]): string {
  if (space.kind === 'cmyk') {
    return cmykColor([values[0] ?? 0, values[1] ?? 0, values[2] ?? 0, values[3] ?? 0]);
  }
  if (space.kind === 'gray') return grayColor(values[0] ?? 0);
  return rgbColor(values);
}

function sameStyle(first: PdfTextRun, second: PdfTextRun): boolean {
  return first.fontFamily === second.fontFamily
    && first.bold === second.bold
    && first.italic === second.italic
    && Math.abs(first.fontSize - second.fontSize) < first.fontSize * 0.08
    && Math.abs(first.angle - second.angle) < 0.02
    && Math.abs(first.y - second.y) < first.height * 0.4;
}

function unpackSamples(bytes: Uint8Array, width: number, height: number, bits: number, components: number): Uint8Array {
  const count = width * height * components;
  const output = new Uint8Array(count);
  if (bits === 8) {
    output.set(bytes.subarray(0, Math.min(count, bytes.length)));
    return output;
  }
  if (bits === 16) {
    for (let index = 0; index < count && index * 2 + 1 < bytes.length; index++) {
      output[index] = Math.round(((bytes[index * 2] << 8) | bytes[index * 2 + 1]) / 257);
    }
    return output;
  }
  const max = (1 << bits) - 1;
  let bitOffset = 0;
  for (let index = 0; index < count; index++) {
    if (bitOffset + bits > bytes.length * 8) break;
    let value = 0;
    for (let bit = 0; bit < bits; bit++) {
      const absolute = bitOffset + bit;
      const byte = bytes[Math.floor(absolute / 8)] ?? 0;
      value = (value << 1) | ((byte >> (7 - (absolute % 8))) & 1);
    }
    output[index] = Math.round((value / max) * 255);
    bitOffset += bits;
  }
  return output;
}

function imageDataToCanvas(data: ImageData): PdfCanvasTarget {
  const canvas = createPdfCanvas(data.width, data.height);
  (canvas as HTMLCanvasElement).getContext('2d')?.putImageData(data, 0, 0);
  return canvas;
}

function sampleToRgba(space: ColorSpace, samples: Uint8Array, offset: number, decode: PdfValue[]): [number, number, number] {
  if (space.kind === 'indexed') {
    const index = samples[offset] ?? 0;
    const baseComponents = space.base?.components ?? 3;
    const lookup = space.lookup ?? new Uint8Array();
    const start = Math.min(space.highValue ?? 255, index) * baseComponents;
    const base = space.base ?? DEVICE_RGB;
    const values = Array.from(lookup.subarray(start, start + baseComponents));
    return sampleComponentsToRgb(base, values);
  }
  const values = Array.from(samples.subarray(offset, offset + Math.max(1, space.components))).map((value) => {
    const scale = decode.length === space.components * 2
      ? (decode[1] as number) - (decode[0] as number)
      : 1;
    const origin = decode.length === space.components * 2 ? (decode[0] as number) : 0;
    return clamp01(origin + (value / 255) * scale);
  });
  return sampleComponentsToRgb(space, values);
}

function sampleComponentsToRgb(space: ColorSpace, values: number[]): [number, number, number] {
  if (space.kind === 'gray') {
    const level = Math.round(clamp01(values[0] ?? 0) * 255);
    return [level, level, level];
  }
  if (space.kind === 'cmyk') {
    const c = clamp01(values[0] ?? 0); const m = clamp01(values[1] ?? 0);
    const y = clamp01(values[2] ?? 0); const k = clamp01(values[3] ?? 0);
    return [Math.round(255 * (1 - c) * (1 - k)), Math.round(255 * (1 - m) * (1 - k)), Math.round(255 * (1 - y) * (1 - k))];
  }
  return [
    Math.round(clamp01(values[0] ?? 0) * 255),
    Math.round(clamp01(values[1] ?? 0) * 255),
    Math.round(clamp01(values[2] ?? 0) * 255),
  ];
}

function stateColorFallback(decode: PdfValue[]): number[] {
  return decode.filter((value): value is number => typeof value === 'number');
}

function parseCssColor(values: number[]): string {
  return values.length ? grayColor(values[0]) : 'rgb(0,0,0)';
}


interface PathCollector {
  moveTo(x: number, y: number): void;
  lineTo(x: number, y: number): void;
  curveTo(c1x: number, c1y: number, c2x: number, c2y: number, x: number, y: number): void;
  curveToSameStart(c2x: number, c2y: number, x: number, y: number): void;
  close(): void;
  polygon(points: Array<{ x: number; y: number }>): void;
  reset(): void;
  path2d(): Path2D;
}

function createPathCollector(): PathCollector {
  let path: Path2D | null = null;
  let current: { x: number; y: number } | null = null;
  let start: { x: number; y: number } | null = null;
  // Text extraction runs in Node without Path2D; path operators are irrelevant
  // there, so the collector degrades to a no-op instead of throwing.
  const ensure = (): Path2D | null => {
    if (path) return path;
    if (typeof Path2D === 'undefined') return null;
    path = new Path2D();
    return path;
  };
  return {
    moveTo(x, y) { ensure()?.moveTo(x, y); current = { x, y }; start = { x, y }; },
    lineTo(x, y) { ensure()?.lineTo(x, y); current = { x, y }; },
    curveTo(c1x, c1y, c2x, c2y, x, y) { ensure()?.bezierCurveTo(c1x, c1y, c2x, c2y, x, y); current = { x, y }; },
    curveToSameStart(c2x, c2y, x, y) {
      const target = ensure();
      if (target) {
        if (current) target.bezierCurveTo(current.x, current.y, c2x, c2y, x, y);
        else target.lineTo(x, y);
      }
      current = { x, y };
    },
    close() { ensure()?.closePath(); if (start) current = { ...start }; },
    polygon(points) {
      if (!points.length) return;
      const target = ensure();
      if (target) {
        target.moveTo(points[0].x, points[0].y);
        for (const point of points.slice(1)) target.lineTo(point.x, point.y);
        target.closePath();
      }
      current = { ...points[0] };
      start = { ...points[0] };
    },
    reset() { path = null; current = null; start = null; },
    path2d() { return ensure() ?? fallbackPath(); },
  };
}

function fallbackPath(): Path2D {
  // Only reached with a real canvas context; browsers provide Path2D there.
  return new Path2D();
}
