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
// Independently known Excel results. A case only counts as PASS when the engine
// returns the documented value; a recognised function name is not evidence that
// its maths is right. Functions without an expected value are reported as
// UNVERIFIED instead of inflating the pass count.
type ExpectedCase = { label: string; formula: string; expected: string; tolerance?: number };
const EXPECTED: Record<string, ExpectedCase[]> = {
  SUM: [{ label: 'basic', formula: 'SUM(1,2,3)', expected: '6' }],
  AVERAGE: [{ label: 'basic', formula: 'AVERAGE(1,2,3)', expected: '2' }],
  MIN: [{ label: 'basic', formula: 'MIN(1,2)', expected: '1' }],
  MAX: [{ label: 'basic', formula: 'MAX(1,2)', expected: '2' }],
  ABS: [{ label: 'basic', formula: 'ABS(-2)', expected: '2' }],
  ROUND: [{ label: 'basic', formula: 'ROUND(1.234,2)', expected: '1.23' }, { label: 'half up', formula: 'ROUND(2.5,0)', expected: '3' }, { label: 'negative half', formula: 'ROUND(-2.5,0)', expected: '-3' }],
  ROUNDUP: [{ label: 'basic', formula: 'ROUNDUP(1.2,0)', expected: '2' }, { label: 'negative away from zero', formula: 'ROUNDUP(-1.2,0)', expected: '-2' }],
  ROUNDDOWN: [{ label: 'basic', formula: 'ROUNDDOWN(1.8,0)', expected: '1' }, { label: 'negative toward zero', formula: 'ROUNDDOWN(-1.8,0)', expected: '-1' }],
  INT: [{ label: 'basic', formula: 'INT(1.9)', expected: '1' }],
  IF: [{ label: 'basic', formula: 'IF(1=1,"yes","no")', expected: 'yes' }],
  IFERROR: [{ label: 'error path', formula: 'IFERROR(1/0,"x")', expected: 'x' }],
  AND: [{ label: 'basic', formula: 'AND(TRUE,TRUE)', expected: 'TRUE' }, { label: 'error propagates', formula: 'AND(TRUE,1/0)', expected: '#DIV/0!' }, { label: 'text ignored', formula: 'AND(TRUE,"x")', expected: 'TRUE' }],
  OR: [{ label: 'basic', formula: 'OR(FALSE,TRUE)', expected: 'TRUE' }, { label: 'error propagates', formula: 'OR(FALSE,1/0)', expected: '#DIV/0!' }, { label: 'text ignored', formula: 'OR(FALSE,"x")', expected: 'FALSE' }],
  NOT: [{ label: 'basic', formula: 'NOT(FALSE)', expected: 'TRUE' }],
  XOR: [{ label: 'basic', formula: 'XOR(TRUE,FALSE)', expected: 'TRUE' }],
  IFS: [{ label: 'second true', formula: 'IFS(FALSE,1,TRUE,2)', expected: '2' }],
  SWITCH: [{ label: 'match', formula: 'SWITCH(2,1,"a",2,"b")', expected: 'b' }],
  IFNA: [{ label: 'na path', formula: 'IFNA(NA(),"x")', expected: 'x' }, { label: 'no error', formula: 'IFNA(1,"x")', expected: '1' }],
  CONCAT: [{ label: 'basic', formula: 'CONCAT("a","b")', expected: 'ab' }],
  CONCATENATE: [{ label: 'basic', formula: 'CONCATENATE("a","b")', expected: 'ab' }],
  LEN: [{ label: 'basic', formula: 'LEN("abc")', expected: '3' }, { label: 'empty', formula: 'LEN("")', expected: '0' }],
  LEFT: [{ label: 'basic', formula: 'LEFT("abc",2)', expected: 'ab' }],
  RIGHT: [{ label: 'basic', formula: 'RIGHT("abc",2)', expected: 'bc' }],
  MID: [{ label: 'basic', formula: 'MID("abcdef",2,2)', expected: 'bc' }],
  UPPER: [{ label: 'accented', formula: 'UPPER("việt nam")', expected: 'VIỆT NAM' }],
  LOWER: [{ label: 'basic', formula: 'LOWER("A")', expected: 'a' }],
  PROPER: [{ label: 'basic', formula: 'PROPER("việt nam")', expected: 'Việt Nam' }],
  TRIM: [{ label: 'outer', formula: 'TRIM(" a ")', expected: 'a' }, { label: 'inner runs', formula: 'TRIM("a  b")', expected: 'a b' }],
  TEXT: [{ label: 'decimal', formula: 'TEXT(1234.5,"0.00")', expected: '1234.50' }, { label: 'percent', formula: 'TEXT(0.5,"0%")', expected: '50%' }, { label: 'grouping', formula: 'TEXT(1234.5,"#,##0.00")', expected: '1,234.50' }, { label: 'date', formula: 'TEXT(DATE(2026,1,1),"dd/mm/yyyy")', expected: '01/01/2026' }],
  VALUE: [{ label: 'basic', formula: 'VALUE("12")', expected: '12' }],
  NUMBERVALUE: [{ label: 'locale separators', formula: 'NUMBERVALUE("1.234,5",",",".")', expected: '1234.5' }],
  FIND: [{ label: 'basic', formula: 'FIND("b","abc")', expected: '2' }],
  SEARCH: [{ label: 'case-insensitive', formula: 'SEARCH("B","abc")', expected: '2' }],
  SUBSTITUTE: [{ label: 'basic', formula: 'SUBSTITUTE("a-b","-","+")', expected: 'a+b' }],
  REPLACE: [{ label: 'basic', formula: 'REPLACE("abc",2,1,"x")', expected: 'axc' }],
  REPT: [{ label: 'basic', formula: 'REPT("a",3)', expected: 'aaa' }],
  EXACT: [{ label: 'case-sensitive', formula: 'EXACT("a","A")', expected: 'FALSE' }],
  CHAR: [{ label: 'basic', formula: 'CHAR(65)', expected: 'A' }],
  CODE: [{ label: 'basic', formula: 'CODE("A")', expected: '65' }],
  UNICHAR: [{ label: 'basic', formula: 'UNICHAR(65)', expected: 'A' }],
  UNICODE: [{ label: 'basic', formula: 'UNICODE("A")', expected: '65' }],
  TEXTJOIN: [{ label: 'basic', formula: 'TEXTJOIN(",",TRUE,"a","b")', expected: 'a,b' }],
  T: [{ label: 'text', formula: 'T("a")', expected: 'a' }, { label: 'number', formula: 'T(1)', expected: '' }],
  N: [{ label: 'boolean', formula: 'N(TRUE)', expected: '1' }],
  DATE: [{ label: 'basic', formula: 'DATE(2026,1,1)', expected: '46023' }, { label: 'day rollover', formula: 'DATE(2026,2,30)', expected: '46083' }, { label: 'month rollover', formula: 'DATE(2026,13,1)', expected: '46388' }],
  DATEVALUE: [{ label: 'iso date', formula: 'DATEVALUE("2026-01-01")', expected: '46023' }],
  TIMEVALUE: [{ label: 'noon', formula: 'TIMEVALUE("12:00")', expected: '0.5', tolerance: 1e-09 }],
  EDATE: [{ label: 'month-end clamp', formula: 'EDATE(DATE(2026,1,31),1)', expected: '46081' }],
  EOMONTH: [{ label: 'current month', formula: 'EOMONTH(DATE(2026,1,15),0)', expected: '46053' }],
  DAYS360: [{ label: 'calendar year', formula: 'DAYS360(DATE(2026,1,1),DATE(2026,12,31))', expected: '360' }],
  YEARFRAC: [{ label: 'us 30/360 default', formula: 'YEARFRAC(DATE(2026,1,1),DATE(2026,7,1))', expected: '0.5', tolerance: 1e-09 }],
  NETWORKDAYS: [{ label: 'january', formula: 'NETWORKDAYS(DATE(2026,1,1),DATE(2026,1,31))', expected: '22' }],
  WORKDAY: [{ label: 'five days', formula: 'WORKDAY(DATE(2026,1,1),5)', expected: '46030' }],
  WEEKNUM: [{ label: 'monday start', formula: 'WEEKNUM(DATE(2026,1,1),2)', expected: '1' }],
  ISOWEEKNUM: [{ label: 'iso week', formula: 'ISOWEEKNUM(DATE(2026,1,1))', expected: '1' }],
  DATEDIF: [{ label: 'years', formula: 'DATEDIF(DATE(2025,1,1),DATE(2026,1,1),"Y")', expected: '1' }],
  YEAR: [{ label: 'basic', formula: 'YEAR(DATE(2026,1,1))', expected: '2026' }],
  MONTH: [{ label: 'basic', formula: 'MONTH(DATE(2026,1,1))', expected: '1' }],
  DAY: [{ label: 'basic', formula: 'DAY(DATE(2026,1,1))', expected: '1' }],
  HOUR: [{ label: 'noon', formula: 'HOUR(0.5)', expected: '12' }],
  MINUTE: [{ label: 'noon', formula: 'MINUTE(0.5)', expected: '0' }],
  SECOND: [{ label: 'noon', formula: 'SECOND(0.5)', expected: '0' }],
  TIME: [{ label: 'noon', formula: 'TIME(12,0,0)', expected: '0.5' }],
  DAYS: [{ label: 'leap span', formula: 'DAYS(DATE(2026,1,1),DATE(2025,1,1))', expected: '365' }],
  WEEKDAY: [{ label: 'monday start', formula: 'WEEKDAY(DATE(2026,1,1),2)', expected: '4' }],
  VLOOKUP: [{ label: 'exact', formula: 'VLOOKUP(1,{1,2;3,4},2,FALSE)', expected: '2' }],
  HLOOKUP: [{ label: 'exact', formula: 'HLOOKUP(1,{1,2;3,4},2,FALSE)', expected: '3' }],
  INDEX: [{ label: 'matrix', formula: 'INDEX({1,2;3,4},1,2)', expected: '2' }],
  MATCH: [{ label: 'exact', formula: 'MATCH(2,{1,2,3},0)', expected: '2' }],
  CHOOSE: [{ label: 'first', formula: 'CHOOSE(1,"a","b")', expected: 'a' }],
  XLOOKUP: [{ label: 'exact', formula: 'XLOOKUP(2,{1,2,3},{10,20,30})', expected: '20' }, { label: 'not found default', formula: 'XLOOKUP(9,{1,2,3},{10,20,30},"none")', expected: 'none' }],
  COUNT: [{ label: 'types', formula: 'COUNT(1,"a")', expected: '1' }],
  COUNTA: [{ label: 'types', formula: 'COUNTA(1,"a")', expected: '2' }],
  COUNTIF: [{ label: 'basic', formula: 'COUNTIF({1,2,2},2)', expected: '2' }, { label: 'criteria', formula: 'COUNTIF({1,2,3},">=2")', expected: '2' }],
  SUMIF: [{ label: 'basic', formula: 'SUMIF({1,2,2},2)', expected: '4' }, { label: 'criteria', formula: 'SUMIF({1,2,3},">=2")', expected: '5' }],
  SUMIFS: [{ label: 'criteria', formula: 'SUMIFS({1,2,3},{1,2,3},">1")', expected: '5' }],
  COUNTIFS: [{ label: 'criteria', formula: 'COUNTIFS({1,2,3},">1")', expected: '2' }],
  AVERAGEIF: [{ label: 'criteria', formula: 'AVERAGEIF({1,2,3},">1")', expected: '2.5' }],
  MAXIFS: [{ label: 'criteria', formula: 'MAXIFS({1,2,3},{1,2,3},">1")', expected: '3' }],
  MINIFS: [{ label: 'criteria', formula: 'MINIFS({1,2,3},{1,2,3},">1")', expected: '2' }],
  SUMPRODUCT: [{ label: 'arrays', formula: 'SUMPRODUCT({1,2},{3,4})', expected: '11' }],
  RANK: [{ label: 'descending', formula: 'RANK(2,{1,2,3})', expected: '2' }],
  PERCENTILE: [{ label: 'median', formula: 'PERCENTILE({1,2,3},0.5)', expected: '2' }],
  QUARTILE: [{ label: 'q1', formula: 'QUARTILE({1,2,3,4},1)', expected: '1.75' }],
  MEDIAN: [{ label: 'odd', formula: 'MEDIAN(1,2,3)', expected: '2' }],
  MODE: [{ label: 'single mode', formula: 'MODE(1,2,2)', expected: '2' }],
  STDEV: [{ label: 'sample', formula: 'STDEV(1,2,3)', expected: '1' }],
  POWER: [{ label: 'basic', formula: 'POWER(2,3)', expected: '8' }],
  SQRT: [{ label: 'basic', formula: 'SQRT(9)', expected: '3' }],
  PRODUCT: [{ label: 'basic', formula: 'PRODUCT(2,3)', expected: '6' }, { label: 'no arguments', formula: 'PRODUCT()', expected: '#VALUE!' }],
  QUOTIENT: [{ label: 'basic', formula: 'QUOTIENT(7,2)', expected: '3' }],
  MOD: [{ label: 'basic', formula: 'MOD(7,2)', expected: '1' }, { label: 'negative dividend', formula: 'MOD(-3,2)', expected: '1' }, { label: 'negative divisor', formula: 'MOD(3,-2)', expected: '-1' }],
  CEILING: [{ label: 'basic', formula: 'CEILING(1.2,1)', expected: '2' }],
  FLOOR: [{ label: 'basic', formula: 'FLOOR(1.8,1)', expected: '1' }],
  MROUND: [{ label: 'nearest', formula: 'MROUND(10,3)', expected: '9' }],
  GCD: [{ label: 'basic', formula: 'GCD(12,8)', expected: '4' }],
  LCM: [{ label: 'basic', formula: 'LCM(4,6)', expected: '12' }],
  COMBIN: [{ label: 'basic', formula: 'COMBIN(5,2)', expected: '10' }],
  PERMUT: [{ label: 'basic', formula: 'PERMUT(5,2)', expected: '20' }],
  SUMSQ: [{ label: 'basic', formula: 'SUMSQ(3,4)', expected: '25' }],
  LOG: [{ label: 'base 2', formula: 'LOG(8,2)', expected: '3' }],
  LN: [{ label: 'natural', formula: 'LN(2)', expected: '0.6931471805599453', tolerance: 1e-09 }],
  EXP: [{ label: 'e', formula: 'EXP(1)', expected: '2.718281828459045', tolerance: 1e-09 }],
  PI: [{ label: 'constant', formula: 'PI()', expected: '3.141592653589793', tolerance: 1e-09 }],
  SIGN: [{ label: 'negative', formula: 'SIGN(-3)', expected: '-1' }],
  FACT: [{ label: 'five', formula: 'FACT(5)', expected: '120' }],
  ISEVEN: [{ label: 'even', formula: 'ISEVEN(4)', expected: 'TRUE' }],
  ISODD: [{ label: 'odd', formula: 'ISODD(3)', expected: 'TRUE' }],
  ISLOGICAL: [{ label: 'boolean', formula: 'ISLOGICAL(TRUE)', expected: 'TRUE' }],
  ISNONTEXT: [{ label: 'number', formula: 'ISNONTEXT(1)', expected: 'TRUE' }],
  NPV: [{ label: 'single cashflow', formula: 'NPV(0.1,100)', expected: '90.9090909090909', tolerance: 1e-06 }],
  PMT: [{ label: 'loan payment', formula: 'PMT(0.1,10,100)', expected: '-16.27453948825115', tolerance: 1e-06 }],
  FV: [{ label: 'future value', formula: 'FV(0.1,10,-10)', expected: '159.3742460100021', tolerance: 1e-06 }],
  PV: [{ label: 'present value', formula: 'PV(0.1,10,-10)', expected: '61.44567108366949', tolerance: 1e-06 }],
  ISBLANK: [{ label: 'empty string', formula: 'ISBLANK("")', expected: 'FALSE' }],
  ISNUMBER: [{ label: 'number', formula: 'ISNUMBER(1)', expected: 'TRUE' }],
  ISTEXT: [{ label: 'text', formula: 'ISTEXT("a")', expected: 'TRUE' }],
  ISERROR: [{ label: 'error', formula: 'ISERROR(1/0)', expected: 'TRUE' }],
  ISNA: [{ label: 'not na', formula: 'ISNA(1)', expected: 'FALSE' }],
  ISREF: [{ label: 'reference', formula: 'ISREF(A1)', expected: 'TRUE' }],
  ISFORMULA: [{ label: 'value cell', formula: 'ISFORMULA(A1)', expected: 'FALSE' }],
  NA: [{ label: 'na', formula: 'NA()', expected: '#N/A' }],
  TRUE: [{ label: 'literal', formula: 'TRUE()', expected: 'TRUE' }],
  FALSE: [{ label: 'literal', formula: 'FALSE()', expected: 'FALSE' }],
  ROMAN: [{ label: '2026', formula: 'ROMAN(2026)', expected: 'MMXXVI' }],
  ARABIC: [{ label: 'roman', formula: 'ARABIC("MMXXVI")', expected: '2026' }],
  BASE: [{ label: 'hex', formula: 'BASE(255,16)', expected: 'FF' }],
  DECIMAL: [{ label: 'hex', formula: 'DECIMAL("FF",16)', expected: '255' }],
  BIN2DEC: [{ label: 'binary', formula: 'BIN2DEC("1010")', expected: '10' }],
  DEC2BIN: [{ label: 'binary', formula: 'DEC2BIN(10)', expected: '1010' }],
  HEX2DEC: [{ label: 'hex', formula: 'HEX2DEC("FF")', expected: '255' }],
  OCT2DEC: [{ label: 'octal', formula: 'OCT2DEC("17")', expected: '15' }],
};

const rows: string[] = ['function,category,signature,case,formula,result,expected,status'];
let passed = 0;
let failed = 0;
let unverified = 0;
const failures: string[] = [];
const evalSheet: ExcelSheet = { name: 'Eval', cells: new Map(), maxRow: 2, maxCol: 3, merges: [] };
for (let row = 1; row <= 2; row++) {
  for (let col = 1; col <= 3; col++) {
    evalSheet.cells.set(`${'ABC'[col - 1]}${row}`, { ref: `${'ABC'[col - 1]}${row}`, row, col, value: String(row * 10 + col), type: 'number' });
  }
}
const esc = (value: string): string => `"${value.replace(/"/g, '""')}"`;
const matches = (actual: string, expected: string, tolerance?: number): boolean => {
  if (tolerance !== undefined) {
    const left = Number(actual);
    const right = Number(expected);
    return Number.isFinite(left) && Number.isFinite(right) && Math.abs(left - right) <= tolerance;
  }
  return actual === expected;
};
for (const entry of catalog) {
  const verifiedCases = EXPECTED[entry.name];
  if (verifiedCases) {
    for (const verified of verifiedCases) {
      const result = evaluateFormulaDetailed(evalSheet, `=${verified.formula}`);
      const text = String(result.value);
      const ok = matches(text, verified.expected, verified.tolerance);
      if (ok) passed += 1; else { failed += 1; failures.push(`${entry.name} (${verified.label}): got ${text}, expected ${verified.expected}`); }
      rows.push([entry.name, entry.category, entry.signature, verified.label, verified.formula, text, verified.expected, ok ? 'PASS' : 'FAIL'].map(esc).join(','));
    }
    continue;
  }
  // No independent expectation: record that the name is wired, but do not
  // count it as a passed correctness case.
  for (const item of [{ kind: 'probe', formula: `${entry.name}(1)` }, { kind: 'edge', formula: `${entry.name}()` }]) {
    const result = evaluateFormulaDetailed(evalSheet, `=${item.formula}`);
    const text = String(result.value);
    const ok = text !== '#NAME?';
    if (ok) unverified += 1; else { failed += 1; failures.push(`${entry.name}: #NAME? for ${item.formula}`); }
    rows.push([entry.name, entry.category, entry.signature, item.kind, item.formula, text, '', ok ? 'UNVERIFIED' : 'FAIL'].map(esc).join(','));
  }
}
fs.writeFileSync(path.join(evidenceDir, 'task-475-functions-summary.json'), JSON.stringify({
  generatedAt: new Date().toISOString(),
  catalogFunctions: catalog.length,
  verifiedCases: passed + failed,
  passed,
  failed,
  unverifiedProbes: unverified,
  failures,
}, null, 2), 'utf8');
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
  measuredOn: 'node (generator process, main thread)',
  dag: { dirtyCount: dirty.length, orderCount: order.length, sampleDirty: dirty.slice(0, 5) },
};
fs.writeFileSync(path.join(evidenceDir, 'task-475-perf.json'), JSON.stringify(perf, null, 2), 'utf8');

const before = await saveXlsx(doc, null);
const afterDoc: ExcelDocument = { sheets: [{ ...benchmark, cells: new Map(benchmark.cells) }], warnings: [] };
const after = await saveXlsx(afterDoc, before.buffer.slice(before.byteOffset, before.byteOffset + before.byteLength) as ArrayBuffer);
fs.writeFileSync(path.join(evidenceDir, 'task-475-before.xlsx'), before);
fs.writeFileSync(path.join(evidenceDir, 'task-475-after.xlsx'), after);
fs.writeFileSync(path.join(evidenceDir, 'task-475-csv.csv'), saveCsv(doc, 0), 'utf8');

console.log(JSON.stringify({ functions: catalog.length, verifiedCases: passed + failed, passed, failed, unverifiedProbes: unverified, failures: failures.slice(0, 10), recalcMs, perfPass: perf.pass }));
if (failed > 0) process.exit(1);
