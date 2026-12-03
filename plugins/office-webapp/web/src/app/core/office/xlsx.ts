import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import { readZip } from '../binary/zip';
import type { CellStyle, ExcelCell, ExcelDataValidation, ExcelDocument, ExcelHyperlink, ExcelPageSetup, ExcelSheet, ExcelSheetView } from './types';
import { parseExcelAnalysis } from './xlsx-analysis';
import { parseCellStyleMap } from './excel-format';
import { parseSheetComments } from './excel-comments';
import { parseSheetThreads } from './excel-threads';
import { parseSheetProtection } from './excel-names';
import { parseExcelInk } from './excel-ink';

export async function parseXlsx(buffer: ArrayBuffer | Uint8Array): Promise<ExcelDocument> {
  const zip = await readZip(buffer);
  const workbookBytes = zip.entries.get('xl/workbook.xml');
  if (!workbookBytes) throw new Error('OFFICE_XLSX_PARSE_FAILED');
  const workbook = parseXml(new TextDecoder('utf-8').decode(workbookBytes));
  const rels = parseRelations(zip.entries.get('xl/_rels/workbook.xml.rels'));
  const sharedStrings = parseSharedStrings(zip.entries.get('xl/sharedStrings.xml'));
  const cellStyles = parseCellStyleMap(zip.entries);
  const warnings: string[] = [];

  const sheetsNode = findChild(workbook, 'workbook');
  const sheetNodes = findChildren(findChild(sheetsNode, 'sheets'), 'sheet');
  const sheets: ExcelSheet[] = [];
  for (const sheetNode of sheetNodes) {
    const name = attr(sheetNode, 'name') ?? `Sheet${sheets.length + 1}`;
    const relId = attr(sheetNode, 'r:id');
    const target = relId ? rels.get(relId) : undefined;
    const path = target ? normalizeTarget(target) : `xl/worksheets/sheet${sheets.length + 1}.xml`;
    const bytes = zip.entries.get(path);
    if (!bytes) {
      warnings.push(`SHEET_MISSING:${name}`);
      sheets.push({ name, cells: new Map(), maxRow: 0, maxCol: 0, merges: [], path });
      continue;
    }
    sheets.push(parseSheet(name, bytes, sharedStrings, path, cellStyles, zip.entries));
  }
  const document: ExcelDocument = { sheets, warnings, packageEntries: zip.entries, workbookRoot: sheetsNode ?? workbook };
  document.analysis = parseExcelAnalysis(zip.entries, document);
  for (const stroke of parseExcelInk(zip.entries)) {
    const sheet = document.sheets[stroke.sheetIndex];
    if (!sheet) continue;
    sheet.inkStrokes ??= [];
    sheet.inkStrokes.push(stroke);
  }
  return document;
}

function parseSheet(name: string, bytes: Uint8Array, sharedStrings: string[], path: string,
                    cellStyles: Map<number, CellStyle>, entries: Map<string, Uint8Array>): ExcelSheet {
  const doc = parseXml(new TextDecoder('utf-8').decode(bytes));
  const worksheet = findChild(doc, 'worksheet') ?? doc;
  const cells = new Map<string, ExcelCell>();
  let maxRow = 0;
  let maxCol = 0;
  const rowHeights = new Map<number, number>();
  const hiddenRows = new Set<number>();
  const outlineRows = new Map<number, number>();

  for (const rowNode of findChildren(findChild(worksheet, 'sheetData'), 'row')) {
    const rowAttr = Number(attr(rowNode, 'r') ?? 0);
    if (rowAttr) {
      const height = Number(attr(rowNode, 'ht') ?? 0);
      if (height > 0) rowHeights.set(rowAttr, Math.round((height * 4 / 3) * 100) / 100);
      if (attr(rowNode, 'hidden') === '1' || attr(rowNode, 'hidden') === 'true') hiddenRows.add(rowAttr);
      const level = Number(attr(rowNode, 'outlineLevel') ?? 0);
      if (level > 0) outlineRows.set(rowAttr, level);
    }
    for (const cellNode of findChildren(rowNode, 'c')) {
      const ref = attr(cellNode, 'r') ?? '';
      const position = parseCellRef(ref);
      const row = position?.row ?? rowAttr;
      const col = position?.col ?? 0;
      if (!row || !col) continue;
      const cell = parseCell(cellNode, ref, row, col, sharedStrings, cellStyles);
      if (cell.type !== 'empty' || cell.formula || cell.styleIndex !== undefined) {
        cells.set(ref, cell);
        maxRow = Math.max(maxRow, row);
        maxCol = Math.max(maxCol, col);
      }
    }
  }

  const merges: string[] = [];
  const mergeNodes = findChildren(findChild(worksheet, 'mergeCells'), 'mergeCell');
  for (const merge of mergeNodes) {
    const ref = attr(merge, 'ref');
    if (ref) merges.push(ref);
  }
  const pane = descendants(findChild(worksheet, 'sheetViews'), 'pane')[0];
  const freezeRow = Number(attr(pane, 'ySplit') ?? 0);
  const freezeCol = Number(attr(pane, 'xSplit') ?? 0);
  const sheet: ExcelSheet = { name, cells, maxRow, maxCol, merges, path, xmlRoot: worksheet };
  if (findChild(worksheet, 'sheetProtection')) parseSheetProtection(sheet);
  sheet.comments = parseSheetComments(entries, path);
  sheet.threads = parseSheetThreads(entries, path);
  if (attr(pane, 'state') === 'frozen' && (freezeRow > 0 || freezeCol > 0)) {
    sheet.freeze = { row: freezeRow, col: freezeCol };
  }
  const widths = parseColWidths(worksheet);
  if (widths.colWidths.size) sheet.colWidths = widths.colWidths;
  if (widths.hiddenCols.size) sheet.hiddenCols = widths.hiddenCols;
  if (widths.outlineCols.size) sheet.outline = { ...(sheet.outline ?? {}), cols: widths.outlineCols };
  if (rowHeights.size) sheet.rowHeights = rowHeights;
  if (hiddenRows.size) sheet.hiddenRows = hiddenRows;
  if (outlineRows.size) sheet.outline = { ...(sheet.outline ?? {}), rows: outlineRows };
  sheet.view = parseSheetView(worksheet);
  const validations = parseDataValidations(worksheet);
  if (validations.length) sheet.validations = validations;
  const hyperlinks = parseHyperlinks(worksheet, path, entries);
  if (hyperlinks.size) {
    sheet.hyperlinks = hyperlinks;
    for (const [ref, link] of hyperlinks) {
      const cell = cells.get(ref);
      if (cell) cell.hyperlink = link;
      else cells.set(ref, { ref, row: parseCellRef(ref)?.row ?? 0, col: parseCellRef(ref)?.col ?? 0, value: link.display ?? '', type: 'string', hyperlink: link });
    }
  }
  const pageSetup = parsePageSetup(worksheet);
  if (pageSetup) sheet.pageSetup = pageSetup;
  const tabColor = attr(findChild(findChild(worksheet, 'sheetPr'), 'tabColor'), 'rgb');
  if (tabColor) sheet.tabColor = argbToHex(tabColor);
  return sheet;
}

function argbToHex(value: string): string {
  const hex = value.replace(/^#/, '');
  return hex.length === 8 ? `#${hex.slice(2)}` : `#${hex}`;
}

function parseColWidths(worksheet: XmlNode): { colWidths: Map<number, number>; hiddenCols: Set<number>; outlineCols: Map<number, number> } {
  const colWidths = new Map<number, number>();
  const hiddenCols = new Set<number>();
  const outlineCols = new Map<number, number>();
  for (const col of findChildren(findChild(worksheet, 'cols'), 'col')) {
    const min = Number(attr(col, 'min') ?? 0);
    const max = Number(attr(col, 'max') ?? 0);
    if (!min || !max || max < min) continue;
    const width = Number(attr(col, 'width') ?? 0);
    const px = width > 0 ? Math.round((width * 7 + 5) * 100) / 100 : 0;
    const hidden = attr(col, 'hidden') === '1' || attr(col, 'hidden') === 'true';
    const level = Number(attr(col, 'outlineLevel') ?? 0);
    for (let index = min; index <= Math.min(max, min + 255); index++) {
      if (px > 0) colWidths.set(index, px);
      if (hidden) hiddenCols.add(index);
      if (level > 0) outlineCols.set(index, level);
    }
  }
  return { colWidths, hiddenCols, outlineCols };
}

function parseSheetView(worksheet: XmlNode): ExcelSheetView | undefined {
  const view = descendants(findChild(worksheet, 'sheetViews'), 'sheetView')[0];
  if (!view) return undefined;
  const result: ExcelSheetView = {};
  if (attr(view, 'showGridLines') === '0') result.showGridLines = false;
  if (attr(view, 'showRowColHeaders') === '0') result.showHeadings = false;
  const zoom = Number(attr(view, 'zoomScale') ?? 0);
  if (zoom > 0) result.zoomScale = zoom;
  if (attr(view, 'rightToLeft') === '1') result.rightToLeft = true;
  if (attr(view, 'tabSelected') === '1') result.tabSelected = true;
  const viewName = attr(view, 'view');
  if (viewName === 'pageBreakPreview') result.view = 'pageBreakPreview';
  else if (viewName === 'pageLayout') result.view = 'pageLayout';
  return Object.keys(result).length ? result : undefined;
}

function parseDataValidations(worksheet: XmlNode): ExcelDataValidation[] {
  const out: ExcelDataValidation[] = [];
  for (const node of findChildren(findChild(worksheet, 'dataValidations'), 'dataValidation')) {
    const sqref = (attr(node, 'sqref') ?? '').split(/\s+/).filter(Boolean);
    if (!sqref.length) continue;
    out.push({
      sqref,
      type: attr(node, 'type') ?? undefined,
      operator: attr(node, 'operator') ?? undefined,
      allowBlank: attr(node, 'allowBlank') === '1',
      showInputMessage: attr(node, 'showInputMessage') === '1',
      promptTitle: attr(node, 'promptTitle') ?? undefined,
      prompt: attr(node, 'prompt') ?? undefined,
      showErrorMessage: attr(node, 'showErrorMessage') === '1',
      errorTitle: attr(node, 'errorTitle') ?? undefined,
      error: attr(node, 'error') ?? undefined,
      errorStyle: (attr(node, 'errorStyle') as ExcelDataValidation['errorStyle']) ?? undefined,
      formula1: textOf(findChild(node, 'formula1')) || undefined,
      formula2: textOf(findChild(node, 'formula2')) || undefined,
    });
  }
  return out;
}

function parseHyperlinks(worksheet: XmlNode, sheetPath: string, entries: Map<string, Uint8Array>): Map<string, ExcelHyperlink> {
  const links = new Map<string, ExcelHyperlink>();
  const relsPath = sheetPath.replace(/([^/]+)$/, '_rels/$1.rels');
  const rels = parseRelations(entries.get(relsPath));
  for (const node of findChildren(findChild(worksheet, 'hyperlinks'), 'hyperlink')) {
    const ref = attr(node, 'ref');
    if (!ref) continue;
    const relId = attr(node, 'r:id');
    links.set(ref, {
      target: relId ? rels.get(relId) : undefined,
      location: attr(node, 'location') ?? undefined,
      display: attr(node, 'display') ?? undefined,
      tooltip: attr(node, 'tooltip') ?? undefined,
    });
  }
  return links;
}

function parsePageSetup(worksheet: XmlNode): ExcelPageSetup | undefined {
  const setup = findChild(worksheet, 'pageSetup');
  const margins = findChild(worksheet, 'pageMargins');
  const printOptions = findChild(worksheet, 'printOptions');
  const headerFooter = findChild(worksheet, 'headerFooter');
  if (!setup && !margins && !headerFooter && !printOptions) return undefined;
  const page: ExcelPageSetup = {};
  if (setup) {
    const orientation = attr(setup, 'orientation');
    if (orientation === 'landscape' || orientation === 'portrait') page.orientation = orientation;
    const paper = Number(attr(setup, 'paperSize') ?? 0);
    if (paper) page.paperSize = paper;
    const scale = Number(attr(setup, 'scale') ?? 0);
    if (scale) page.scale = scale;
    const fitW = Number(attr(setup, 'fitToWidth') ?? 0);
    if (fitW) page.fitToWidth = fitW;
    const fitH = Number(attr(setup, 'fitToHeight') ?? 0);
    if (fitH) page.fitToHeight = fitH;
  }
  if (margins) {
    page.margins = {
      left: Number(attr(margins, 'left') ?? 0.7),
      right: Number(attr(margins, 'right') ?? 0.7),
      top: Number(attr(margins, 'top') ?? 0.75),
      bottom: Number(attr(margins, 'bottom') ?? 0.75),
      header: Number(attr(margins, 'header') ?? 0.3),
      footer: Number(attr(margins, 'footer') ?? 0.3),
    };
  }
  if (printOptions) {
    page.centerHorizontally = attr(printOptions, 'horizontalCentered') === '1';
    page.centerVertically = attr(printOptions, 'verticalCentered') === '1';
  }
  if (headerFooter) {
    const h = descendants(headerFooter, 'oddHeader')[0];
    const f = descendants(headerFooter, 'oddFooter')[0];
    if (h) page.header = textOf(h);
    if (f) page.footer = textOf(f);
  }
  return page;
}

function parseCell(node: XmlNode, ref: string, row: number, col: number, sharedStrings: string[],
                    cellStyles: Map<number, CellStyle>): ExcelCell {
  const type = attr(node, 't') ?? 'n';
  const formula = findChild(node, 'f');
  const valueNode = findChild(node, 'v');
  const inline = findChild(node, 'is');
  let value = valueNode ? textOf(valueNode) : '';
  let kind: ExcelCell['type'] = 'number';

  if (type === 's') {
    const index = Number(value);
    value = sharedStrings[index] ?? '';
    kind = 'string';
  } else if (type === 'inlineStr') {
    value = textOf(inline);
    kind = 'string';
  } else if (type === 'str') {
    kind = 'string';
  } else if (type === 'b') {
    kind = 'boolean';
    value = value === '1' ? 'TRUE' : 'FALSE';
  } else if (type === 'e') {
    kind = 'error';
  } else if (value === '' && !formula) {
    kind = 'empty';
  }

  return {
    ref,
    row,
    col,
    value,
    formula: formula ? `=${textOf(formula)}` : undefined,
    type: kind,
    xmlNode: node,
    ...cellStyleFields(node, cellStyles),
  };
}

function cellStyleFields(node: XmlNode, cellStyles: Map<number, CellStyle>): { styleIndex?: number; style?: CellStyle } {
  const raw = attr(node, 's');
  if (raw === undefined || raw === '') return {};
  const styleIndex = Number(raw);
  const style = cellStyles.get(styleIndex);
  return style ? { styleIndex, style } : { styleIndex };
}

function parseSharedStrings(bytes: Uint8Array | undefined): string[] {
  if (!bytes) return [];
  const doc = parseXml(new TextDecoder('utf-8').decode(bytes));
  const sst = findChild(doc, 'sst') ?? doc;
  return findChildren(sst, 'si').map((si) => textOf(si));
}

function parseRelations(bytes: Uint8Array | undefined): Map<string, string> {
  const map = new Map<string, string>();
  if (!bytes) return map;
  const doc = parseXml(new TextDecoder('utf-8').decode(bytes));
  for (const rel of descendants(doc, 'Relationship')) {
    const id = attr(rel, 'Id');
    const target = attr(rel, 'Target');
    if (id && target) map.set(id, target);
  }
  return map;
}

function normalizeTarget(target: string): string {
  if (target.startsWith('/')) return target.slice(1);
  if (target.startsWith('xl/')) return target;
  return `xl/${target}`;
}

export function parseCellRef(ref: string): { row: number; col: number } | null {
  const match = /^([A-Z]+)(\d+)$/i.exec(ref);
  if (!match) return null;
  return { col: columnToNumber(match[1]), row: Number(match[2]) };
}

export function columnToNumber(letters: string): number {
  let value = 0;
  for (const char of letters.toUpperCase()) {
    value = value * 26 + (char.charCodeAt(0) - 64);
  }
  return value;
}

export function numberToColumn(value: number): string {
  let column = '';
  let current = value;
  while (current > 0) {
    const remainder = (current - 1) % 26;
    column = String.fromCharCode(65 + remainder) + column;
    current = Math.floor((current - 1) / 26);
  }
  return column;
}
