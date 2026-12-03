import { attr, findChild, findChildren, type XmlNode } from '../binary/xml';
import type { ExcelCell, ExcelSheet } from './types';
import { numberToColumn, parseCellRef } from './xlsx';
import { shiftFormulaRefs } from './formula';

export interface SheetFilter {
  column: number;
  value: string;
}

export interface SortKey {
  column: number;
  ascending: boolean;
}

/** Bounds of the block that a sort operates on (1-based, inclusive). */
export interface SortRangeOptions {
  firstRow?: number;
  lastRow?: number;
  firstCol?: number;
  lastCol?: number;
  /** When true the first row of the range is a header and never moves. */
  hasHeader?: boolean;
}

export interface SheetRegion {
  firstRow: number;
  lastRow: number;
  firstCol: number;
  lastCol: number;
}

export function sortSheet(sheet: ExcelSheet, column: number, ascending: boolean): boolean {
  return sortSheetKeys(sheet, [{ column, ascending }]);
}

/**
 * Legacy whole-sheet sort: rows 2..maxRow, every column.
 * Kept so older call sites (and the smoke suite) keep their exact behaviour.
 */
export function sortSheetKeys(sheet: ExcelSheet, keys: SortKey[]): boolean {
  return sortSheetRange(sheet, keys, { firstRow: 2, lastRow: sheet.maxRow, firstCol: 1, lastCol: sheet.maxCol, hasHeader: false });
}

/**
 * Sorts the rows of `options` in place, keeping cells outside the range untouched.
 * Relative formula references move with their row, exactly like Excel.
 */
export function sortSheetRange(sheet: ExcelSheet, keys: SortKey[], options: SortRangeOptions = {}): boolean {
  if (!keys.length) return false;
  const maxRow = Math.max(sheet.maxRow, 0);
  const maxCol = Math.max(sheet.maxCol, 0);
  if (!maxRow || !maxCol) return false;
  const firstRow = Math.max(1, Math.floor(options.firstRow ?? 1));
  const lastRow = Math.min(maxRow, Math.floor(options.lastRow ?? maxRow));
  const firstCol = Math.max(1, Math.floor(options.firstCol ?? 1));
  const lastCol = Math.min(maxCol, Math.floor(options.lastCol ?? maxCol));
  if (firstRow > lastRow || firstCol > lastCol) return false;
  const startRow = (options.hasHeader ?? false) && lastRow > firstRow ? firstRow + 1 : firstRow;
  // Sorting a single data row is a no-op, but it must not be reported as a failure.
  if (startRow >= lastRow) return false;
  // Excel refuses to sort across merged cells because the merge geometry would not follow.
  if (sheet.merges.some((merge) => mergeIntersects(merge, startRow, lastRow, firstCol, lastCol))) return false;

  const rows: Array<{ cells: ExcelCell[] }> = [];
  for (let row = startRow; row <= lastRow; row++) {
    const cells: ExcelCell[] = [];
    for (let col = firstCol; col <= lastCol; col++) {
      const cell = sheet.cells.get(`${numberToColumn(col)}${row}`);
      if (cell) cells.push(cell);
    }
    rows.push({ cells });
  }
  const valueOf = (cells: ExcelCell[], column: number): string =>
    cells.find((item) => item.col === column)?.value ?? '';
  rows.sort((left, right) => {
    for (const key of keys) {
      const a = valueOf(left.cells, key.column);
      const b = valueOf(right.cells, key.column);
      // Blanks always sort last, regardless of direction (Excel behaviour).
      const aEmpty = a.trim() === '';
      const bEmpty = b.trim() === '';
      if (aEmpty && bEmpty) continue;
      if (aEmpty) return 1;
      if (bEmpty) return -1;
      const numberA = Number(a.replace(/,/g, ''));
      const numberB = Number(b.replace(/,/g, ''));
      const compare = Number.isFinite(numberA) && Number.isFinite(numberB)
        ? numberA - numberB
        : a.localeCompare(b, 'vi');
      if (compare !== 0) return key.ascending ? compare : -compare;
    }
    return 0;
  });

  for (let row = startRow; row <= lastRow; row++) {
    for (let col = firstCol; col <= lastCol; col++) sheet.cells.delete(`${numberToColumn(col)}${row}`);
  }
  const movedRefs = new Map<string, string>();
  rows.forEach((entry, index) => {
    const row = startRow + index;
    for (const source of entry.cells) {
      const ref = `${numberToColumn(source.col)}${row}`;
      const delta = row - source.row;
      const cell: ExcelCell = { ...source, row, ref };
      if (source.formula && delta !== 0) cell.formula = shiftFormulaRefs(source.formula, delta, 0);
      movedRefs.set(source.ref, ref);
      sheet.cells.set(ref, cell);
    }
  });

  sheet.comments = remapRefMap(sheet.comments, movedRefs);
  sheet.threads = remapRefMap(sheet.threads, movedRefs);
  sheet.hyperlinks = remapRefMap(sheet.hyperlinks, movedRefs);

  rebuildSheetData(sheet);
  return true;
}

function remapRefMap<T>(map: Map<string, T> | undefined, mapping: Map<string, string>): Map<string, T> | undefined {
  if (!map?.size || !mapping.size) return map;
  const next = new Map<string, T>();
  for (const [ref, value] of map) next.set(mapping.get(ref) ?? ref, value);
  return next;
}

function mergeIntersects(merge: string, firstRow: number, lastRow: number, firstCol: number, lastCol: number): boolean {
  const parts = merge.split(':');
  const start = parts[0] ? parseCellRef(parts[0]) : null;
  if (!start) return false;
  const end = parts[1] ? parseCellRef(parts[1]) : start;
  if (!end) return false;
  // A 1x1 "merge" (e.g. `<mergeCell ref="A4:A4"/>` emitted by many exporters) does not
  // constrain row movement, so it must never disable sorting.
  if (start.row === end.row && start.col === end.col) return false;
  return start.row <= lastRow && end.row >= firstRow && start.col <= lastCol && end.col >= firstCol;
}

/**
 * Excel's "current region": the contiguous block of non-empty cells around `row`/`col`.
 * Returns null when the cell itself is empty.
 */
export function currentRegion(sheet: ExcelSheet, row: number, col: number): SheetRegion | null {
  const maxRow = Math.max(sheet.maxRow, 1);
  const maxCol = Math.max(sheet.maxCol, 1);
  if (row < 1 || col < 1 || row > maxRow || col > maxCol) return null;
  const occupied = (r: number, c: number): boolean => {
    const cell = sheet.cells.get(`${numberToColumn(c)}${r}`);
    return !!cell && (cell.value !== '' || !!cell.formula);
  };
  if (!occupied(row, col)) return null;
  let firstRow = row;
  let lastRow = row;
  let firstCol = col;
  let lastCol = col;
  let changed = true;
  let guard = 0;
  while (changed && guard++ < 10000) {
    changed = false;
    if (firstRow > 1) {
      for (let c = firstCol; c <= lastCol; c++) if (occupied(firstRow - 1, c)) { firstRow--; changed = true; break; }
    }
    if (!changed && lastRow < maxRow) {
      for (let c = firstCol; c <= lastCol; c++) if (occupied(lastRow + 1, c)) { lastRow++; changed = true; break; }
    }
    if (!changed && firstCol > 1) {
      for (let r = firstRow; r <= lastRow; r++) if (occupied(r, firstCol - 1)) { firstCol--; changed = true; break; }
    }
    if (!changed && lastCol < maxCol) {
      for (let r = firstRow; r <= lastRow; r++) if (occupied(r, lastCol + 1)) { lastCol++; changed = true; break; }
    }
  }
  return { firstRow, lastRow, firstCol, lastCol };
}

export function findInSheet(sheet: ExcelSheet, query: string): ExcelCell[] {
  const needle = query.trim().toLowerCase();
  if (!needle) return [];
  return [...sheet.cells.values()]
    .filter((cell) => cell.value.toLowerCase().includes(needle)
      || (cell.formula ?? '').toLowerCase().includes(needle)
      || cell.ref.toLowerCase().includes(needle))
    .sort((a, b) => a.row - b.row || a.col - b.col);
}

export function visibleRows(sheet: ExcelSheet, filter: SheetFilter | null, startRow = 2): Set<number> | null {
  if (!filter || !filter.value.trim()) return null;
  const needle = filter.value.trim().toLowerCase();
  const visible = new Set<number>();
  const first = Math.max(1, Math.floor(startRow));
  for (let row = 1; row < first; row++) visible.add(row);
  for (let row = first; row <= sheet.maxRow; row++) {
    const cell = sheet.cells.get(`${numberToColumn(filter.column)}${row}`);
    if ((cell?.value ?? '').toLowerCase().includes(needle)) visible.add(row);
  }
  return visible;
}

export function rebuildSheetData(sheet: ExcelSheet): void {
  const root = sheet.xmlRoot;
  if (!root) return;
  let sheetData = findChild(root, 'sheetData');
  if (!sheetData) {
    sheetData = { name: 'sheetData', attrs: {}, text: '', children: [] };
    const at = root.children.findIndex((child) =>
      child.name === 'sheetCalcPr' || child.name === 'sheetProtection' || child.name === 'mergeCells'
      || child.name === 'conditionalFormatting' || child.name === 'dataValidations'
      || child.name === 'autoFilter' || child.name === 'tableParts');
    root.children.splice(at < 0 ? root.children.length : at, 0, sheetData);
  }
  const rows = new Map<number, ExcelCell[]>();
  for (const cell of sheet.cells.values()) {
    const list = rows.get(cell.row) ?? [];
    list.push(cell);
    rows.set(cell.row, list);
  }
  const children: XmlNode[] = [];
  for (const row of [...rows.keys()].sort((a, b) => a - b)) {
    const cells = rows.get(row) ?? [];
    const rowNode: XmlNode = { name: 'row', attrs: { r: String(row) }, text: '', children: [] };
    for (const cell of [...cells].sort((a, b) => a.col - b.col)) {
      rowNode.children.push(buildCellNode(cell));
    }
    children.push(rowNode);
  }
  sheetData.children = children;
  let maxRow = 0;
  let maxCol = 0;
  for (const cell of sheet.cells.values()) {
    maxRow = Math.max(maxRow, cell.row);
    maxCol = Math.max(maxCol, cell.col);
  }
  sheet.maxRow = maxRow;
  sheet.maxCol = maxCol;
}

function buildCellNode(cell: ExcelCell): XmlNode {
  const attrs: Record<string, string> = { r: cell.ref };
  if (cell.styleIndex !== undefined) attrs['s'] = String(cell.styleIndex);
  const children: XmlNode[] = [];
  if (cell.formula) children.push({ name: 'f', attrs: {}, text: cell.formula.replace(/^=/, ''), children: [] });
  let value = cell.value;
  if (!cell.formula) {
    if (cell.type === 'string') {
      attrs['t'] = 'inlineStr';
      children.push({ name: 'is', attrs: {}, text: '', children: [
        { name: 't', attrs: { 'xml:space': 'preserve' }, text: value, children: [] },
      ] });
      const node: XmlNode = { name: 'c', attrs, text: '', children };
      cell.xmlNode = node;
      return node;
    }
    if (cell.type === 'boolean') {
      attrs['t'] = 'b';
      value = value.toUpperCase() === 'TRUE' ? '1' : '0';
    } else if (cell.type === 'error') {
      attrs['t'] = 'e';
    }
  } else if (cell.type === 'string') {
    attrs['t'] = 'str';
  } else if (cell.type === 'boolean') {
    attrs['t'] = 'b';
    value = value.toUpperCase() === 'TRUE' ? '1' : '0';
  }
  if (value !== '') children.push({ name: 'v', attrs: {}, text: value, children: [] });
  const node: XmlNode = { name: 'c', attrs, text: '', children };
  cell.xmlNode = node;
  return node;
}
