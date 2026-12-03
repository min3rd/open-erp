import type { ExcelCell, ExcelDocument, ExcelSheet } from './types';
import { parseConditionalRules, rangeContains, styleFor, type ConditionalRule } from './conditional';
import { rebuildSheetData } from './excel-sort';
import { parseUserCellInput } from './excel-input';
import { evaluateFormulaDetailed, recalculateWorkbook, recalculateSheet } from './formula';
import { parseValidations } from './validation';
import { numberToColumn, parseCellRef } from './xlsx';

export type GoToSpecialKind = 'blanks' | 'constants' | 'formulas' | 'errors' | 'comments' | 'cf' | 'dv';

/** Parses A1 or A1:B5 into ordered 1-based bounds. */
export function rangeBounds(range: string): { r1: number; r2: number; c1: number; c2: number } | null {
  const parts = range.trim().toUpperCase().split(':');
  const a = parseCellRef(parts[0] ?? '');
  if (!a) return null;
  const b = parts[1] ? parseCellRef(parts[1]) : a;
  if (!b) return null;
  return {
    r1: Math.min(a.row, b.row),
    r2: Math.max(a.row, b.row),
    c1: Math.min(a.col, b.col),
    c2: Math.max(a.col, b.col),
  };
}

/** Splits each cell in `range` by `delimiter` into consecutive columns to the right. */
export function textToColumns(sheet: ExcelSheet, range: string, delimiter: string, consecutiveAsOne = false): number {
  const b = rangeBounds(range);
  if (!b || !delimiter) return 0;
  let splitCount = 0;
  const sep = delimiter === '\\t' ? '\t' : delimiter;
  for (let row = b.r1; row <= b.r2; row++) {
    const srcRef = `${numberToColumn(b.c1)}${row}`;
    const src = sheet.cells.get(srcRef);
    const raw = src?.value ?? '';
    if (!raw.includes(sep)) continue;
    let parts = raw.split(sep);
    if (consecutiveAsOne) parts = parts.filter((p) => p.length > 0);
    parts.forEach((part, offset) => {
      const col = b.c1 + offset;
      const ref = `${numberToColumn(col)}${row}`;
      const parsed = parseUserCellInput(part.trim());
      sheet.cells.set(ref, { ref, row, col, value: parsed.value, type: parsed.type });
      sheet.maxRow = Math.max(sheet.maxRow, row);
      sheet.maxCol = Math.max(sheet.maxCol, col);
    });
    splitCount++;
  }
  rebuildSheetData(sheet);
  return splitCount;
}

/** Removes duplicate rows across `range` keyed by `keyColumns` (1-based sheet column indices). */
export function removeDuplicates(
  sheet: ExcelSheet,
  range: string,
  keyColumns?: number[],
  hasHeader = true,
): { removed: number; kept: number } {
  const b = rangeBounds(range);
  if (!b) return { removed: 0, kept: 0 };
  const cols = keyColumns?.length
    ? keyColumns
    : Array.from({ length: b.c2 - b.c1 + 1 }, (_, i) => b.c1 + i);
  const startRow = hasHeader && b.r2 > b.r1 ? b.r1 + 1 : b.r1;
  const seen = new Set<string>();
  const keptRows: Array<Map<number, ExcelCell>> = [];
  let removed = 0;

  for (let row = startRow; row <= b.r2; row++) {
    const key = cols.map((c) => (sheet.cells.get(`${numberToColumn(c)}${row}`)?.value ?? '').trim()).join('\u0001');
    if (seen.has(key)) {
      removed++;
      continue;
    }
    seen.add(key);
    const rowCells = new Map<number, ExcelCell>();
    for (let c = b.c1; c <= b.c2; c++) {
      const cell = sheet.cells.get(`${numberToColumn(c)}${row}`);
      if (cell) rowCells.set(c, cell);
    }
    keptRows.push(rowCells);
  }

  for (let row = startRow; row <= b.r2; row++) {
    for (let c = b.c1; c <= b.c2; c++) sheet.cells.delete(`${numberToColumn(c)}${row}`);
  }
  keptRows.forEach((rowCells, idx) => {
    const row = startRow + idx;
    for (const [col, cell] of rowCells) {
      const ref = `${numberToColumn(col)}${row}`;
      sheet.cells.set(ref, { ...cell, row, col, ref });
    }
  });
  rebuildSheetData(sheet);
  return { removed, kept: keptRows.length };
}

/**
 * Infers a transformation from an adjacent source column and example cell at `(seedRow, targetCol)`,
 * then fills downward across contiguous populated source rows.
 */
export function flashFillColumn(sheet: ExcelSheet, targetCol: number, seedRow = 2): number {
  const srcCol = targetCol > 1 ? targetCol - 1 : targetCol + 1;
  const seedTarget = sheet.cells.get(`${numberToColumn(targetCol)}${seedRow}`)?.value?.trim() ?? '';
  const seedSrc = sheet.cells.get(`${numberToColumn(srcCol)}${seedRow}`)?.value?.trim() ?? '';
  if (!seedTarget || !seedSrc) return 0;

  let transform: (s: string) => string;
  if (seedTarget === seedSrc.toUpperCase()) {
    transform = (s) => s.toUpperCase();
  } else if (seedTarget === seedSrc.toLowerCase()) {
    transform = (s) => s.toLowerCase();
  } else {
    const tokens = seedSrc.split(/\s+/);
    const tokenIdx = tokens.findIndex((t) => t.toLowerCase() === seedTarget.toLowerCase());
    if (tokenIdx >= 0) {
      transform = (s) => {
        const parts = s.trim().split(/\s+/);
        return parts[tokenIdx] ?? parts[parts.length - 1] ?? '';
      };
    } else if (seedTarget.includes('@') && seedSrc.includes(' ')) {
      const domain = seedTarget.slice(seedTarget.indexOf('@'));
      transform = (s) => `${s.trim().toLowerCase().replace(/\s+/g, '.')}${domain}`;
    } else {
      const prefix = seedTarget.endsWith(seedSrc) ? seedTarget.slice(0, seedTarget.length - seedSrc.length) : '';
      const suffix = !prefix && seedTarget.startsWith(seedSrc) ? seedTarget.slice(seedSrc.length) : '';
      transform = prefix || suffix
        ? (s) => `${prefix}${s}${suffix}`
        : (s) => s;
    }
  }

  let updated = 0;
  for (let row = seedRow + 1; row <= Math.max(sheet.maxRow, seedRow + 100); row++) {
    const src = sheet.cells.get(`${numberToColumn(srcCol)}${row}`)?.value?.trim() ?? '';
    if (!src) break;
    const ref = `${numberToColumn(targetCol)}${row}`;
    const existing = sheet.cells.get(ref);
    if (existing?.value) continue;
    const out = transform(src);
    const parsed = parseUserCellInput(out);
    sheet.cells.set(ref, { ref, row, col: targetCol, value: parsed.value, type: parsed.type });
    sheet.maxRow = Math.max(sheet.maxRow, row);
    sheet.maxCol = Math.max(sheet.maxCol, targetCol);
    updated++;
  }
  if (updated) rebuildSheetData(sheet);
  return updated;
}

/** Collects sorted unique non-empty values from a sheet column (starting at row 2 by default). */
export function uniqueColumnValues(sheet: ExcelSheet, col: number, startRow = 2): string[] {
  const seen = new Set<string>();
  for (let r = startRow; r <= sheet.maxRow; r++) {
    const v = sheet.cells.get(`${numberToColumn(col)}${r}`)?.value ?? '';
    if (v !== '') seen.add(v);
  }
  return [...seen].sort((a, b) => a.localeCompare(b, 'vi'));
}

export function groupRows(sheet: ExcelSheet, r1: number, r2: number, delta: 1 | -1): void {
  if (!sheet.outline) sheet.outline = {};
  if (!sheet.outline.rows) sheet.outline.rows = new Map();
  for (let r = Math.min(r1, r2); r <= Math.max(r1, r2); r++) {
    const next = Math.max(0, Math.min(7, (sheet.outline.rows.get(r) ?? 0) + delta));
    if (next === 0) sheet.outline.rows.delete(r);
    else sheet.outline.rows.set(r, next);
  }
}

export function groupCols(sheet: ExcelSheet, c1: number, c2: number, delta: 1 | -1): void {
  if (!sheet.outline) sheet.outline = {};
  if (!sheet.outline.cols) sheet.outline.cols = new Map();
  for (let c = Math.min(c1, c2); c <= Math.max(c1, c2); c++) {
    const next = Math.max(0, Math.min(7, (sheet.outline.cols.get(c) ?? 0) + delta));
    if (next === 0) sheet.outline.cols.delete(c);
    else sheet.outline.cols.set(c, next);
  }
}

export type SubtotalFn = 'SUM' | 'COUNT' | 'AVERAGE' | 'MIN' | 'MAX';

/** Inserts an automatic subtotal row after each group change in `groupCol` summarizing `valueCol`. */
export function computeSubtotal(
  sheet: ExcelSheet,
  groupCol: number,
  valueCol: number,
  fn: SubtotalFn = 'SUM',
): number {
  if (sheet.maxRow < 2) return 0;
  const groups: Array<{ label: string; startRow: number; endRow: number }> = [];
  let curLabel = sheet.cells.get(`${numberToColumn(groupCol)}2`)?.value ?? '';
  let startRow = 2;
  for (let r = 2; r <= sheet.maxRow; r++) {
    const label = sheet.cells.get(`${numberToColumn(groupCol)}${r}`)?.value ?? '';
    if (label !== curLabel) {
      groups.push({ label: curLabel, startRow, endRow: r - 1 });
      curLabel = label;
      startRow = r;
    }
  }
  groups.push({ label: curLabel, startRow, endRow: sheet.maxRow });

  const sumRow = sheet.maxRow + 1;
  const totalRefs: string[] = [];
  let cursor = sumRow;
  const fnName = fn === 'SUM' ? 'SUM' : fn === 'COUNT' ? 'COUNT' : fn === 'AVERAGE' ? 'AVERAGE' : fn === 'MIN' ? 'MIN' : 'MAX';
  const valColLet = numberToColumn(valueCol);
  const grpColLet = numberToColumn(groupCol);

  for (const g of groups) {
    const labelRef = `${grpColLet}${cursor}`;
    const valRef = `${valColLet}${cursor}`;
    sheet.cells.set(labelRef, { ref: labelRef, row: cursor, col: groupCol, value: `${g.label} (${fnName})`, type: 'string' });
    const formula = `=${fnName}(${valColLet}${g.startRow}:${valColLet}${g.endRow})`;
    const res = evaluateFormulaDetailed(sheet, formula, undefined, valRef);
    sheet.cells.set(valRef, { ref: valRef, row: cursor, col: valueCol, formula, value: res.value, type: res.type });
    totalRefs.push(valRef);
    cursor++;
  }
  sheet.maxRow = Math.max(sheet.maxRow, cursor - 1);
  sheet.maxCol = Math.max(sheet.maxCol, groupCol, valueCol);
  rebuildSheetData(sheet);
  return totalRefs.length;
}

/** Locates all cells matching a Go To Special criterion inside `searchRange` or used sheet bounds. */
export function findSpecialCells(
  sheet: ExcelSheet,
  kind: GoToSpecialKind,
  searchRange?: string,
  rules?: ConditionalRule[],
): string[] {
  const b = searchRange ? rangeBounds(searchRange) : null;
  const r1 = b ? b.r1 : 1;
  const r2 = b ? b.r2 : Math.max(1, sheet.maxRow);
  const c1 = b ? b.c1 : 1;
  const c2 = b ? b.c2 : Math.max(1, sheet.maxCol);
  const cfRules = rules ?? parseConditionalRules(sheet);
  const dvRules = parseValidations(sheet);
  const out: string[] = [];

  for (let r = r1; r <= r2; r++) {
    for (let c = c1; c <= c2; c++) {
      const ref = `${numberToColumn(c)}${r}`;
      const cell = sheet.cells.get(ref);
      switch (kind) {
        case 'blanks':
          if (!cell || (cell.value === '' && !cell.formula)) out.push(ref);
          break;
        case 'constants':
          if (cell && !cell.formula && cell.value !== '' && cell.type !== 'empty') out.push(ref);
          break;
        case 'formulas':
          if (cell?.formula) out.push(ref);
          break;
        case 'errors':
          if (cell && (cell.type === 'error' || cell.value.startsWith('#'))) out.push(ref);
          break;
        case 'comments':
          if (sheet.comments?.has(ref) || sheet.threads?.has(ref)) out.push(ref);
          break;
        case 'cf':
          if (cfRules.some((rule) => rangeContains(rule.range, ref) || Boolean(styleFor([rule], ref, Number(cell?.value ?? 0), sheet)))) {
            out.push(ref);
          }
          break;
        case 'dv':
          if (dvRules.some((rule) => rule.ranges.some((rng) => rangeContains(rng, ref)))) out.push(ref);
          break;
      }
    }
  }
  return out;
}

/**
 * Numeric secant solver that adjusts `changingRef` until formula cell `targetRef` converges near `goalValue`.
 */
export function goalSeek(
  sheet: ExcelSheet,
  doc: ExcelDocument | undefined,
  targetRef: string,
  goalValue: number,
  changingRef: string,
  maxIter = 80,
): { converged: boolean; iterations: number; value: number; targetResult: number } {
  const cp = parseCellRef(changingRef);
  const tp = parseCellRef(targetRef);
  if (!cp || !tp) return { converged: false, iterations: 0, value: 0, targetResult: NaN };

  const evalTarget = (x: number): number => {
    const existing = sheet.cells.get(changingRef);
    sheet.cells.set(changingRef, {
      ...(existing ?? { ref: changingRef, row: cp.row, col: cp.col, type: 'number' }),
      formula: undefined,
      value: String(x),
      type: 'number',
    });
    if (doc) recalculateWorkbook(doc);
    else recalculateSheet(sheet);
    return Number((sheet.cells.get(targetRef)?.value ?? 'NaN').replace(/,/g, ''));
  };

  let x0 = Number((sheet.cells.get(changingRef)?.value ?? '0').replace(/,/g, '')) || 0;
  let y0 = evalTarget(x0);
  if (!Number.isFinite(y0)) return { converged: false, iterations: 0, value: x0, targetResult: y0 };
  if (Math.abs(y0 - goalValue) <= 1e-6) return { converged: true, iterations: 0, value: x0, targetResult: y0 };

  let x1 = x0 === 0 ? 1 : x0 * 1.05;
  let y1 = evalTarget(x1);
  let iter = 1;
  while (iter < maxIter) {
    if (!Number.isFinite(y1)) break;
    if (Math.abs(y1 - goalValue) <= 1e-6) {
      rebuildSheetData(sheet);
      return { converged: true, iterations: iter, value: x1, targetResult: y1 };
    }
    const dy = y1 - y0;
    const nextX = Math.abs(dy) < 1e-12
      ? x1 + (goalValue - y1) * 0.5
      : x1 - ((y1 - goalValue) * (x1 - x0)) / dy;
    x0 = x1;
    y0 = y1;
    x1 = Number.isFinite(nextX) ? nextX : x1 + 1;
    y1 = evalTarget(x1);
    iter++;
  }
  rebuildSheetData(sheet);
  return { converged: Math.abs(y1 - goalValue) <= 1e-3, iterations: iter, value: x1, targetResult: y1 };
}

/** Computes a 1-variable or 2-variable What-If Data Table in `tableRange`. */
export function computeDataTable(
  sheet: ExcelSheet,
  doc: ExcelDocument | undefined,
  tableRange: string,
  rowInputRef?: string,
  colInputRef?: string,
): number {
  const b = rangeBounds(tableRange);
  if (!b || b.r2 <= b.r1 || b.c2 <= b.c1) return 0;
  const origRowVal = rowInputRef ? sheet.cells.get(rowInputRef)?.value ?? '' : '';
  const origColVal = colInputRef ? sheet.cells.get(colInputRef)?.value ?? '' : '';
  const rPos = rowInputRef ? parseCellRef(rowInputRef) : null;
  const cPos = colInputRef ? parseCellRef(colInputRef) : null;
  const cornerRef = `${numberToColumn(b.c1)}${b.r1}`;
  let updated = 0;

  const setInput = (ref: string | undefined, pos: { row: number; col: number } | null, v: string) => {
    if (!ref || !pos) return;
    const prev = sheet.cells.get(ref);
    const parsed = parseUserCellInput(v);
    sheet.cells.set(ref, {
      ...(prev ?? { ref, row: pos.row, col: pos.col }),
      formula: undefined,
      value: parsed.value,
      type: parsed.type,
    });
  };

  for (let r = b.r1 + 1; r <= b.r2; r++) {
    const colInputVal = sheet.cells.get(`${numberToColumn(b.c1)}${r}`)?.value ?? '';
    for (let c = b.c1 + 1; c <= b.c2; c++) {
      const rowInputVal = sheet.cells.get(`${numberToColumn(c)}${b.r1}`)?.value ?? '';
      if (colInputRef) setInput(colInputRef, cPos, colInputVal);
      if (rowInputRef) setInput(rowInputRef, rPos, rowInputVal);
      if (doc) recalculateWorkbook(doc);
      else recalculateSheet(sheet);
      const val = sheet.cells.get(cornerRef)?.value ?? '';
      const outRef = `${numberToColumn(c)}${r}`;
      const p = parseUserCellInput(val);
      sheet.cells.set(outRef, { ref: outRef, row: r, col: c, value: p.value, type: p.type });
      updated++;
    }
  }
  if (colInputRef) setInput(colInputRef, cPos, origColVal);
  if (rowInputRef) setInput(rowInputRef, rPos, origRowVal);
  if (doc) recalculateWorkbook(doc);
  else recalculateSheet(sheet);
  rebuildSheetData(sheet);
  return updated;
}

/** Exports the active sheet rows as JSON (using row 1 headers when non-empty). */
export function exportSheetJson(sheet: ExcelSheet): string {
  const maxR = Math.max(1, sheet.maxRow);
  const maxC = Math.max(1, sheet.maxCol);
  const headers: string[] = [];
  for (let c = 1; c <= maxC; c++) {
    headers.push(sheet.cells.get(`${numberToColumn(c)}1`)?.value?.trim() || numberToColumn(c));
  }
  const rows: Array<Record<string, string>> = [];
  for (let r = 2; r <= maxR; r++) {
    const obj: Record<string, string> = {};
    let hasValue = false;
    for (let c = 1; c <= maxC; c++) {
      const v = sheet.cells.get(`${numberToColumn(c)}${r}`)?.value ?? '';
      if (v !== '') hasValue = true;
      obj[headers[c - 1]] = v;
    }
    if (hasValue) rows.push(obj);
  }
  return JSON.stringify(rows, null, 2);
}

/** Imports an array of JSON objects or 2D array into `sheet` starting at A1. */
export function importJsonToSheet(sheet: ExcelSheet, jsonText: string): number {
  const parsed = JSON.parse(jsonText) as unknown;
  if (!Array.isArray(parsed) || !parsed.length) return 0;
  let rowsAdded = 0;
  if (Array.isArray(parsed[0])) {
    (parsed as unknown[][]).forEach((row, rIdx) => {
      row.forEach((cellVal, cIdx) => {
        const r = rIdx + 1;
        const c = cIdx + 1;
        const ref = `${numberToColumn(c)}${r}`;
        const p = parseUserCellInput(String(cellVal ?? ''));
        sheet.cells.set(ref, { ref, row: r, col: c, value: p.value, type: p.type });
        sheet.maxRow = Math.max(sheet.maxRow, r);
        sheet.maxCol = Math.max(sheet.maxCol, c);
      });
      rowsAdded++;
    });
  } else {
    const objs = parsed as Array<Record<string, unknown>>;
    const keys = [...new Set(objs.flatMap((o) => Object.keys(o)))];
    keys.forEach((k, cIdx) => {
      const ref = `${numberToColumn(cIdx + 1)}1`;
      sheet.cells.set(ref, { ref, row: 1, col: cIdx + 1, value: k, type: 'string' });
    });
    objs.forEach((o, rIdx) => {
      const r = rIdx + 2;
      keys.forEach((k, cIdx) => {
        const c = cIdx + 1;
        const ref = `${numberToColumn(c)}${r}`;
        const raw = o[k] === undefined || o[k] === null ? '' : String(o[k]);
        const p = parseUserCellInput(raw);
        sheet.cells.set(ref, { ref, row: r, col: c, value: p.value, type: p.type });
      });
      rowsAdded++;
    });
    sheet.maxRow = Math.max(sheet.maxRow, objs.length + 1);
    sheet.maxCol = Math.max(sheet.maxCol, keys.length);
  }
  rebuildSheetData(sheet);
  return rowsAdded;
}
