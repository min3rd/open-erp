import { findChild, type XmlNode } from '../binary/xml';
import { addDefinedName } from './excel-names';
import type { ExcelAnalysis, SavedTable } from './xlsx-analysis';
import type { ExcelDocument, ExcelHyperlink, ExcelSheet } from './types';
import { ensureSheetXmlPart } from './xlsx-xml-sync';
import { parseCellRef } from './xlsx';

export type FloatingShapeKind = 'rect' | 'roundedRect' | 'oval' | 'arrow' | 'callout';

export interface ExcelFloatingObject {
  id: string;
  kind: 'chart' | 'picture' | 'shape' | 'textbox' | 'slicer';
  sheetIndex: number;
  x: number;
  y: number;
  width: number;
  height: number;
  title?: string;
  text?: string;
  shapeType?: FloatingShapeKind;
  fill?: string;
  stroke?: string;
  dataUrl?: string;
  tableId?: string;
  slicerCol?: string;
}

export type SparklineKind = 'line' | 'column' | 'winloss';

export interface ExcelSparkline {
  id: string;
  sheetIndex: number;
  ref: string;
  dataRange: string;
  kind: SparklineKind;
  color: string;
}

export function readSparklineSeries(sheet: ExcelSheet, dataRange: string): number[] {
  const parts = dataRange.replace(/\$/g, '').split(':');
  const a = parseCellRef(parts[0] ?? '');
  const b = parseCellRef(parts[1] ?? parts[0] ?? '');
  if (!a || !b) return [];
  const r1 = Math.min(a.row, b.row);
  const r2 = Math.max(a.row, b.row);
  const c1 = Math.min(a.col, b.col);
  const c2 = Math.max(a.col, b.col);
  const out: number[] = [];
  for (let r = r1; r <= r2; r++) {
    for (let c = c1; c <= c2; c++) {
      for (const cell of sheet.cells.values()) {
        if (cell.row === r && cell.col === c) {
          const n = Number(cell.value);
          if (Number.isFinite(n)) out.push(n);
          break;
        }
      }
    }
  }
  return out;
}

export function upsertFloatingObject(analysis: ExcelAnalysis, obj: ExcelFloatingObject): void {
  if (!analysis.objects) analysis.objects = [];
  const idx = analysis.objects.findIndex((o) => o.id === obj.id);
  if (idx >= 0) analysis.objects[idx] = obj;
  else analysis.objects.push(obj);
}

export function removeFloatingObject(analysis: ExcelAnalysis, id: string): boolean {
  if (!analysis.objects) return false;
  const before = analysis.objects.length;
  analysis.objects = analysis.objects.filter((o) => o.id !== id);
  return analysis.objects.length < before;
}

export function upsertSparkline(analysis: ExcelAnalysis, sp: ExcelSparkline): void {
  if (!analysis.sparklines) analysis.sparklines = [];
  const idx = analysis.sparklines.findIndex((s) => s.sheetIndex === sp.sheetIndex && s.ref === sp.ref);
  if (idx >= 0) analysis.sparklines[idx] = sp;
  else analysis.sparklines.push(sp);
}

export function removeSparkline(analysis: ExcelAnalysis, sheetIndex: number, ref: string): boolean {
  if (!analysis.sparklines) return false;
  const before = analysis.sparklines.length;
  analysis.sparklines = analysis.sparklines.filter((s) => !(s.sheetIndex === sheetIndex && s.ref === ref));
  return analysis.sparklines.length < before;
}

/** Toggles checkbox metadata + boolean value on a worksheet cell. */
export function toggleCellCheckbox(sheet: ExcelSheet, ref: string, explicit?: boolean): boolean {
  const pos = parseCellRef(ref);
  if (!pos) return false;
  const existing = sheet.cells.get(ref);
  const currentBool = existing?.checkbox ? existing.value.toUpperCase() === 'TRUE' : false;
  const nextVal = explicit !== undefined ? explicit : existing?.checkbox ? !currentBool : true;
  if (existing) {
    existing.checkbox = true;
    existing.type = 'boolean';
    existing.value = nextVal ? 'TRUE' : 'FALSE';
    existing.formula = undefined;
  } else {
    sheet.cells.set(ref, {
      ref,
      row: pos.row,
      col: pos.col,
      value: nextVal ? 'TRUE' : 'FALSE',
      type: 'boolean',
      checkbox: true,
    });
  }
  sheet.maxRow = Math.max(sheet.maxRow, pos.row);
  sheet.maxCol = Math.max(sheet.maxCol, pos.col);
  return nextVal;
}

/** Sets or clears a hyperlink on a worksheet cell and keeps XML `<hyperlinks>` in sync. */
export function setCellHyperlink(sheet: ExcelSheet, ref: string, link: ExcelHyperlink | null): void {
  const pos = parseCellRef(ref);
  if (!pos) return;
  if (!sheet.hyperlinks) sheet.hyperlinks = new Map();
  const root = sheet.xmlRoot ?? ensureSheetXmlPart(sheet);

  if (!link || (!link.target && !link.location)) {
    sheet.hyperlinks.delete(ref);
    const existing = sheet.cells.get(ref);
    if (existing) delete existing.hyperlink;
    const container = findChild(root, 'hyperlinks');
    if (container) {
      container.children = container.children.filter((c) => c.attrs['ref'] !== ref);
    }
    return;
  }

  sheet.hyperlinks.set(ref, link);
  let cell = sheet.cells.get(ref);
  if (!cell) {
    cell = {
      ref,
      row: pos.row,
      col: pos.col,
      value: link.display || link.target || link.location || ref,
      type: 'string',
      hyperlink: link,
    };
    sheet.cells.set(ref, cell);
    sheet.maxRow = Math.max(sheet.maxRow, pos.row);
    sheet.maxCol = Math.max(sheet.maxCol, pos.col);
  } else {
    cell.hyperlink = link;
    if (link.display && cell.value === '') cell.value = link.display;
  }

  let container = findChild(root, 'hyperlinks');
  if (!container) {
    container = { name: 'hyperlinks', attrs: {}, text: '', children: [] };
    root.children.push(container);
  }
  container.children = container.children.filter((c) => c.attrs['ref'] !== ref);
  const attrs: Record<string, string> = { ref };
  if (link.location) attrs['location'] = link.location;
  if (link.tooltip) attrs['tooltip'] = link.tooltip;
  if (link.display) attrs['display'] = link.display;
  if (link.target) attrs['r:id'] = `rIdLink${ref}`;
  container.children.push({ name: 'hyperlink', attrs, text: '', children: [] } satisfies XmlNode);
}

/** Converts a saved structured table back into plain range cells and removes table definition. */
export function convertTableToRange(analysis: ExcelAnalysis, tableId: string): SavedTable | null {
  const target = analysis.tables.find((t) => t.id === tableId) ?? null;
  analysis.tables = analysis.tables.filter((t) => t.id !== tableId);
  analysis.slicers = analysis.slicers.filter((s) => s.tableId !== tableId);
  return target;
}

/** Stores sheet-level theme name in workbook custom properties / analysis metadata. */
export function applyTableStyleOptions(
  analysis: ExcelAnalysis,
  tableId: string,
  patch: Partial<Pick<SavedTable, 'styleName' | 'showHeaderRow' | 'totalRow' | 'showBandedRows' | 'showBandedColumns' | 'showFilterButton'>>,
): SavedTable | null {
  const table = analysis.tables.find((t) => t.id === tableId) ?? null;
  if (!table) return null;
  Object.assign(table, patch);
  return table;
}

export function setWorkbookTheme(doc: ExcelDocument, themeId: string): void {
  addDefinedName(doc, '__OPENERP_THEME__', `"${themeId}"`);
}
