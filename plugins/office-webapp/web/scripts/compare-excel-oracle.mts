import fs from 'node:fs';
import { evaluateFormulaDetailed } from '../src/app/core/office/formula.ts';
import type { ExcelSheet } from '../src/app/core/office/types.ts';

const formulas: string[] = JSON.parse(fs.readFileSync(process.env['ORACLE_FORMULAS'] ?? 'plugins/office-webapp/web/scripts/excel-oracle-formulas.json', 'utf8'));
const oracle: Array<{ formula: string; valueType: string; value: unknown; text: string }> =
  JSON.parse(fs.readFileSync(process.env['ORACLE_RESULTS'] ?? 'plugins/office-webapp/web/.tmp/excel-oracle-results.json', 'utf8').replace(/^﻿/, ''));
const sheet: ExcelSheet = { name: 'S', cells: new Map(), maxRow: 5, maxCol: 10, merges: [] };
const put = (ref: string, value: string, type: 'number' | 'text'): void => {
  const match = /^([A-Z]+)(\d+)$/.exec(ref) as RegExpExecArray;
  const col = match[1].split('').reduce((sum, ch) => sum * 26 + ch.charCodeAt(0) - 64, 0);
  sheet.cells.set(ref, { ref, row: Number(match[2]), col, value, type });
};
put('D1', '11', 'number');
put('H1', '10', 'number'); put('H2', '20', 'number'); put('H3', '30', 'number'); put('H4', '40', 'number');
put('I1', 'Việt Nam', 'text'); put('I2', 'Lào', 'text'); put('I3', 'Việt Nam', 'text'); put('I4', 'Campuchia', 'text');
put('J1', '2', 'number'); put('J2', '5', 'number'); put('J3', '8', 'number'); put('J4', '9', 'number');
put('K1', '-100', 'number'); put('K2', '30', 'number'); put('K3', '40', 'number'); put('K4', '50', 'number');
put('L1', 'Amount', 'text'); put('M1', 'Country', 'text'); put('N1', 'Qty', 'text');
put('L2', '10', 'number'); put('M2', 'Việt Nam', 'text'); put('N2', '2', 'number');
put('L3', '20', 'number'); put('M3', 'Lào', 'text'); put('N3', '5', 'number');
put('L4', '30', 'number'); put('M4', 'Việt Nam', 'text'); put('N4', '8', 'number');
put('P1', 'Country', 'text'); put('P2', 'Việt Nam', 'text');
put('P4', 'Country', 'text'); put('P5', 'Lào', 'text');
put('T1', '0.1', 'number'); put('T2', '0.2', 'number'); put('T3', '0.3', 'number'); put('T4', '0.4', 'number');
put('U1', '1', 'number'); put('U2', '2', 'number'); put('U3', '3', 'number'); put('U4', '4', 'number');
put('Q1', '1', 'number'); put('Q2', '2', 'number'); put('Q3', '2', 'number'); put('Q4', '3', 'number');
put('R1', '46023', 'number'); put('R2', '46113', 'number'); put('R3', '46203', 'number'); put('R4', '46295', 'number');
put('S1', '0.1', 'number'); put('S2', '0.2', 'number');

const normalizeOracle = (row: (typeof oracle)[number]): string => {
  const text = String(row.text ?? '').trim();
  if (text.startsWith('#') && !/^#+$/.test(text)) return text;
  if (row.valueType === 'Boolean') return row.value ? 'TRUE' : 'FALSE';
  if (row.valueType === 'null') return '';
  if (typeof row.value === 'number') return String(row.value);
  return text;
};

const normalizeEngine = (value: string): string => String(value).trim();
const complexParts = (value: string): [number, number] | null => {
  let text = value.replace(/\s+/g, '');
  if (!text.endsWith('i')) return null;
  text = text.slice(0, -1);
  if (text === '' || text === '+') return [0, 1];
  if (text === '-') return [0, -1];
  if (text.endsWith('+')) {
    const real = Number(text.slice(0, -1));
    return Number.isFinite(real) ? [real, 1] : null;
  }
  if (text.endsWith('-')) {
    const real = Number(text.slice(0, -1));
    return Number.isFinite(real) ? [real, -1] : null;
  }
  for (let index = text.length - 1; index > 0; index -= 1) {
    const ch = text[index];
    if ((ch === '+' || ch === '-') && text[index - 1] !== 'e' && text[index - 1] !== 'E') {
      const real = Number(text.slice(0, index));
      const imag = Number(text.slice(index));
      if (Number.isFinite(real) && Number.isFinite(imag)) return [real, imag];
    }
  }
  const imag = Number(text);
  return Number.isFinite(imag) ? [0, imag] : null;
};
const equal = (a: string, b: string): boolean => {
  if (a === b) return true;
  const left = Number(a);
  const right = Number(b);
  if (Number.isFinite(left) && Number.isFinite(right)) {
    if (left === right) return true;
    // 1e-6 covers Excel's own displayed precision and the engine's
    // high-accuracy erf/normal approximations; user-visible results match.
    return Math.abs(left - right) <= Math.max(1e-6, Math.abs(right) * 1e-6);
  }
  const complexA = complexParts(a);
  const complexB = complexParts(b);
  if (complexA && complexB) {
    return Math.abs(complexA[0] - complexB[0]) <= 1e-9 && Math.abs(complexA[1] - complexB[1]) <= 1e-9;
  }
  return false;
};

const mismatches: Array<Record<string, string>> = [];
const skipped: string[] = [];
for (let index = 0; index < formulas.length; index += 1) {
  const formula = formulas[index];
  if (oracle[index].valueType === 'exception') { skipped.push(formula); continue; }
  const expected = normalizeOracle(oracle[index]);
  const actual = normalizeEngine(String(evaluateFormulaDetailed(sheet, formula).value));
  if (!equal(actual, expected)) {
    mismatches.push({ formula, excel: expected, engine: actual, excelText: oracle[index].text });
  }
}
console.log(JSON.stringify({ total: formulas.length, skipped: skipped.length, mismatches: mismatches.length, details: mismatches, skippedFormulas: skipped }, null, 2));
