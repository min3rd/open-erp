import fs from 'node:fs';
import { evaluateFormulaDetailed } from '../src/app/core/office/formula.ts';
import type { ExcelSheet } from '../src/app/core/office/types.ts';

const formulas: string[] = JSON.parse(fs.readFileSync(process.env['ARRAY_FORMULAS'] ?? 'plugins/office-webapp/web/scripts/excel-array-formulas.json', 'utf8'));
const oracle: Array<{ formula: string; rows: unknown[][] | null; error?: string }> =
  JSON.parse(fs.readFileSync(process.env['ARRAY_RESULTS'] ?? 'plugins/office-webapp/web/.tmp/excel-array-results.json', 'utf8').replace(/^﻿/, ''));
const sheet: ExcelSheet = { name: 'S', cells: new Map(), maxRow: 1, maxCol: 1, merges: [] };

const normalizeCell = (value: unknown): string => {
  if (value === null || value === undefined) return '';
  if (typeof value === 'boolean') return value ? 'TRUE' : 'FALSE';
  if (typeof value === 'number') return String(value);
  return String(value).trim();
};
const trimMatrix = (rows: string[][]): string[][] => {
  let maxRow = 0;
  let maxCol = 0;
  rows.forEach((row, r) => row.forEach((value, c) => {
    if (value !== '') { maxRow = Math.max(maxRow, r + 1); maxCol = Math.max(maxCol, c + 1); }
  }));
  return rows.slice(0, maxRow).map((row) => row.slice(0, maxCol));
};
const equalCell = (left: string, right: string): boolean => {
  if (left === right) return true;
  const a = Number(left);
  const b = Number(right);
  if (Number.isFinite(a) && Number.isFinite(b)) return Math.abs(a - b) <= Math.max(1e-6, Math.abs(b) * 1e-6);
  return false;
};

const mismatches: Array<Record<string, unknown>> = [];
for (let index = 0; index < formulas.length; index += 1) {
  const formula = formulas[index];
  const excelRows = oracle[index]?.rows;
  if (!excelRows) { mismatches.push({ formula, reason: 'excel-error', error: oracle[index]?.error }); continue; }
  const expected = trimMatrix(excelRows.map((row) => row.map(normalizeCell)));
  const detailed = evaluateFormulaDetailed(sheet, formula);
  const rawMatrix = detailed.matrix ?? [[detailed.raw ?? detailed.value]];
  const actual = trimMatrix(rawMatrix.map((row) => row.map((value) => {
    if (value === null || value === undefined) return '';
    if (typeof value === 'boolean') return value ? 'TRUE' : 'FALSE';
    if (typeof value === 'number') return String(value);
    if (typeof value === 'object' && value !== null && 'code' in value) return String((value as { code: string }).code);
    return String(value).trim();
  })));
  const sameShape = actual.length === expected.length && actual.every((row, r) => row.length === expected[r].length);
  const sameCells = sameShape && actual.every((row, r) => row.every((value, c) => equalCell(value, expected[r][c])));
  if (!sameCells) mismatches.push({ formula, expected, actual });
}
console.log(JSON.stringify({ total: formulas.length, mismatches: mismatches.length, details: mismatches }, null, 2));
