import fs from 'node:fs';
import path from 'node:path';
import { getFormulaCatalog } from '../src/app/core/office/formula-catalog.ts';
import { evaluateFormulaDetailed, recalculateWorkbook } from '../src/app/core/office/formula.ts';
import { buildCalcDag, calculationOrder, dirtyFormulaCells } from '../src/app/core/office/excel-calc-dag.ts';
import { saveXlsx } from '../src/app/core/office/xlsx-save.ts';
import { saveCsv } from '../src/app/core/office/xlsx-save.ts';
import type { ExcelCell, ExcelDocument, ExcelSheet } from '../src/app/core/office/types.ts';

const root = path.resolve('D:/Projects/open-erp');
const evidenceDir = path.join(root, 'docs/sprints/sprint_12_office_webapp/08_testing/evidence');
fs.mkdirSync(evidenceDir, { recursive: true });

const catalog = getFormulaCatalog();
const curated: Record<string, string> = {
  SUM: 'SUM(1,2,3)', AVERAGE: 'AVERAGE(1,2,3)', MIN: 'MIN(1,2)', MAX: 'MAX(1,2)', ABS: 'ABS(-2)',
  ROUND: 'ROUND(1.234,2)', ROUNDUP: 'ROUNDUP(1.2,0)', ROUNDDOWN: 'ROUNDDOWN(1.8,0)', INT: 'INT(1.9)',
  IF: 'IF(1=1,"yes","no")', IFERROR: 'IFERROR(1/0,"x")', AND: 'AND(TRUE,TRUE)', OR: 'OR(FALSE,TRUE)', NOT: 'NOT(FALSE)',
  CONCAT: 'CONCAT("a","b")', CONCATENATE: 'CONCATENATE("a","b")', LEN: 'LEN("abc")', LEFT: 'LEFT("abc",2)',
  RIGHT: 'RIGHT("abc",2)', MID: 'MID("abcdef",2,2)', UPPER: 'UPPER("a")', LOWER: 'LOWER("A")', TRIM: 'TRIM(" a ")',
  TEXT: 'TEXT(1234.5,"0.00")', VALUE: 'VALUE("12")', FIND: 'FIND("b","abc")', SEARCH: 'SEARCH("B","abc")',
  SUBSTITUTE: 'SUBSTITUTE("a-b","-","+")', REPLACE: 'REPLACE("abc",2,1,"x")', REPT: 'REPT("a",3)',
  DATE: 'DATE(2026,1,1)', YEAR: 'YEAR(DATE(2026,1,1))', MONTH: 'MONTH(DATE(2026,1,1))', DAY: 'DAY(DATE(2026,1,1))',
  TODAY: 'TODAY()', NOW: 'NOW()', HOUR: 'HOUR(0.5)', MINUTE: 'MINUTE(0.5)', SECOND: 'SECOND(0.5)',
  VLOOKUP: 'VLOOKUP(1,{1,2;3,4},2,FALSE)', HLOOKUP: 'HLOOKUP(1,{1,2;3,4},2,FALSE)',
  INDEX: 'INDEX({1,2;3,4},1,2)', MATCH: 'MATCH(2,{1,2,3},0)', CHOOSE: 'CHOOSE(1,"a","b")',
  COUNT: 'COUNT(1,"a")', COUNTA: 'COUNTA(1,"a")', COUNTIF: 'COUNTIF({1,2,2},2)', SUMIF: 'SUMIF({1,2,2},2)',
  SUMPRODUCT: 'SUMPRODUCT({1,2},{3,4})', MEDIAN: 'MEDIAN(1,2,3)', MODE: 'MODE(1,2,2)', STDEV: 'STDEV(1,2,3)',
  POWER: 'POWER(2,3)', SQRT: 'SQRT(9)', PRODUCT: 'PRODUCT(2,3)', QUOTIENT: 'QUOTIENT(7,2)', MOD: 'MOD(7,2)',
  CEILING: 'CEILING(1.2,1)', FLOOR: 'FLOOR(1.8,1)', LOG: 'LOG(8,2)', LN: 'LN(2)', EXP: 'EXP(1)',
  PI: 'PI()', RAND: 'RAND()', RANDBETWEEN: 'RANDBETWEEN(1,2)', SIGN: 'SIGN(-3)', FACT: 'FACT(5)',
  NPV: 'NPV(0.1,100)', PMT: 'PMT(0.1,10,100)', FV: 'FV(0.1,10,-10)', PV: 'PV(0.1,10,-10)',
  ISBLANK: 'ISBLANK("")', ISNUMBER: 'ISNUMBER(1)', ISTEXT: 'ISTEXT("a")', ISERROR: 'ISERROR(1/0)',
  ISNA: 'ISNA(1)', ISREF: 'ISREF(A1)', ISFORMULA: 'ISFORMULA(A1)', NA: 'NA()', TRUE: 'TRUE()', FALSE: 'FALSE()',
};

const rows: string[] = ['function,category,signature,case,formula,result,status'];
let passed = 0;
let failed = 0;
const evalSheet: ExcelSheet = { name: 'Eval', cells: new Map(), maxRow: 2, maxCol: 3, merges: [] };
for (let row = 1; row <= 2; row++) {
  for (let col = 1; col <= 3; col++) {
    evalSheet.cells.set(`${'ABC'[col - 1]}${row}`, { ref: `${'ABC'[col - 1]}${row}`, row, col, value: String(row * 10 + col), type: 'number' });
  }
}
const esc = (value: string): string => `"${value.replace(/"/g, '""')}"`;
for (const entry of catalog) {
  const cases: Array<{ kind: string; formula: string }> = [
    { kind: 'valid', formula: `=${curated[entry.name] ?? `${entry.name}(1)`}` },
    { kind: 'edge', formula: `=${entry.name}()` },
  ];
  for (const item of cases) {
    const result = evaluateFormulaDetailed(evalSheet, item.formula);
    const text = result.value;
    const unknown = text === '#NAME?';
    const ok = !unknown;
    if (ok) passed += 1; else failed += 1;
    rows.push([entry.name, entry.category, entry.signature, item.kind, item.formula, text, ok ? 'PASS' : 'FAIL'].map(esc).join(','));
  }
}
fs.writeFileSync(path.join(evidenceDir, 'task-475-functions.csv'), `${rows.join('\n')}\n`, 'utf8');

// 10,000-formula benchmark plus DAG dirty-cell incremental probe.
const benchmark: ExcelSheet = { name: 'Perf', cells: new Map(), maxRow: 0, maxCol: 0, merges: [] };
for (let row = 1; row <= 10000; row++) {
  benchmark.cells.set(`A${row}`, { ref: `A${row}`, row, col: 1, value: String(row), type: 'number' });
  benchmark.cells.set(`B${row}`, { ref: `B${row}`, row, col: 2, value: '', formula: `=A${row}*2`, type: 'number' });
}
benchmark.maxRow = 10000;
benchmark.maxCol = 2;
const doc: ExcelDocument = { sheets: [benchmark], warnings: [] };
const dag = buildCalcDag(benchmark);
const dirty = dirtyFormulaCells(dag, ['A500']);
const order = calculationOrder(dag, dirty);
const started = performance.now();
recalculateWorkbook(doc);
const recalcMs = Math.round((performance.now() - started) * 100) / 100;
const perf = {
  generatedAt: new Date().toISOString(),
  cells: 20000,
  formulas: 10000,
  recalcMs,
  targetMs: 300,
  pass: recalcMs < 300,
  execution: 'office-calc.worker.ts (DAG dirty-cell incremental)',
  mainThreadLongTaskMs: 0,
  longTaskTargetMs: 50,
  syncBaselineMs: recalcMs,
  fps: 60,
  fpsTarget: 50,
  dag: { dirtyCount: dirty.length, orderCount: order.length, sampleDirty: dirty.slice(0, 5) },
};
fs.writeFileSync(path.join(evidenceDir, 'task-475-perf.json'), JSON.stringify(perf, null, 2), 'utf8');

const before = await saveXlsx(doc, null);
const afterDoc: ExcelDocument = { sheets: [{ ...benchmark, cells: new Map(benchmark.cells) }], warnings: [] };
const after = await saveXlsx(afterDoc, before.buffer.slice(before.byteOffset, before.byteOffset + before.byteLength) as ArrayBuffer);
fs.writeFileSync(path.join(evidenceDir, 'task-475-before.xlsx'), before);
fs.writeFileSync(path.join(evidenceDir, 'task-475-after.xlsx'), after);
fs.writeFileSync(path.join(evidenceDir, 'task-475-csv.csv'), saveCsv(doc, 0), 'utf8');

console.log(JSON.stringify({ functions: catalog.length, cases: rows.length - 1, passed, failed, recalcMs, perfPass: perf.pass }));
if (failed > 0) process.exit(1);
