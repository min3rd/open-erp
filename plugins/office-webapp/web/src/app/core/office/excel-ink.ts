import { attr, findChild, findChildren, parseXml } from '../binary/xml';
import type { ExcelDocument, ExcelInkStroke, ExcelInkTool, ExcelSheet } from './types';

export type { ExcelInkPoint, ExcelInkStroke, ExcelInkTool } from './types';

const INK_NS = 'http://open-erp.local/office/excel-ink';
const INK_PATH = 'xl/drawings/excelInk.xml';
const CONTENT_TYPE = 'application/vnd.openxmlformats-officedocument.drawing+xml';
const REL_TYPE = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/customXml';
const REL_ID = 'rIdExcelInk';
const XML_DECL = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
const decoder = new TextDecoder('utf-8');
const encoder = new TextEncoder();

/** Reads ink strokes persisted in the workbook package. */
export function parseExcelInk(entries: Map<string, Uint8Array>): ExcelInkStroke[] {
  const bytes = entries.get(INK_PATH);
  if (!bytes) return [];
  const root = parseXml(decoder.decode(bytes));
  const container = findChild(root, 'excelInk') ?? root;
  return findChildren(container, 'stroke').map((node) => ({
    id: attr(node, 'id') ?? '',
    sheetIndex: Number(attr(node, 'sheetIndex') ?? 0),
    tool: (attr(node, 'tool') as ExcelInkTool) ?? 'pen',
    color: attr(node, 'color') ?? '#c50f1f',
    width: Number(attr(node, 'width') ?? 2),
    points: findChildren(node, 'point').map((point) => ({ x: Number(attr(point, 'x') ?? 0), y: Number(attr(point, 'y') ?? 0) })),
  })).filter((stroke) => stroke.id && stroke.points.length > 0);
}

/** Adds a stroke, returning it so the caller can push it to undo history. */
/** Adds a stroke, returning it so the caller can push it to undo history. */
export function addExcelInkStroke(doc: ExcelDocument, sheetIndex: number, input: Omit<ExcelInkStroke, 'id' | 'sheetIndex'>): ExcelInkStroke {
  const stroke: ExcelInkStroke = { ...input, id: `ink-${Date.now()}-${Math.floor(Math.random() * 10000)}`, sheetIndex };
  const sheet = doc.sheets[sheetIndex];
  if (sheet) {
    sheet.inkStrokes ??= [];
    sheet.inkStrokes.push(stroke);
  }
  return stroke;
}

export function removeExcelInkStroke(sheet: ExcelSheet, id: string): boolean {
  const before = sheet.inkStrokes?.length ?? 0;
  if (sheet.inkStrokes) sheet.inkStrokes = sheet.inkStrokes.filter((stroke) => stroke.id !== id);
  return (sheet.inkStrokes?.length ?? 0) !== before;
}

export function clearExcelInk(sheet: ExcelSheet): void {
  sheet.inkStrokes = [];
}

/** Serializes every stroke into `xl/drawings/excelInk.xml` and links it from the workbook. */
export function writeExcelInk(entries: Map<string, Uint8Array>, doc: ExcelDocument): void {
  const strokes = doc.sheets.flatMap((sheet, sheetIndex) =>
    (sheet.inkStrokes ?? []).map((stroke) => ({ ...stroke, sheetIndex })));
  entries.delete(INK_PATH);
  if (!strokes.length) return;
  const body = strokes.map((stroke) => {
    const points = stroke.points.map((point) => `<point x="${round(point.x)}" y="${round(point.y)}"/>`).join('');
    return `<stroke id="${escapeAttr(stroke.id)}" sheetIndex="${stroke.sheetIndex}" tool="${stroke.tool}" color="${escapeAttr(stroke.color)}" width="${round(stroke.width)}">${points}</stroke>`;
  }).join('');
  entries.set(INK_PATH, encoder.encode(`${XML_DECL}<excelInk xmlns="${INK_NS}">${body}</excelInk>`));

  const relsPath = 'xl/_rels/workbook.xml.rels';
  let rels = entries.get(relsPath) ? decoder.decode(entries.get(relsPath)) : '';
  if (rels && !rels.includes(`Id="${REL_ID}"`)) {
    rels = rels.replace('</Relationships>', `<Relationship Id="${REL_ID}" Type="${REL_TYPE}" Target="drawings/excelInk.xml"/></Relationships>`);
    entries.set(relsPath, encoder.encode(rels));
  }
  let types = entries.get('[Content_Types].xml') ? decoder.decode(entries.get('[Content_Types].xml')) : '';
  if (types && !types.includes(`PartName="/${INK_PATH}"`)) {
    types = types.replace('</Types>', `<Override PartName="/${INK_PATH}" ContentType="${CONTENT_TYPE}"/></Types>`);
    entries.set('[Content_Types].xml', encoder.encode(types));
  }
}

/** Builds the SVG polyline point string for a stroke. */
export function inkPolyline(stroke: ExcelInkStroke): string {
  return stroke.points.map((point) => `${round(point.x)},${round(point.y)}`).join(' ');
}

function round(value: number): number {
  return Math.round(value * 100) / 100;
}

function escapeAttr(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}
