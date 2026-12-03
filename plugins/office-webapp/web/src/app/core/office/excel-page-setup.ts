import { findChild, findChildren, type XmlNode } from '../binary/xml';
import { addDefinedName, removeDefinedName } from './excel-names';
import type { ExcelDocument, ExcelPageSetup, ExcelSheet } from './types';
import { ensureSheetXmlPart } from './xlsx-xml-sync';

export interface ExcelThemePreset {
  id: string;
  accent: string;
  headerBg: string;
  headerFg: string;
  bandBg: string;
}

export const EXCEL_THEMES: ExcelThemePreset[] = [
  { id: 'office', accent: '#107c41', headerBg: '#107c41', headerFg: '#ffffff', bandBg: '#eaf5ee' },
  { id: 'facet', accent: '#2b579a', headerBg: '#2b579a', headerFg: '#ffffff', bandBg: '#e8eff8' },
  { id: 'integral', accent: '#1c7c7d', headerBg: '#1c7c7d', headerFg: '#ffffff', bandBg: '#e7f4f4' },
  { id: 'ion', accent: '#80397b', headerBg: '#80397b', headerFg: '#ffffff', bandBg: '#f5ebf4' },
  { id: 'slice', accent: '#ca5010', headerBg: '#ca5010', headerFg: '#ffffff', bandBg: '#fcf0e8' },
];

export const EXCEL_PAPER_SIZES: Array<{ id: number; name: string; cssSize: string }> = [
  { id: 9, name: 'A4', cssSize: 'A4' },
  { id: 1, name: 'Letter', cssSize: 'letter' },
  { id: 5, name: 'Legal', cssSize: 'legal' },
  { id: 8, name: 'A3', cssSize: 'A3' },
  { id: 11, name: 'A5', cssSize: 'A5' },
];

export type MarginPresetId = 'normal' | 'wide' | 'narrow';

export function buildPageSetupPrintStyle(sheet: ExcelSheet): string {
  const setup = sheet.pageSetup;
  const paper = EXCEL_PAPER_SIZES.find((p) => p.id === setup?.paperSize)?.cssSize ?? 'A4';
  const orient = setup?.orientation === 'landscape' ? 'landscape' : 'portrait';
  const m = setup?.margins;
  const marginCss = m
    ? `${m.top}in ${m.right}in ${m.bottom}in ${m.left}in`
    : '0.75in 0.7in';
  return `@page { size: ${paper} ${orient}; margin: ${marginCss}; }`;
}

const MARGIN_PRESETS: Record<MarginPresetId, { left: number; right: number; top: number; bottom: number; header: number; footer: number }> = {
  normal: { left: 0.7, right: 0.7, top: 0.75, bottom: 0.75, header: 0.3, footer: 0.3 },
  wide: { left: 1.0, right: 1.0, top: 1.0, bottom: 1.0, header: 0.5, footer: 0.5 },
  narrow: { left: 0.25, right: 0.25, top: 0.75, bottom: 0.75, header: 0.3, footer: 0.3 },
};

function ensureSetup(sheet: ExcelSheet): ExcelPageSetup {
  if (!sheet.pageSetup) sheet.pageSetup = {};
  return sheet.pageSetup;
}

export function setPageMarginsPreset(sheet: ExcelSheet, preset: MarginPresetId): void {
  const m = MARGIN_PRESETS[preset];
  const setup = ensureSetup(sheet);
  setup.margins = { ...m };
  syncPageSetupXml(sheet);
}

export function setCustomPageMargins(
  sheet: ExcelSheet,
  margins: { left: number; right: number; top: number; bottom: number; header?: number; footer?: number },
): void {
  const setup = ensureSetup(sheet);
  setup.margins = {
    left: margins.left,
    right: margins.right,
    top: margins.top,
    bottom: margins.bottom,
    header: margins.header ?? 0.3,
    footer: margins.footer ?? 0.3,
  };
  syncPageSetupXml(sheet);
}

export function setPageOrientation(sheet: ExcelSheet, orientation: 'portrait' | 'landscape'): void {
  ensureSetup(sheet).orientation = orientation;
  syncPageSetupXml(sheet);
}

export function setPaperSize(sheet: ExcelSheet, paperSize: number): void {
  ensureSetup(sheet).paperSize = paperSize;
  syncPageSetupXml(sheet);
}

export function setPageScaleToFit(
  sheet: ExcelSheet,
  opts: { scale?: number; fitToWidth?: number; fitToHeight?: number },
): void {
  const setup = ensureSetup(sheet);
  if (opts.scale !== undefined) setup.scale = Math.max(10, Math.min(400, Math.round(opts.scale)));
  if (opts.fitToWidth !== undefined) setup.fitToWidth = opts.fitToWidth;
  if (opts.fitToHeight !== undefined) setup.fitToHeight = opts.fitToHeight;
  syncPageSetupXml(sheet);
}

export function setPrintOptions(sheet: ExcelSheet, opts: { printGridLines?: boolean; printHeadings?: boolean }): void {
  const setup = ensureSetup(sheet);
  if (opts.printGridLines !== undefined) setup.printGridLines = opts.printGridLines;
  if (opts.printHeadings !== undefined) setup.printHeadings = opts.printHeadings;
  syncPageSetupXml(sheet);
}

export function setSheetRightToLeft(sheet: ExcelSheet, rtl: boolean): void {
  if (!sheet.view) sheet.view = {};
  sheet.view.rightToLeft = rtl;
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);
  let views = findChild(root, 'sheetViews');
  if (!views) {
    views = { name: 'sheetViews', attrs: {}, text: '', children: [] };
    root.children.unshift(views);
  }
  let view = findChild(views, 'sheetView');
  if (!view) {
    view = { name: 'sheetView', attrs: { workbookViewId: '0' }, text: '', children: [] };
    views.children.push(view);
  }
  if (rtl) view.attrs['rightToLeft'] = '1';
  else delete view.attrs['rightToLeft'];
}

export function setPrintArea(doc: ExcelDocument | undefined, sheet: ExcelSheet, sheetIndex: number, range: string | null): void {
  const setup = ensureSetup(sheet);
  if (!range) {
    delete setup.printArea;
    if (doc) removeDefinedName(doc, '_xlnm.Print_Area');
    return;
  }
  setup.printArea = range;
  if (doc) {
    const safeName = sheet.name.includes(' ') ? `'${sheet.name.replace(/'/g, "''")}'` : sheet.name;
    addDefinedName(doc, '_xlnm.Print_Area', `${safeName}!${range}`, sheetIndex);
  }
}

export function setPrintTitles(
  doc: ExcelDocument | undefined,
  sheet: ExcelSheet,
  sheetIndex: number,
  titles: { repeatRows?: string; repeatCols?: string },
): void {
  const setup = ensureSetup(sheet);
  setup.printTitleRows = titles.repeatRows || undefined;
  setup.printTitleCols = titles.repeatCols || undefined;
  if (!doc) return;
  const parts = [setup.printTitleCols, setup.printTitleRows].filter(Boolean);
  if (!parts.length) {
    removeDefinedName(doc, '_xlnm.Print_Titles');
  } else {
    const safeName = sheet.name.includes(' ') ? `'${sheet.name.replace(/'/g, "''")}'` : sheet.name;
    addDefinedName(doc, '_xlnm.Print_Titles', parts.map((p) => `${safeName}!${p}`).join(','), sheetIndex);
  }
}

export function insertPageBreak(sheet: ExcelSheet, axis: 'row' | 'col', index1Based: number): void {
  const setup = ensureSetup(sheet);
  if (index1Based <= 1) return;
  const list = axis === 'row' ? (setup.rowBreaks ??= []) : (setup.colBreaks ??= []);
  const pos = index1Based - 1;
  if (!list.includes(pos)) {
    list.push(pos);
    list.sort((a, b) => a - b);
  }
  syncPageSetupXml(sheet);
}

export function removePageBreak(sheet: ExcelSheet, axis: 'row' | 'col', index1Based: number): void {
  const setup = ensureSetup(sheet);
  const pos = index1Based - 1;
  if (axis === 'row' && setup.rowBreaks) {
    setup.rowBreaks = setup.rowBreaks.filter((b) => b !== pos);
  } else if (axis === 'col' && setup.colBreaks) {
    setup.colBreaks = setup.colBreaks.filter((b) => b !== pos);
  }
  syncPageSetupXml(sheet);
}

export function resetAllPageBreaks(sheet: ExcelSheet): void {
  const setup = ensureSetup(sheet);
  setup.rowBreaks = [];
  setup.colBreaks = [];
  syncPageSetupXml(sheet);
}

/** Persists `sheet.pageSetup` flags, margins, paper size, scale, printOptions, and manual page breaks to XML. */
export function syncPageSetupXml(sheet: ExcelSheet): void {
  const setup = sheet.pageSetup;
  if (!setup) return;
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);
  root.children = root.children.filter(
    (c) => c.name !== 'printOptions' && c.name !== 'pageMargins' && c.name !== 'pageSetup' && c.name !== 'rowBreaks' && c.name !== 'colBreaks',
  );

  if (setup.printGridLines !== undefined || setup.printHeadings !== undefined) {
    const attrs: Record<string, string> = {};
    if (setup.printGridLines) attrs['gridLines'] = '1';
    if (setup.printHeadings) attrs['headings'] = '1';
    root.children.push({ name: 'printOptions', attrs, text: '', children: [] });
  }
  if (setup.margins) {
    root.children.push({
      name: 'pageMargins',
      attrs: {
        left: String(setup.margins.left),
        right: String(setup.margins.right),
        top: String(setup.margins.top),
        bottom: String(setup.margins.bottom),
        header: String(setup.margins.header),
        footer: String(setup.margins.footer),
      },
      text: '',
      children: [],
    });
  }
  const psAttrs: Record<string, string> = {};
  if (setup.paperSize !== undefined) psAttrs['paperSize'] = String(setup.paperSize);
  if (setup.orientation) psAttrs['orientation'] = setup.orientation;
  if (setup.scale !== undefined) psAttrs['scale'] = String(setup.scale);
  if (setup.fitToWidth !== undefined) psAttrs['fitToWidth'] = String(setup.fitToWidth);
  if (setup.fitToHeight !== undefined) psAttrs['fitToHeight'] = String(setup.fitToHeight);
  if (Object.keys(psAttrs).length) {
    root.children.push({ name: 'pageSetup', attrs: psAttrs, text: '', children: [] });
  }
  const writeBreaks = (name: 'rowBreaks' | 'colBreaks', ids: number[] | undefined) => {
    if (!ids?.length) return;
    const brks: XmlNode[] = ids.map((id) => ({
      name: 'brk',
      attrs: { id: String(id), max: '16383', man: '1' },
      text: '',
      children: [],
    }));
    root.children.push({
      name,
      attrs: { count: String(ids.length), manualBreakCount: String(ids.length) },
      text: '',
      children: brks,
    });
  };
  writeBreaks('rowBreaks', setup.rowBreaks);
  writeBreaks('colBreaks', setup.colBreaks);
}

/** Reads `<rowBreaks>` / `<colBreaks>` count helpers on parsed sheets. */
export function parseSheetPageBreaks(root: XmlNode | undefined): { rowBreaks: number[]; colBreaks: number[] } {
  if (!root) return { rowBreaks: [], colBreaks: [] };
  const rowBreaks = findChildren(findChild(root, 'rowBreaks'), 'brk')
    .map((n) => Number(n.attrs['id']))
    .filter((n) => Number.isFinite(n));
  const colBreaks = findChildren(findChild(root, 'colBreaks'), 'brk')
    .map((n) => Number(n.attrs['id']))
    .filter((n) => Number.isFinite(n));
  return { rowBreaks, colBreaks };
}
