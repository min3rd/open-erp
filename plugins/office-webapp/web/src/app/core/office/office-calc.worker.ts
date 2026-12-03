/// <reference lib="webworker" />
import { recalculateSheet } from './formula';
import { buildCalcDag, calculationOrder, dirtyFormulaCells, type CalcDag } from './excel-calc-dag';
import type { ExcelCalcCell, ExcelCalcDone, ExcelCalcRequest, ExcelCalcSheet } from './excel-calc-protocol';
import type { ExcelCell, ExcelSheet } from './types';

interface SheetState {
  sheet: ExcelSheet;
  dag: CalcDag;
}

const state: SheetState[] = [];

self.onmessage = (event: MessageEvent<ExcelCalcRequest>) => {
  const request = event.data;
  if (!request || typeof request.id !== 'number') return;
  const started = now();
  if (request.type === 'EXCEL_INIT_WORKBOOK') {
    state.length = 0;
    for (const input of request.sheets) state.push(toState(input));
    post({ type: 'EXCEL_CALC_DONE', id: request.id, sheetIndex: 0, changed: [], order: [], values: {}, durationMs: now() - started, usedWorker: true });
    return;
  }

  const sheetIndex = 'sheetIndex' in request && request.sheetIndex !== undefined ? request.sheetIndex : 0;
  const target = state[sheetIndex];
  if (!target) {
    post({ type: 'EXCEL_CALC_DONE', id: request.id, sheetIndex, changed: [], order: [], values: {}, durationMs: now() - started, usedWorker: true });
    return;
  }

  let changedRefs: string[] = [];
  switch (request.type) {
    case 'EXCEL_SET_CELL':
      writeCell(target.sheet, request.cell);
      changedRefs = [request.cell.ref];
      break;
    case 'EXCEL_SET_RANGE':
      for (const cell of request.cells) writeCell(target.sheet, cell);
      changedRefs = request.cells.map((cell) => cell.ref);
      break;
    case 'EXCEL_INSERT_ROWS':
      changedRefs = shiftCells(target.sheet, 'row', request.start, request.count, true);
      break;
    case 'EXCEL_DELETE_ROWS':
      changedRefs = shiftCells(target.sheet, 'row', request.start, request.count, false);
      break;
    case 'EXCEL_INSERT_COLS':
      changedRefs = shiftCells(target.sheet, 'col', request.start, request.count, true);
      break;
    case 'EXCEL_DELETE_COLS':
      changedRefs = shiftCells(target.sheet, 'col', request.start, request.count, false);
      break;
    case 'EXCEL_RECALC':
      changedRefs = [...target.dag.formulas.keys()];
      break;
    default:
      break;
  }

  const dirty = dirtyFormulaCells(target.dag, changedRefs);
  const order = calculationOrder(target.dag, dirty);
  const values: Record<string, string> = {};
  for (const ref of order) {
    const cell = target.sheet.cells.get(ref);
    if (cell) values[ref] = cell.value;
  }
  if (dirty.length) recalculateSheet(target.sheet);
  for (const ref of dirty) {
    const cell = target.sheet.cells.get(ref);
    if (cell) values[ref] = cell.value;
  }
  target.dag = buildCalcDag(target.sheet);
  post({ type: 'EXCEL_CALC_DONE', id: request.id, sheetIndex, changed: dirty, order, values, durationMs: now() - started, usedWorker: true });
};

function toState(input: ExcelCalcSheet): SheetState {
  const cells = new Map<string, ExcelCell>();
  let maxRow = 0;
  let maxCol = 0;
  for (const inputCell of input.cells) {
    const match = /^([A-Z]+)(\d+)$/i.exec(inputCell.ref);
    let col = 0;
    if (match) for (const char of match[1].toUpperCase()) col = col * 26 + char.charCodeAt(0) - 64;
    const row = match ? Number(match[2]) : 0;
    maxRow = Math.max(maxRow, row);
    maxCol = Math.max(maxCol, col);
    cells.set(inputCell.ref, {
      ref: inputCell.ref, row, col, value: inputCell.value, formula: inputCell.formula,
      type: (inputCell.type as ExcelCell['type']) ?? 'string',
    });
  }
  const sheet: ExcelSheet = { name: input.name, cells, maxRow, maxCol, merges: [] };
  return { sheet, dag: buildCalcDag(sheet) };
}

function writeCell(sheet: ExcelSheet, input: ExcelCalcCell): void {
  const existing = sheet.cells.get(input.ref);
  if (existing) {
    existing.value = input.value;
    existing.formula = input.formula;
    return;
  }
  const match = /^([A-Z]+)(\d+)$/i.exec(input.ref);
  let col = 0;
  if (match) for (const char of match[1].toUpperCase()) col = col * 26 + char.charCodeAt(0) - 64;
  const row = match ? Number(match[2]) : 0;
  sheet.cells.set(input.ref, {
    ref: input.ref, row, col, value: input.value, formula: input.formula,
    type: (input.type as ExcelCell['type']) ?? 'string',
  });
}

function shiftCells(sheet: ExcelSheet, axis: 'row' | 'col', start: number, count: number, insert: boolean): string[] {
  const affected: string[] = [];
  const moved = new Map<string, ExcelCell>();
  for (const cell of sheet.cells.values()) {
    const position = axis === 'row' ? cell.row : cell.col;
    if (position >= start) {
      const delta = insert ? count : -count;
      const next = position + delta;
      if (next < 1) continue;
      const ref = axis === 'row' ? `${columnLetters(cell.col)}${next}` : `${columnLetters(next)}${cell.row}`;
      moved.set(ref, { ...cell, ref, row: axis === 'row' ? next : cell.row, col: axis === 'col' ? next : cell.col });
      affected.push(ref);
    } else {
      moved.set(cell.ref, cell);
    }
  }
  sheet.cells = moved;
  return affected;
}

function columnLetters(col: number): string {
  let value = Math.max(1, col);
  let out = '';
  while (value > 0) {
    const rem = (value - 1) % 26;
    out = String.fromCharCode(65 + rem) + out;
    value = Math.floor((value - 1) / 26);
  }
  return out;
}

function now(): number {
  return typeof performance !== 'undefined' ? performance.now() : Date.now();
}

function post(message: ExcelCalcDone): void {
  (self as DedicatedWorkerGlobalScope).postMessage(message);
}
