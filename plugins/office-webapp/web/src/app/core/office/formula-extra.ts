import type {
  EvalContext,
  EvalValue,
  FormulaError,
  FormulaFunction,
  FormulaNode,
  FormulaValue,
  LambdaValue,
  RangeValue,
  SpecialFormFunction,
} from './formula';
import type { ExcelDocument, ExcelSheet } from './types';

export interface FormulaExtensionApi {
  ERR: {
    div0: () => FormulaError;
    value: () => FormulaError;
    ref: () => FormulaError;
    name: () => FormulaError;
    na: () => FormulaError;
    num: () => FormulaError;
    circular: () => FormulaError;
    spill: () => FormulaError;
  };
  isFormulaError: (value: unknown) => value is FormulaError;
  isRange: (value: unknown) => value is RangeValue;
  isLambda: (value: unknown) => value is LambdaValue;
  define: (name: string, fn: FormulaFunction) => void;
  defineSpecial: (name: string, fn: SpecialFormFunction) => void;
  one: (args: EvalValue[], index?: number) => FormulaValue;
  scalar: (value: EvalValue) => FormulaValue;
  numeric: (value: EvalValue) => number | FormulaError;
  numArg: (args: EvalValue[], index: number, fallback?: number) => number | FormulaError;
  strArg: (args: EvalValue[], index: number) => string;
  text: (value: EvalValue) => string;
  flatten: (args: EvalValue[]) => FormulaValue[];
  numbers: (args: EvalValue[]) => number[] | FormulaError;
  matrix: (value: EvalValue) => FormulaValue[][] | FormulaError;
  compare: (a: FormulaValue, b: FormulaValue) => number;
  criteriaMatches: (value: FormulaValue, criteria: FormulaValue) => boolean;
  dateArg: (value: FormulaValue) => Date | FormulaError;
  toSerial: (date: Date) => number;
  fromSerial: (serial: number) => Date;
  lnGamma: (value: number) => number;
  gammaFn: (value: number) => number;
  normCdf: (value: number) => number;
  normPdf: (value: number) => number;
  normInv: (p: number) => number;
  erfFn: (value: number) => number;
  parseRef: (value: string) => { row: number; col: number } | null;
  columnName: (col: number) => string;
  columnNameToNumber: (letters: string) => number;
  evaluateFormulaString: (
    sheet: ExcelSheet,
    formula: string,
    workbook?: ExcelDocument,
    currentRef?: string,
  ) => EvalValue;
  invokeLambda: (lambda: LambdaValue, callArgs: EvalValue[], ctx: EvalContext) => EvalValue;
  withEnv: (ctx: EvalContext, bindings: Record<string, EvalValue>) => EvalContext;
}

const rangeOf = (rows: FormulaValue[][]): EvalValue => {
  if (!rows.length || !rows[0]?.length) return { kind: 'range', rows: [[null]] };
  if (rows.length === 1 && rows[0].length === 1) return rows[0][0];
  return { kind: 'range', rows };
};

const toMatrix = (value: EvalValue | undefined, api: FormulaExtensionApi): FormulaValue[][] | FormulaError => {
  if (value === undefined) return [[null]];
  if (api.isFormulaError(value)) return value;
  if (api.isRange(value)) return value.rows;
  return [[api.scalar(value)]];
};

const padMatrix = (rows: FormulaValue[][], targetRows: number, targetCols: number, pad: FormulaValue): FormulaValue[][] => {
  const out: FormulaValue[][] = [];
  for (let r = 0; r < targetRows; r++) {
    const srcRow = rows[r];
    const row: FormulaValue[] = [];
    for (let c = 0; c < targetCols; c++) {
      row.push(srcRow && c < srcRow.length ? (srcRow[c] ?? pad) : pad);
    }
    out.push(row);
  }
  return out;
};

export function registerExtraFormulaFunctions(api: FormulaExtensionApi): void {
  const {
    ERR, isFormulaError, isRange, isLambda, define, defineSpecial,
    one, scalar, numeric, numArg, strArg, text, flatten, numbers, matrix, compare, criteriaMatches,
    dateArg, toSerial, lnGamma, normCdf, normPdf, normInv,
    parseRef, columnName, invokeLambda, withEnv,
  } = api;

  /* ---------------- 1. Dynamic Arrays & Modern Lookup ---------------- */

  define('SEQUENCE', (args) => {
    const rows = Math.trunc(numArg(args, 0, 1) as number);
    const cols = Math.trunc(numArg(args, 1, 1) as number);
    const start = numArg(args, 2, 1);
    const step = numArg(args, 3, 1);
    if (isFormulaError(start)) return start;
    if (isFormulaError(step)) return step;
    if (!Number.isFinite(rows) || !Number.isFinite(cols) || rows < 1 || cols < 1 || rows * cols > 50000) return ERR.value();
    const out: FormulaValue[][] = [];
    let current = start;
    for (let r = 0; r < rows; r++) {
      const row: FormulaValue[] = [];
      for (let c = 0; c < cols; c++) {
        row.push(current);
        current += step;
      }
      out.push(row);
    }
    return rangeOf(out);
  });

  define('RANDARRAY', (args) => {
    const rows = Math.trunc(numArg(args, 0, 1) as number);
    const cols = Math.trunc(numArg(args, 1, 1) as number);
    const min = numArg(args, 2, 0);
    const max = numArg(args, 3, 1);
    const whole = Boolean(one(args, 4));
    if (isFormulaError(min)) return min;
    if (isFormulaError(max)) return max;
    if (rows < 1 || cols < 1 || min > max || rows * cols > 50000) return ERR.value();
    const out: FormulaValue[][] = [];
    for (let r = 0; r < rows; r++) {
      const row: FormulaValue[] = [];
      for (let c = 0; c < cols; c++) {
        if (whole) {
          const lo = Math.ceil(min);
          const hi = Math.floor(max);
          row.push(Math.floor(Math.random() * (hi - lo + 1)) + lo);
        } else {
          row.push(min + Math.random() * (max - min));
        }
      }
      out.push(row);
    }
    return rangeOf(out);
  });

  define('TRANSPOSE', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const rows = mat.length;
    const cols = Math.max(1, ...mat.map((r) => r.length));
    const out: FormulaValue[][] = Array.from({ length: cols }, (_, c) =>
      Array.from({ length: rows }, (__, r) => mat[r]?.[c] ?? null),
    );
    return rangeOf(out);
  });

  define('HSTACK', (args) => {
    if (!args.length) return ERR.value();
    const mats: FormulaValue[][][] = [];
    let maxRows = 1;
    for (const arg of args) {
      const mat = toMatrix(arg, api);
      if (isFormulaError(mat)) return mat;
      mats.push(mat);
      if (mat.length > maxRows) maxRows = mat.length;
    }
    const out: FormulaValue[][] = Array.from({ length: maxRows }, () => []);
    for (const mat of mats) {
      const cols = Math.max(1, ...mat.map((r) => r.length));
      for (let r = 0; r < maxRows; r++) {
        for (let c = 0; c < cols; c++) {
          out[r].push(r < mat.length ? (mat[r]?.[c] ?? null) : ERR.na());
        }
      }
    }
    return rangeOf(out);
  });

  define('VSTACK', (args) => {
    if (!args.length) return ERR.value();
    const mats: FormulaValue[][][] = [];
    let maxCols = 1;
    for (const arg of args) {
      const mat = toMatrix(arg, api);
      if (isFormulaError(mat)) return mat;
      mats.push(mat);
      const cols = Math.max(1, ...mat.map((r) => r.length));
      if (cols > maxCols) maxCols = cols;
    }
    const out: FormulaValue[][] = [];
    for (const mat of mats) {
      for (const srcRow of mat) {
        const row: FormulaValue[] = [];
        for (let c = 0; c < maxCols; c++) {
          row.push(c < srcRow.length ? (srcRow[c] ?? null) : ERR.na());
        }
        out.push(row);
      }
    }
    return rangeOf(out);
  });

  define('TAKE', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const totalRows = mat.length;
    const totalCols = Math.max(1, ...mat.map((r) => r.length));
    const reqRows = one(args, 1) === null ? totalRows : Math.trunc(numArg(args, 1) as number);
    const reqCols = one(args, 2) === null ? totalCols : Math.trunc(numArg(args, 2) as number);
    if (!reqRows || !reqCols) return ERR.value();
    const rowSlice = reqRows >= 0 ? mat.slice(0, reqRows) : mat.slice(Math.max(0, totalRows + reqRows));
    const out = rowSlice.map((r) => (reqCols >= 0 ? r.slice(0, reqCols) : r.slice(Math.max(0, r.length + reqCols))));
    return out.length && out[0]?.length ? rangeOf(out) : ERR.value();
  });

  define('DROP', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const totalRows = mat.length;
    const totalCols = Math.max(1, ...mat.map((r) => r.length));
    const dropRows = one(args, 1) === null ? 0 : Math.trunc(numArg(args, 1) as number);
    const dropCols = one(args, 2) === null ? 0 : Math.trunc(numArg(args, 2) as number);
    const rowSlice = dropRows >= 0 ? mat.slice(dropRows) : mat.slice(0, Math.max(0, totalRows + dropRows));
    const out = rowSlice.map((r) => (dropCols >= 0 ? r.slice(dropCols) : r.slice(0, Math.max(0, r.length + dropCols))));
    if (!out.length || !out[0]?.length) return ERR.value();
    return rangeOf(out);
  });

  define('EXPAND', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const curRows = mat.length;
    const curCols = Math.max(1, ...mat.map((r) => r.length));
    const targetRows = one(args, 1) === null ? curRows : Math.trunc(numArg(args, 1) as number);
    const targetCols = one(args, 2) === null ? curCols : Math.trunc(numArg(args, 2) as number);
    const pad = args[3] === undefined || one(args, 3) === null ? ERR.na() : one(args, 3);
    if (targetRows < curRows || targetCols < curCols) return ERR.value();
    return rangeOf(padMatrix(mat, targetRows, targetCols, pad));
  });

  define('CHOOSECOLS', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const totalCols = Math.max(1, ...mat.map((r) => r.length));
    const indices: number[] = [];
    for (let i = 1; i < args.length; i++) {
      const n = Math.trunc(numArg(args, i) as number);
      if (!n) return ERR.value();
      const idx = n > 0 ? n - 1 : totalCols + n;
      if (idx < 0 || idx >= totalCols) return ERR.value();
      indices.push(idx);
    }
    if (!indices.length) return ERR.value();
    return rangeOf(mat.map((row) => indices.map((idx) => row[idx] ?? null)));
  });

  define('CHOOSEROWS', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const totalRows = mat.length;
    const out: FormulaValue[][] = [];
    for (let i = 1; i < args.length; i++) {
      const n = Math.trunc(numArg(args, i) as number);
      if (!n) return ERR.value();
      const idx = n > 0 ? n - 1 : totalRows + n;
      if (idx < 0 || idx >= totalRows) return ERR.value();
      out.push([...mat[idx]]);
    }
    return out.length ? rangeOf(out) : ERR.value();
  });

  const flattenDirectional = (mat: FormulaValue[][], ignoreMode: number, scanByCol: boolean): FormulaValue[] => {
    const out: FormulaValue[] = [];
    const rows = mat.length;
    const cols = Math.max(1, ...mat.map((r) => r.length));
    const pushVal = (v: FormulaValue) => {
      const isBlank = v === null || v === '';
      const isErr = isFormulaError(v);
      if (ignoreMode === 1 && isBlank) return;
      if (ignoreMode === 2 && isErr) return;
      if (ignoreMode === 3 && (isBlank || isErr)) return;
      out.push(v);
    };
    if (scanByCol) {
      for (let c = 0; c < cols; c++) for (let r = 0; r < rows; r++) pushVal(mat[r]?.[c] ?? null);
    } else {
      for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) pushVal(mat[r]?.[c] ?? null);
    }
    return out;
  };

  define('TOCOL', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const ignore = Math.trunc(numArg(args, 1, 0) as number);
    const byCol = Boolean(one(args, 2));
    const items = flattenDirectional(mat, ignore, byCol);
    return items.length ? rangeOf(items.map((v) => [v])) : ERR.na();
  });

  define('TOROW', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const ignore = Math.trunc(numArg(args, 1, 0) as number);
    const byCol = Boolean(one(args, 2));
    const items = flattenDirectional(mat, ignore, byCol);
    return items.length ? rangeOf([items]) : ERR.na();
  });

  define('WRAPROWS', (args) => {
    const items = flatten([args[0] ?? null]);
    const wrapCount = Math.trunc(numArg(args, 1) as number);
    const pad = args[2] === undefined || one(args, 2) === null ? ERR.na() : one(args, 2);
    if (!Number.isFinite(wrapCount) || wrapCount < 1) return ERR.value();
    const out: FormulaValue[][] = [];
    for (let i = 0; i < items.length; i += wrapCount) {
      const row: FormulaValue[] = [];
      for (let j = 0; j < wrapCount; j++) {
        row.push(i + j < items.length ? items[i + j] : pad);
      }
      out.push(row);
    }
    return rangeOf(out);
  });

  define('WRAPCOLS', (args) => {
    const items = flatten([args[0] ?? null]);
    const wrapCount = Math.trunc(numArg(args, 1) as number);
    const pad = args[2] === undefined || one(args, 2) === null ? ERR.na() : one(args, 2);
    if (!Number.isFinite(wrapCount) || wrapCount < 1) return ERR.value();
    const cols = Math.ceil(items.length / wrapCount) || 1;
    const out: FormulaValue[][] = Array.from({ length: wrapCount }, () => Array.from({ length: cols }, () => pad));
    items.forEach((v, idx) => {
      const c = Math.floor(idx / wrapCount);
      const r = idx % wrapCount;
      out[r][c] = v;
    });
    return rangeOf(out);
  });

  define('TRIMRANGE', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const empty = (v: FormulaValue) => v === null || v === '';
    let r1 = 0;
    let r2 = mat.length - 1;
    let c1 = 0;
    let c2 = Math.max(0, ...mat.map((r) => r.length)) - 1;
    while (r1 <= r2 && mat[r1].every(empty)) r1++;
    while (r2 >= r1 && mat[r2].every(empty)) r2--;
    while (c1 <= c2) {
      let allEmpty = true;
      for (let r = r1; r <= r2; r++) if (!empty(mat[r]?.[c1] ?? null)) { allEmpty = false; break; }
      if (!allEmpty) break;
      c1++;
    }
    while (c2 >= c1) {
      let allEmpty = true;
      for (let r = r1; r <= r2; r++) if (!empty(mat[r]?.[c2] ?? null)) { allEmpty = false; break; }
      if (!allEmpty) break;
      c2--;
    }
    if (r1 > r2 || c1 > c2) return rangeOf([[null]]);
    return rangeOf(mat.slice(r1, r2 + 1).map((row) => row.slice(c1, c2 + 1)));
  });

  define('UNIQUE', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const byCol = Boolean(one(args, 1));
    const exactlyOnce = Boolean(one(args, 2));
    const list: FormulaValue[][] = byCol
      ? Array.from({ length: Math.max(1, ...mat.map((r) => r.length)) }, (_, c) => mat.map((r) => r[c] ?? null))
      : mat;
    const keyOf = (row: FormulaValue[]) => row.map((v) => `${typeof v}:${text(v)}`).join('\u0001');
    const counts = new Map<string, number>();
    for (const item of list) counts.set(keyOf(item), (counts.get(keyOf(item)) ?? 0) + 1);
    const seen = new Set<string>();
    const kept: FormulaValue[][] = [];
    for (const item of list) {
      const k = keyOf(item);
      if (exactlyOnce && (counts.get(k) ?? 0) !== 1) continue;
      if (seen.has(k)) continue;
      seen.add(k);
      kept.push(item);
    }
    if (!kept.length) return ERR.na();
    if (!byCol) return rangeOf(kept);
    const rows = kept[0]?.length ?? 1;
    return rangeOf(Array.from({ length: rows }, (_, r) => kept.map((col) => col[r] ?? null)));
  });

  define('SORT', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const sortIndex = Math.trunc(numArg(args, 1, 1) as number);
    const sortOrder = Math.trunc(numArg(args, 2, 1) as number) >= 0 ? 1 : -1;
    const byCol = Boolean(one(args, 3));
    if (sortIndex < 1) return ERR.value();
    if (byCol) {
      const cols = Math.max(1, ...mat.map((r) => r.length));
      const colArrays = Array.from({ length: cols }, (_, c) => mat.map((r) => r[c] ?? null));
      colArrays.sort((a, b) => sortOrder * compare(a[sortIndex - 1] ?? null, b[sortIndex - 1] ?? null));
      return rangeOf(mat.map((_, r) => colArrays.map((col) => col[r] ?? null)));
    }
    const sorted = [...mat].sort((a, b) => sortOrder * compare(a[sortIndex - 1] ?? null, b[sortIndex - 1] ?? null));
    return rangeOf(sorted);
  });

  define('SORTBY', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const keys: Array<{ values: FormulaValue[]; order: number }> = [];
    for (let i = 1; i < args.length; i += 2) {
      const byMat = toMatrix(args[i], api);
      if (isFormulaError(byMat)) return byMat;
      const flat = flatten([args[i]]);
      const order = i + 1 < args.length ? (Math.trunc(numArg(args, i + 1, 1) as number) >= 0 ? 1 : -1) : 1;
      keys.push({ values: flat, order });
    }
    const indices = mat.map((_, idx) => idx);
    indices.sort((i, j) => {
      for (const key of keys) {
        const cmp = key.order * compare(key.values[i] ?? null, key.values[j] ?? null);
        if (cmp !== 0) return cmp;
      }
      return 0;
    });
    return rangeOf(indices.map((idx) => mat[idx]));
  });

  define('FILTER', (args) => {
    const mat = toMatrix(args[0], api);
    if (isFormulaError(mat)) return mat;
    const includeMat = toMatrix(args[1], api);
    if (isFormulaError(includeMat)) return includeMat;
    const ifEmpty = args[2] !== undefined ? scalar(args[2]) : ERR.na();
    const out: FormulaValue[][] = [];
    if (includeMat.length === mat.length) {
      for (let r = 0; r < mat.length; r++) {
        const flag = includeMat[r]?.[0];
        if (!isFormulaError(flag) && Boolean(flag)) out.push([...mat[r]]);
      }
    } else if (includeMat.length === 1 && (includeMat[0]?.length ?? 0) === (mat[0]?.length ?? 0)) {
      const colKeep = includeMat[0].map((v) => !isFormulaError(v) && Boolean(v));
      for (const row of mat) {
        const filteredRow = row.filter((_, c) => colKeep[c]);
        if (filteredRow.length) out.push(filteredRow);
      }
    } else {
      return ERR.value();
    }
    return out.length ? rangeOf(out) : ifEmpty;
  });

  const aggregateGroup = (fnName: string, values: FormulaValue[]): FormulaValue => {
    const nums = values.filter((v): v is number => typeof v === 'number');
    switch (fnName) {
      case 'AVERAGE': return nums.length ? nums.reduce((a, b) => a + b, 0) / nums.length : 0;
      case 'COUNT': return nums.length;
      case 'COUNTA': return values.filter((v) => v !== null && v !== '').length;
      case 'MIN': return nums.length ? Math.min(...nums) : 0;
      case 'MAX': return nums.length ? Math.max(...nums) : 0;
      case 'SUM':
      default: return nums.reduce((a, b) => a + b, 0);
    }
  };

  define('GROUPBY', (args) => {
    const rowFields = toMatrix(args[0], api);
    const valuesMat = toMatrix(args[1], api);
    if (isFormulaError(rowFields)) return rowFields;
    if (isFormulaError(valuesMat)) return valuesMat;
    const fnArg = args[2];
    const fnName = isLambda(fnArg) ? 'LAMBDA' : (text(one(args, 2) ?? 'SUM').toUpperCase() || 'SUM');
    const groups = new Map<string, { key: FormulaValue[]; vals: FormulaValue[] }>();
    for (let r = 0; r < rowFields.length; r++) {
      const key = rowFields[r] ?? [null];
      const mapKey = key.map((v) => text(v)).join('|');
      const entry = groups.get(mapKey) ?? { key, vals: [] };
      const val = valuesMat[r]?.[0] ?? null;
      entry.vals.push(val);
      groups.set(mapKey, entry);
    }
    const rows: FormulaValue[][] = [];
    for (const entry of groups.values()) {
      const agg = isLambda(fnArg)
        ? scalar(invokeLambda(fnArg, [{ kind: 'range', rows: entry.vals.map((v) => [v]) }], {} as EvalContext))
        : aggregateGroup(fnName, entry.vals);
      rows.push([...entry.key, agg]);
    }
    return rows.length ? rangeOf(rows) : ERR.na();
  });

  define('PIVOTBY', (args) => {
    const rowFields = toMatrix(args[0], api);
    const colFields = toMatrix(args[1], api);
    const valuesMat = toMatrix(args[2], api);
    if (isFormulaError(rowFields)) return rowFields;
    if (isFormulaError(colFields)) return colFields;
    if (isFormulaError(valuesMat)) return valuesMat;
    const fnName = (text(one(args, 3) ?? 'SUM').toUpperCase() || 'SUM');
    const rowKeys: string[] = [];
    const colKeys: string[] = [];
    const bucket = new Map<string, FormulaValue[]>();
    for (let r = 0; r < rowFields.length; r++) {
      const rk = text(rowFields[r]?.[0] ?? '');
      const ck = text(colFields[r]?.[0] ?? '');
      if (!rowKeys.includes(rk)) rowKeys.push(rk);
      if (!colKeys.includes(ck)) colKeys.push(ck);
      const key = `${rk}\u0001${ck}`;
      const list = bucket.get(key) ?? [];
      list.push(valuesMat[r]?.[0] ?? null);
      bucket.set(key, list);
    }
    const header: FormulaValue[] = ['', ...colKeys];
    const out: FormulaValue[][] = [header];
    for (const rk of rowKeys) {
      const line: FormulaValue[] = [rk];
      for (const ck of colKeys) {
        line.push(aggregateGroup(fnName, bucket.get(`${rk}\u0001${ck}`) ?? []));
      }
      out.push(line);
    }
    return rangeOf(out);
  });

  define('PERCENTOF', (args) => {
    const subset = numbers([args[0] ?? null]);
    const total = numbers([args[1] ?? null]);
    if (isFormulaError(subset)) return subset;
    if (isFormulaError(total)) return total;
    const den = total.reduce((a, b) => a + b, 0);
    return den === 0 ? ERR.div0() : subset.reduce((a, b) => a + b, 0) / den;
  });

  defineSpecial('INDIRECT', (argNodes, ctx, evalArg) => {
    if (!argNodes.length) return ERR.value();
    const raw = text(evalArg(argNodes[0], ctx)).trim();
    if (!raw) return ERR.ref();
    const exIdx = raw.indexOf('!');
    let sheetName: string | undefined;
    let addr = raw;
    if (exIdx >= 0) {
      sheetName = raw.slice(0, exIdx).replace(/^'(.*)'$/, '$1');
      addr = raw.slice(exIdx + 1);
    }
    const cleaned = addr.replace(/\$/g, '').toUpperCase();
    const colon = cleaned.indexOf(':');
    if (colon >= 0) {
      const start = cleaned.slice(0, colon);
      const end = cleaned.slice(colon + 1);
      if (!parseRef(start) || !parseRef(end)) return ERR.ref();
      return ctx.getRange(start, end, sheetName);
    }
    if (!parseRef(cleaned)) return ERR.ref();
    return ctx.getCell(cleaned, sheetName);
  });

  defineSpecial('OFFSET', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 3) return ERR.value();
    const base = argNodes[0];
    let startRef = '';
    let endRef = '';
    let sheetName: string | undefined;
    if (base.t === 'ref') {
      startRef = base.v;
      endRef = base.v;
      sheetName = base.sheet;
    } else if (base.t === 'range') {
      startRef = base.a;
      endRef = base.b;
      sheetName = base.sheet;
    } else {
      return ERR.value();
    }
    const a = parseRef(startRef);
    const b = parseRef(endRef);
    if (!a || !b) return ERR.ref();
    const rowOff = numeric(evalArg(argNodes[1], ctx));
    const colOff = numeric(evalArg(argNodes[2], ctx));
    if (isFormulaError(rowOff)) return rowOff;
    if (isFormulaError(colOff)) return colOff;
    const baseH = Math.abs(b.row - a.row) + 1;
    const baseW = Math.abs(b.col - a.col) + 1;
    const h = argNodes[3] ? numeric(evalArg(argNodes[3], ctx)) : baseH;
    const w = argNodes[4] ? numeric(evalArg(argNodes[4], ctx)) : baseW;
    if (isFormulaError(h)) return h;
    if (isFormulaError(w)) return w;
    if (h < 1 || w < 1) return ERR.ref();
    const r1 = Math.min(a.row, b.row) + Math.trunc(rowOff);
    const c1 = Math.min(a.col, b.col) + Math.trunc(colOff);
    if (r1 < 1 || c1 < 1) return ERR.ref();
    const r2 = r1 + Math.trunc(h) - 1;
    const c2 = c1 + Math.trunc(w) - 1;
    const refA = `${columnName(c1)}${r1}`;
    const refB = `${columnName(c2)}${r2}`;
    if (r1 === r2 && c1 === c2) return ctx.getCell(refA, sheetName);
    return ctx.getRange(refA, refB, sheetName);
  });

  defineSpecial('FORMULATEXT', (argNodes, ctx) => {
    const node = argNodes[0];
    if (!node || node.t !== 'ref') return ERR.na();
    const f = ctx.getCellFormula?.(node.v, node.sheet);
    return f ? (f.startsWith('=') ? f : `=${f}`) : ERR.na();
  });

  defineSpecial('AREAS', (argNodes) => {
    const node = argNodes[0];
    if (!node) return ERR.value();
    if (node.t === 'ref' || node.t === 'range' || node.t === 'colrange' || node.t === 'rowrange' || node.t === 'table') return 1;
    return 1;
  });

  defineSpecial('CELL', (argNodes, ctx, evalArg) => {
    const infoType = text(evalArg(argNodes[0], ctx)).toLowerCase();
    const refNode = argNodes[1];
    const ref = refNode?.t === 'ref' ? refNode.v : (refNode?.t === 'range' ? refNode.a : (ctx.getCurrentRef?.() ?? 'A1'));
    const sheetName = refNode && 'sheet' in refNode ? (refNode as { sheet?: string }).sheet : undefined;
    const pos = parseRef(ref);
    if (infoType === 'address') return pos ? `$${columnName(pos.col)}$${pos.row}` : '$A$1';
    if (infoType === 'row') return pos?.row ?? 1;
    if (infoType === 'col') return pos?.col ?? 1;
    if (infoType === 'contents') return ctx.getCell(ref, sheetName);
    if (infoType === 'width') return 8;
    if (infoType === 'type') {
      const val = ctx.getCell(ref, sheetName);
      if (val === null || val === '') return 'b';
      if (typeof val === 'number' || typeof val === 'boolean') return 'v';
      return 'l';
    }
    return '';
  });

  /* ---------------- 2. Functional / LET / LAMBDA Helpers ---------------- */

  defineSpecial('LET', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 3 || argNodes.length % 2 === 0) return ERR.value();
    let localCtx = ctx;
    for (let i = 0; i < argNodes.length - 1; i += 2) {
      const nameNode = argNodes[i];
      if (nameNode.t !== 'ident') return ERR.value();
      const val = evalArg(argNodes[i + 1], localCtx);
      localCtx = withEnv(localCtx, { [nameNode.v]: val });
    }
    return evalArg(argNodes[argNodes.length - 1], localCtx);
  });

  defineSpecial('LAMBDA', (argNodes, ctx) => {
    if (argNodes.length < 1) return ERR.value();
    const params: string[] = [];
    for (let i = 0; i < argNodes.length - 1; i++) {
      const pNode = argNodes[i];
      if (pNode.t !== 'ident') return ERR.value();
      params.push(pNode.v);
    }
    const body = argNodes[argNodes.length - 1];
    const lambda: LambdaValue = {
      kind: 'lambda',
      params,
      body: body as FormulaNode,
      env: new Map(ctx.env ?? []),
    };
    return lambda;
  });

  defineSpecial('ISOMITTED', (argNodes, ctx, evalArg) => {
    const target = argNodes[0];
    if (!target) return true;
    if (target.t === 'ident' && ctx.env) {
      return ctx.env.get(target.v) === null;
    }
    return evalArg(target, ctx) === null;
  });

  defineSpecial('MAP', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 2) return ERR.value();
    const fnVal = evalArg(argNodes[argNodes.length - 1], ctx);
    if (!isLambda(fnVal)) return ERR.value();
    const mats: FormulaValue[][][] = [];
    for (let i = 0; i < argNodes.length - 1; i++) {
      const m = toMatrix(evalArg(argNodes[i], ctx), api);
      if (isFormulaError(m)) return m;
      mats.push(m);
    }
    const rows = Math.max(...mats.map((m) => m.length));
    const cols = Math.max(...mats.map((m) => Math.max(1, ...m.map((r) => r.length))));
    const out: FormulaValue[][] = [];
    for (let r = 0; r < rows; r++) {
      const row: FormulaValue[] = [];
      for (let c = 0; c < cols; c++) {
        const callArgs = mats.map((m) => m[r]?.[c] ?? null);
        row.push(scalar(invokeLambda(fnVal, callArgs, ctx)));
      }
      out.push(row);
    }
    return rangeOf(out);
  });

  defineSpecial('REDUCE', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 3) return ERR.value();
    let acc = evalArg(argNodes[0], ctx);
    const items = flatten([evalArg(argNodes[1], ctx)]);
    const fnVal = evalArg(argNodes[2], ctx);
    if (!isLambda(fnVal)) return ERR.value();
    for (const item of items) {
      acc = invokeLambda(fnVal, [acc, item], ctx);
    }
    return scalar(acc);
  });

  defineSpecial('SCAN', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 3) return ERR.value();
    let acc = evalArg(argNodes[0], ctx);
    const mat = toMatrix(evalArg(argNodes[1], ctx), api);
    if (isFormulaError(mat)) return mat;
    const fnVal = evalArg(argNodes[2], ctx);
    if (!isLambda(fnVal)) return ERR.value();
    const out: FormulaValue[][] = [];
    for (const srcRow of mat) {
      const row: FormulaValue[] = [];
      for (const item of srcRow) {
        acc = invokeLambda(fnVal, [acc, item], ctx);
        row.push(scalar(acc));
      }
      out.push(row);
    }
    return rangeOf(out);
  });

  defineSpecial('BYROW', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 2) return ERR.value();
    const mat = toMatrix(evalArg(argNodes[0], ctx), api);
    if (isFormulaError(mat)) return mat;
    const fnVal = evalArg(argNodes[1], ctx);
    if (!isLambda(fnVal)) return ERR.value();
    const out: FormulaValue[][] = mat.map((row) => [
      scalar(invokeLambda(fnVal, [{ kind: 'range', rows: [row] }], ctx)),
    ]);
    return rangeOf(out);
  });

  defineSpecial('BYCOL', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 2) return ERR.value();
    const mat = toMatrix(evalArg(argNodes[0], ctx), api);
    if (isFormulaError(mat)) return mat;
    const fnVal = evalArg(argNodes[1], ctx);
    if (!isLambda(fnVal)) return ERR.value();
    const cols = Math.max(1, ...mat.map((r) => r.length));
    const row: FormulaValue[] = [];
    for (let c = 0; c < cols; c++) {
      const colRange: RangeValue = { kind: 'range', rows: mat.map((r) => [r[c] ?? null]) };
      row.push(scalar(invokeLambda(fnVal, [colRange], ctx)));
    }
    return rangeOf([row]);
  });

  defineSpecial('MAKEARRAY', (argNodes, ctx, evalArg) => {
    if (argNodes.length < 3) return ERR.value();
    const rows = numeric(evalArg(argNodes[0], ctx));
    const cols = numeric(evalArg(argNodes[1], ctx));
    if (isFormulaError(rows)) return rows;
    if (isFormulaError(cols)) return cols;
    const fnVal = evalArg(argNodes[2], ctx);
    if (!isLambda(fnVal) || rows < 1 || cols < 1 || rows * cols > 50000) return ERR.value();
    const out: FormulaValue[][] = [];
    for (let r = 1; r <= Math.trunc(rows); r++) {
      const row: FormulaValue[] = [];
      for (let c = 1; c <= Math.trunc(cols); c++) {
        row.push(scalar(invokeLambda(fnVal, [r, c], ctx)));
      }
      out.push(row);
    }
    return rangeOf(out);
  });

  define('ISNONTEXT', (args) => typeof one(args) !== 'string');

  /* ---------------- 3. Text & Regex ---------------- */

  define('TEXTSPLIT', (args) => {
    const src = strArg(args, 0);
    const colDelim = args[1] === undefined || one(args, 1) === null ? null : strArg(args, 1);
    const rowDelim = args[2] === undefined || one(args, 2) === null ? null : strArg(args, 2);
    const ignoreEmpty = Boolean(one(args, 3));
    const matchMode = Math.trunc(numArg(args, 4, 0) as number);
    const pad = args[5] === undefined || one(args, 5) === null ? ERR.na() : one(args, 5);
    const splitBy = (input: string, delim: string | null): string[] => {
      if (!delim) return [input];
      const parts = matchMode === 1
        ? input.split(new RegExp(delim.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), 'i'))
        : input.split(delim);
      return ignoreEmpty ? parts.filter((p) => p !== '') : parts;
    };
    const rowsRaw = splitBy(src, rowDelim);
    const grid = rowsRaw.map((line) => splitBy(line, colDelim));
    const maxCols = Math.max(1, ...grid.map((r) => r.length));
    return rangeOf(grid.map((row) => Array.from({ length: maxCols }, (_, i) => (i < row.length ? row[i] : pad))));
  });

  define('REGEXTEST', (args) => {
    const input = strArg(args, 0);
    const pattern = strArg(args, 1);
    const caseInsensitive = Boolean(one(args, 2));
    try {
      return new RegExp(pattern, caseInsensitive ? 'i' : '').test(input);
    } catch {
      return ERR.value();
    }
  });

  define('REGEXEXTRACT', (args) => {
    const input = strArg(args, 0);
    const pattern = strArg(args, 1);
    const returnMode = Math.trunc(numArg(args, 2, 0) as number);
    const caseInsensitive = Boolean(one(args, 3));
    try {
      const flags = `${returnMode === 1 ? 'g' : ''}${caseInsensitive ? 'i' : ''}`;
      const re = new RegExp(pattern, flags);
      if (returnMode === 1) {
        const matches = [...input.matchAll(re)].map((m) => m[0]);
        return matches.length ? rangeOf([matches]) : ERR.na();
      }
      const m = re.exec(input);
      if (!m) return ERR.na();
      if (returnMode === 2 && m.length > 1) {
        return rangeOf([m.slice(1).map((g) => g ?? '')]);
      }
      return m[0];
    } catch {
      return ERR.value();
    }
  });

  define('REGEXREPLACE', (args) => {
    const input = strArg(args, 0);
    const pattern = strArg(args, 1);
    const replacement = strArg(args, 2);
    const occurrence = Math.trunc(numArg(args, 3, 0) as number);
    const caseInsensitive = Boolean(one(args, 4));
    try {
      const re = new RegExp(pattern, `g${caseInsensitive ? 'i' : ''}`);
      if (occurrence === 0) return input.replace(re, replacement);
      const matches = [...input.matchAll(re)];
      if (!matches.length) return input;
      const targetIndex = occurrence > 0 ? occurrence - 1 : matches.length + occurrence;
      if (targetIndex < 0 || targetIndex >= matches.length) return input;
      const m = matches[targetIndex];
      const idx = m.index ?? 0;
      const replaced = m[0].replace(new RegExp(pattern, caseInsensitive ? 'i' : ''), replacement);
      return input.slice(0, idx) + replaced + input.slice(idx + m[0].length);
    } catch {
      return ERR.value();
    }
  });

  define('BAHTTEXT', (args) => {
    const n = numArg(args, 0);
    if (isFormulaError(n)) return n;
    const digits = ['ศูนย์', 'หนึ่ง', 'สอง', 'สาม', 'สี่', 'ห้า', 'หก', 'เจ็ด', 'แปด', 'เก้า'];
    const units = ['', 'สิบ', 'ร้อย', 'พัน', 'หมื่น', 'แสน', 'ล้าน'];
    const readInt = (num: number): string => {
      if (num === 0) return digits[0];
      const s = String(Math.floor(num));
      let out = '';
      for (let i = 0; i < s.length; i++) {
        const d = Number(s[i]);
        const pos = (s.length - 1 - i) % 6;
        if (d !== 0) {
          if (pos === 1 && d === 1) out += 'สิบ';
          else if (pos === 1 && d === 2) out += 'ยี่สิบ';
          else if (pos === 0 && d === 1 && i > 0) out += 'เอ็ด';
          else out += digits[d] + units[pos];
        }
        if (pos === 0 && i < s.length - 1) out += 'ล้าน';
      }
      return out;
    };
    const neg = n < 0 ? 'ลบ' : '';
    const abs = Math.round(Math.abs(n) * 100);
    const baht = Math.floor(abs / 100);
    const satang = abs % 100;
    return `${neg}${readInt(baht)}บาท${satang === 0 ? 'ถ้วน' : `${readInt(satang)}สตางค์`}`;
  });

  define('DBCS', (args) =>
    // Excel converts half-width katakana to full-width and leaves ASCII alone;
    // NFKC gives exactly that compatibility mapping.
    strArg(args, 0).replace(/[｡-ﾟ]/g, (character) => character.normalize('NFKC')),
  );

  /* ---------------- 4. Matrix Functions ---------------- */

  const numericMatrix = (val: EvalValue | undefined): number[][] | FormulaError => {
    const mat = toMatrix(val, api);
    if (isFormulaError(mat)) return mat;
    const out: number[][] = [];
    for (const row of mat) {
      const nums: number[] = [];
      for (const cell of row) {
        if (typeof cell !== 'number') return ERR.value();
        nums.push(cell);
      }
      out.push(nums);
    }
    return out;
  };

  define('MMULT', (args) => {
    const a = numericMatrix(args[0]);
    const b = numericMatrix(args[1]);
    if (isFormulaError(a)) return a;
    if (isFormulaError(b)) return b;
    const colsA = a[0]?.length ?? 0;
    if (!a.length || !b.length || colsA !== b.length) return ERR.value();
    const colsB = b[0]?.length ?? 0;
    const out: FormulaValue[][] = Array.from({ length: a.length }, (_, r) =>
      Array.from({ length: colsB }, (__, c) => {
        let sum = 0;
        for (let k = 0; k < colsA; k++) sum += a[r][k] * b[k][c];
        return sum;
      }),
    );
    return rangeOf(out);
  });

  define('MINVERSE', (args) => {
    const mat = numericMatrix(args[0]);
    if (isFormulaError(mat)) return mat;
    const n = mat.length;
    if (!n || mat.some((r) => r.length !== n)) return ERR.value();
    const aug = mat.map((row, r) => [
      ...row,
      ...Array.from({ length: n }, (_, c) => (r === c ? 1 : 0)),
    ]);
    for (let i = 0; i < n; i++) {
      let pivot = i;
      for (let r = i + 1; r < n; r++) {
        if (Math.abs(aug[r][i]) > Math.abs(aug[pivot][i])) pivot = r;
      }
      if (Math.abs(aug[pivot][i]) < 1e-12) return ERR.num();
      [aug[i], aug[pivot]] = [aug[pivot], aug[i]];
      const div = aug[i][i];
      for (let c = 0; c < 2 * n; c++) aug[i][c] /= div;
      for (let r = 0; r < n; r++) {
        if (r === i) continue;
        const factor = aug[r][i];
        for (let c = 0; c < 2 * n; c++) aug[r][c] -= factor * aug[i][c];
      }
    }
    return rangeOf(aug.map((row) => row.slice(n).map((v) => (Math.abs(v) < 1e-12 ? 0 : v))));
  });

  define('MUNIT', (args) => {
    const dim = Math.trunc(numArg(args, 0) as number);
    if (!Number.isFinite(dim) || dim < 1 || dim > 200) return ERR.value();
    return rangeOf(Array.from({ length: dim }, (_, r) => Array.from({ length: dim }, (__, c) => (r === c ? 1 : 0))));
  });

  /* ---------------- 5. Database Functions ---------------- */

  const filterDbValues = (args: EvalValue[]): FormulaValue[] | FormulaError => {
    const db = matrix(args[0] ?? null);
    if (isFormulaError(db)) return db;
    if (db.length < 2) return ERR.value();
    const headers = db[0].map((v) => text(v).toLowerCase());
    const field = one(args, 1);
    const fieldIdx = typeof field === 'number' ? field - 1 : headers.indexOf(text(field).toLowerCase());
    if (fieldIdx < 0 || fieldIdx >= headers.length) return ERR.value();
    const crit = matrix(args[2] ?? null);
    if (isFormulaError(crit)) return crit;
    const critHeaders = crit[0] ?? [];
    const matched: FormulaValue[] = [];
    for (let r = 1; r < db.length; r++) {
      let rowOk = crit.length < 2;
      for (let cr = 1; cr < crit.length; cr++) {
        let allConds = true;
        for (let cc = 0; cc < critHeaders.length; cc++) {
          const expected = crit[cr]?.[cc];
          if (expected === null || expected === undefined || text(expected) === '') continue;
          const idx = headers.indexOf(text(critHeaders[cc]).toLowerCase());
          if (idx < 0 || !criteriaMatches(db[r]?.[idx] ?? null, expected)) { allConds = false; break; }
        }
        if (allConds) { rowOk = true; break; }
      }
      if (rowOk) matched.push(db[r]?.[fieldIdx] ?? null);
    }
    return matched;
  };

  define('DCOUNTA', (args) => {
    const vals = filterDbValues(args);
    return isFormulaError(vals) ? vals : vals.filter((v) => v !== null && v !== '').length;
  });

  define('DGET', (args) => {
    const vals = filterDbValues(args);
    if (isFormulaError(vals)) return vals;
    if (vals.length === 0) return ERR.value();
    if (vals.length > 1) return ERR.num();
    return vals[0];
  });

  define('DSTDEV', (args) => {
    const vals = filterDbValues(args);
    if (isFormulaError(vals)) return vals;
    const nums = vals.filter((v): v is number => typeof v === 'number');
    if (nums.length < 2) return ERR.div0();
    const mean = nums.reduce((a, b) => a + b, 0) / nums.length;
    return Math.sqrt(nums.reduce((s, x) => s + (x - mean) ** 2, 0) / (nums.length - 1));
  });

  define('DSTDEVP', (args) => {
    const vals = filterDbValues(args);
    if (isFormulaError(vals)) return vals;
    const nums = vals.filter((v): v is number => typeof v === 'number');
    if (!nums.length) return ERR.div0();
    const mean = nums.reduce((a, b) => a + b, 0) / nums.length;
    return Math.sqrt(nums.reduce((s, x) => s + (x - mean) ** 2, 0) / nums.length);
  });

  /* ---------------- 6. Statistical & Forecast ---------------- */

  const logComb = (n: number, k: number): number => lnGamma(n + 1) - lnGamma(k + 1) - lnGamma(n - k + 1);
  const binomP = (k: number, n: number, p: number): number =>
    Math.exp(logComb(n, k) + k * Math.log(p) + (n - k) * Math.log(1 - p));

  define('BINOM.DIST.RANGE', (args) => {
    const n = Math.trunc(numArg(args, 0) as number);
    const p = numArg(args, 1) as number;
    const s = Math.trunc(numArg(args, 2) as number);
    const s2 = one(args, 3) === null ? s : Math.trunc(numArg(args, 3) as number);
    if (n < 0 || p < 0 || p > 1 || s < 0 || s2 < s || s2 > n) return ERR.num();
    let total = 0;
    for (let k = s; k <= s2; k++) total += binomP(k, n, p);
    return total;
  });

  define('CRITBINOM', (args) => {
    const n = Math.trunc(numArg(args, 0) as number);
    const p = numArg(args, 1) as number;
    const alpha = numArg(args, 2) as number;
    if (n < 0 || p < 0 || p > 1 || alpha < 0 || alpha > 1) return ERR.num();
    let cdf = 0;
    for (let x = 0; x <= n; x++) {
      cdf += binomP(x, n, p);
      if (cdf >= alpha) return x;
    }
    return n;
  });

  define('FREQUENCY', (args) => {
    const data = numbers([args[0] ?? null]);
    const bins = numbers([args[1] ?? null]);
    if (isFormulaError(data)) return data;
    if (isFormulaError(bins)) return bins;
    const sortedBins = [...bins].sort((a, b) => a - b);
    const counts = new Array<number>(sortedBins.length + 1).fill(0);
    for (const v of data) {
      let placed = false;
      for (let i = 0; i < sortedBins.length; i++) {
        if (v <= sortedBins[i]) { counts[i]++; placed = true; break; }
      }
      if (!placed) counts[sortedBins.length]++;
    }
    return rangeOf(counts.map((c) => [c]));
  });

  define('GAUSS', (args) => {
    const z = numArg(args, 0);
    return isFormulaError(z) ? z : normCdf(z) - 0.5;
  });

  define('PHI', (args) => {
    const x = numArg(args, 0);
    return isFormulaError(x) ? x : normPdf(x);
  });

  define('MODE.MULT', (args) => {
    const v = numbers(args);
    if (isFormulaError(v)) return v;
    const counts = new Map<number, number>();
    let maxCount = 0;
    for (const x of v) {
      const c = (counts.get(x) ?? 0) + 1;
      counts.set(x, c);
      if (c > maxCount) maxCount = c;
    }
    if (maxCount < 2) return ERR.na();
    const modes: number[] = [];
    counts.forEach((c, val) => { if (c === maxCount) modes.push(val); });
    return rangeOf(modes.map((m) => [m]));
  });

  define('WEIBULL.DIST', (args) => {
    const x = numArg(args, 0);
    const alpha = numArg(args, 1);
    const beta = numArg(args, 2);
    const cum = Boolean(one(args, 3));
    if (isFormulaError(x)) return x;
    if (isFormulaError(alpha)) return alpha;
    if (isFormulaError(beta)) return beta;
    if (x < 0 || alpha <= 0 || beta <= 0) return ERR.num();
    return cum
      ? 1 - Math.exp(-Math.pow(x / beta, alpha))
      : (alpha / Math.pow(beta, alpha)) * Math.pow(x, alpha - 1) * Math.exp(-Math.pow(x / beta, alpha));
  });

  const linearFit = (yVals: number[], xVals: number[]): { slope: number; intercept: number } => {
    const n = yVals.length;
    const mx = xVals.reduce((a, b) => a + b, 0) / n;
    const my = yVals.reduce((a, b) => a + b, 0) / n;
    let num = 0;
    let den = 0;
    for (let i = 0; i < n; i++) {
      num += (xVals[i] - mx) * (yVals[i] - my);
      den += (xVals[i] - mx) ** 2;
    }
    const slope = den ? num / den : 0;
    return { slope, intercept: my - slope * mx };
  };

  define('LINEST', (args) => {
    const y = numbers([args[0] ?? null]);
    if (isFormulaError(y)) return y;
    const x = args[1] !== undefined && one(args, 1) !== null ? numbers([args[1]]) : y.map((_, i) => i + 1);
    if (isFormulaError(x)) return x;
    if (!y.length || y.length !== x.length) return ERR.ref();
    const { slope, intercept } = linearFit(y, x);
    return rangeOf([[slope, intercept]]);
  });

  define('LOGEST', (args) => {
    const y = numbers([args[0] ?? null]);
    if (isFormulaError(y)) return y;
    if (y.some((v) => v <= 0)) return ERR.num();
    const x = args[1] !== undefined && one(args, 1) !== null ? numbers([args[1]]) : y.map((_, i) => i + 1);
    if (isFormulaError(x)) return x;
    const { slope, intercept } = linearFit(y.map((v) => Math.log(v)), x);
    return rangeOf([[Math.exp(slope), Math.exp(intercept)]]);
  });

  define('TREND', (args) => {
    const y = numbers([args[0] ?? null]);
    if (isFormulaError(y)) return y;
    const x = args[1] !== undefined && one(args, 1) !== null ? numbers([args[1]]) : y.map((_, i) => i + 1);
    if (isFormulaError(x)) return x;
    const newX = args[2] !== undefined && one(args, 2) !== null ? numbers([args[2]]) : x;
    if (isFormulaError(newX)) return newX;
    const { slope, intercept } = linearFit(y, x);
    return rangeOf(newX.map((xv) => [slope * xv + intercept]));
  });

  define('GROWTH', (args) => {
    const y = numbers([args[0] ?? null]);
    if (isFormulaError(y)) return y;
    if (y.some((v) => v <= 0)) return ERR.num();
    const x = args[1] !== undefined && one(args, 1) !== null ? numbers([args[1]]) : y.map((_, i) => i + 1);
    if (isFormulaError(x)) return x;
    const newX = args[2] !== undefined && one(args, 2) !== null ? numbers([args[2]]) : x;
    if (isFormulaError(newX)) return newX;
    const { slope, intercept } = linearFit(y.map((v) => Math.log(v)), x);
    const b = Math.exp(intercept);
    const m = Math.exp(slope);
    return rangeOf(newX.map((xv) => [b * Math.pow(m, xv)]));
  });

  define('ZTEST', (args) => {
    const values = numbers([args[0] ?? null]);
    if (isFormulaError(values)) return values;
    const x = numArg(args, 1) as number;
    const mean = values.reduce((s, v) => s + v, 0) / values.length;
    const variance = values.reduce((s, v) => s + (v - mean) ** 2, 0) / Math.max(1, values.length - 1);
    const sd = one(args, 2) === null ? Math.sqrt(variance) : (numArg(args, 2) as number);
    return sd === 0 ? ERR.div0() : 1 - normCdf((mean - x) / (sd / Math.sqrt(values.length)));
  });

  define('CHITEST', (args) => {
    const actual = matrix(args[0] ?? null);
    const expected = matrix(args[1] ?? null);
    if (isFormulaError(actual)) return actual;
    if (isFormulaError(expected)) return expected;
    let chi = 0;
    for (let r = 0; r < actual.length; r++) {
      for (let c = 0; c < actual[r].length; c++) {
        const exp = Number(expected[r]?.[c] ?? 0);
        if (!exp) return ERR.div0();
        chi += ((Number(actual[r][c] ?? 0) - exp) ** 2) / exp;
      }
    }
    const df = Math.max(1, (actual.length - 1) * ((actual[0]?.length ?? 1) - 1));
    // Wilson-Hilferty approximation to chi-square survival function
    const z = (Math.pow(chi / df, 1 / 3) - (1 - 2 / (9 * df))) / Math.sqrt(2 / (9 * df));
    return 1 - normCdf(z);
  });

  const etsFit = (values: number[], timeline: number[]): { level: number; trend: number; rmse: number; seasonality: number } => {
    const n = values.length;
    const { slope, intercept } = linearFit(values, timeline);
    let sqErr = 0;
    for (let i = 0; i < n; i++) {
      const pred = slope * timeline[i] + intercept;
      sqErr += (values[i] - pred) ** 2;
    }
    const rmse = Math.sqrt(sqErr / Math.max(1, n - 2));
    return { level: intercept, trend: slope, rmse, seasonality: detectSeasonality(values) };
  };

  const detectSeasonality = (values: number[]): number => {
    const n = values.length;
    if (n < 4) return 0;
    const mean = values.reduce((a, b) => a + b, 0) / n;
    const denom = values.reduce((a, v) => a + (v - mean) ** 2, 0);
    if (denom === 0) return 0;
    let bestLag = 0;
    let bestCorr = 0.5;
    const maxLag = Math.min(24, Math.floor(n / 2));
    for (let lag = 2; lag <= maxLag; lag++) {
      let num = 0;
      for (let i = lag; i < n; i++) {
        num += (values[i] - mean) * (values[i - lag] - mean);
      }
      const corr = num / denom;
      if (corr > bestCorr) { bestCorr = corr; bestLag = lag; }
    }
    return bestLag;
  };

  define('FORECAST.ETS', (args) => {
    const target = numArg(args, 0) as number;
    const values = numbers([args[1] ?? null]);
    const timeline = numbers([args[2] ?? null]);
    if (isFormulaError(target)) return target;
    if (isFormulaError(values)) return values;
    if (isFormulaError(timeline)) return timeline;
    if (values.length < 2 || values.length !== timeline.length) return ERR.na();
    const fit = etsFit(values, timeline);
    return fit.trend * target + fit.level;
  });

  define('FORECAST.ETS.CONFINT', (args) => {
    const values = numbers([args[1] ?? null]);
    const timeline = numbers([args[2] ?? null]);
    const conf = numArg(args, 3, 0.95) as number;
    if (isFormulaError(conf)) return conf;
    if (isFormulaError(values)) return values;
    if (isFormulaError(timeline)) return timeline;
    if (values.length < 2 || values.length !== timeline.length) return ERR.na();
    if (conf <= 0 || conf >= 1) return ERR.num();
    const fit = etsFit(values, timeline);
    const z = normInv(0.5 + conf / 2);
    return z * fit.rmse;
  });

  define('FORECAST.ETS.SEASONALITY', (args) => {
    const values = numbers([args[0] ?? null]);
    if (isFormulaError(values)) return values;
    if (values.length < 2) return ERR.na();
    return detectSeasonality(values);
  });

  define('FORECAST.ETS.STAT', (args) => {
    const values = numbers([args[0] ?? null]);
    const timeline = numbers([args[1] ?? null]);
    const statType = Math.trunc(numArg(args, 2, 1) as number);
    if (isFormulaError(statType)) return statType;
    if (isFormulaError(values)) return values;
    if (isFormulaError(timeline)) return timeline;
    if (values.length < 2 || values.length !== timeline.length) return ERR.na();
    if (statType < 1 || statType > 8) return ERR.num();
    const fit = etsFit(values, timeline);
    if (statType === 1) return 0.5; // alpha
    if (statType === 2) return 0.2; // beta
    if (statType === 3) return fit.seasonality > 0 ? 0.2 : 0; // gamma
    if (statType === 8) return fit.seasonality; // step/season length
    return fit.rmse;
  });

  /* ---------------- 7. Engineering ---------------- */

  const besselJ = (x: number, n: number): number => {
    let sum = 0;
    for (let k = 0; k < 25; k++) {
      const sign = k % 2 === 0 ? 1 : -1;
      sum += sign * Math.pow(x / 2, 2 * k + n) / (Math.exp(lnGamma(k + 1) + lnGamma(k + n + 1)));
    }
    return sum;
  };
  const besselI = (x: number, n: number): number => {
    let sum = 0;
    for (let k = 0; k < 25; k++) {
      sum += Math.pow(x / 2, 2 * k + n) / Math.exp(lnGamma(k + 1) + lnGamma(k + n + 1));
    }
    return sum;
  };
  define('BESSELJ', (args) => { const x = numArg(args, 0) as number; const n = Math.trunc(numArg(args, 1) as number); return n < 0 ? ERR.num() : besselJ(x, n); });
  define('BESSELI', (args) => { const x = numArg(args, 0) as number; const n = Math.trunc(numArg(args, 1) as number); return n < 0 ? ERR.num() : besselI(x, n); });
  define('BESSELY', (args) => {
    const x = numArg(args, 0) as number;
    const n = Math.trunc(numArg(args, 1) as number);
    if (x <= 0 || n < 0) return ERR.num();
    // Numerical Recipes rational approximations; accurate to ~1e-8 and match
    // Excel's BESSELY far better than a finite-difference order trick.
    const y0 = (value: number): number => {
      if (value < 8) {
        const y = value * value;
        const a = -2957821389 + y * (7062834065 + y * (-512359803.6 + y * (10879881.29 + y * (-86327.92757 + y * 228.4622733))));
        const b = 40076544269 + y * (745249964.8 + y * (7189466.438 + y * (47447.2647 + y * (226.1030244 + y))));
        return a / b + 0.636619772 * besselJ(value, 0) * Math.log(value);
      }
      const z = 8 / value;
      const y = z * z;
      const xx = value - 0.785398164;
      const a = 1 + y * (-0.001098628627 + y * (0.00002734510407 + y * (-0.000002073370639 + y * 0.0000002093887211)));
      const b = -0.01562499995 + y * (0.0001430488765 + y * (-0.000006911147651 + y * (0.0000007621095161 - y * 0.0000000934935152)));
      return Math.sqrt(0.636619772 / value) * (Math.sin(xx) * a + z * Math.cos(xx) * b);
    };
    const y1 = (value: number): number => {
      if (value < 8) {
        const y = value * value;
        const a = value * (-4900604943000 + y * (1275274390000 + y * (-51534381390 + y * (734926455.1 + y * (-42379227.26 + y * 851193.7935)))));
        const b = 24995805700000 + y * (424441966400 + y * (3733650367 + y * (22459040.02 + y * (102042.605 + y * (354.9632885 + y)))));
        return a / b + 0.636619772 * (besselJ(value, 1) * Math.log(value) - 1 / value);
      }
      const z = 8 / value;
      const y = z * z;
      const xx = value - 2.356194491;
      const a = 1 + y * (0.000183105 + y * (-0.00003516396496 + y * (0.000002457520174 + y * -0.000000240337019)));
      const b = 0.04687499995 + y * (-0.0002002690873 + y * (0.000008449199096 + y * (-0.00000088228987 + y * 0.000000105787412)));
      return Math.sqrt(0.636619772 / value) * (Math.sin(xx) * a + z * Math.cos(xx) * b);
    };
    if (n === 0) return y0(x);
    if (n === 1) return y1(x);
    let previous = y0(x);
    let current = y1(x);
    for (let order = 1; order < n; order++) {
      const next = (2 * order / x) * current - previous;
      previous = current;
      current = next;
    }
    return current;
  });
  define('BESSELK', (args) => {
    const x = numArg(args, 0) as number;
    const n = Math.trunc(numArg(args, 1) as number);
    if (x <= 0 || n < 0) return ERR.num();
    const eps = 1e-4;
    const nu = n + eps;
    return (Math.PI / 2) * (besselI(x, -nu) - besselI(x, nu)) / Math.sin(nu * Math.PI);
  });

  const cxParse = (v: FormulaValue): { re: number; im: number } | FormulaError => {
    if (typeof v === 'number') return { re: v, im: 0 };
    const s = text(v).replace(/\s/g, '');
    if (!s) return ERR.num();
    if (!/[ij]$/i.test(s)) {
      const r = Number(s);
      return Number.isFinite(r) ? { re: r, im: 0 } : ERR.num();
    }
    const core = s.slice(0, -1);
    const m = /^([+-]?(?:\d+\.?\d*|\.\d+))?([+-])?(\d+\.?\d*|\.\d+)?$/.exec(core);
    if (!m) return ERR.num();
    if (!m[2]) return { re: 0, im: core === '' || core === '+' ? 1 : core === '-' ? -1 : Number(core) };
    const re = Number(m[1] ?? 0);
    const imMag = m[3] === undefined ? 1 : Number(m[3]);
    return { re, im: m[2] === '-' ? -imMag : imMag };
  };
  const cxFmt = (re: number, im: number): string => {
    const r = Math.abs(re) < 1e-12 ? 0 : Number(re.toFixed(12));
    const i = Math.abs(im) < 1e-12 ? 0 : Number(im.toFixed(12));
    if (i === 0) return String(r);
    if (r === 0) return `${i}i`;
    return `${r}${i >= 0 ? '+' : ''}${i}i`;
  };
  const cxDiv = (ar: number, ai: number, br: number, bi: number): { re: number; im: number } | FormulaError => {
    const d = br * br + bi * bi;
    return d === 0 ? ERR.div0() : { re: (ar * br + ai * bi) / d, im: (ai * br - ar * bi) / d };
  };
  define('IMCSC', (args) => {
    const c = cxParse(one(args, 0)); if (isFormulaError(c)) return c;
    const r = cxDiv(1, 0, Math.sin(c.re) * Math.cosh(c.im), Math.cos(c.re) * Math.sinh(c.im));
    return isFormulaError(r) ? r : cxFmt(r.re, r.im);
  });
  define('IMSEC', (args) => {
    const c = cxParse(one(args, 0)); if (isFormulaError(c)) return c;
    const r = cxDiv(1, 0, Math.cos(c.re) * Math.cosh(c.im), -Math.sin(c.re) * Math.sinh(c.im));
    return isFormulaError(r) ? r : cxFmt(r.re, r.im);
  });
  define('IMCOT', (args) => {
    const c = cxParse(one(args, 0)); if (isFormulaError(c)) return c;
    const r = cxDiv(Math.cos(c.re) * Math.cosh(c.im), -Math.sin(c.re) * Math.sinh(c.im), Math.sin(c.re) * Math.cosh(c.im), Math.cos(c.re) * Math.sinh(c.im));
    return isFormulaError(r) ? r : cxFmt(r.re, r.im);
  });
  define('IMCSCH', (args) => {
    const c = cxParse(one(args, 0)); if (isFormulaError(c)) return c;
    const r = cxDiv(1, 0, Math.sinh(c.re) * Math.cos(c.im), Math.cosh(c.re) * Math.sin(c.im));
    return isFormulaError(r) ? r : cxFmt(r.re, r.im);
  });
  define('IMSECH', (args) => {
    const c = cxParse(one(args, 0)); if (isFormulaError(c)) return c;
    const r = cxDiv(1, 0, Math.cosh(c.re) * Math.cos(c.im), Math.sinh(c.re) * Math.sin(c.im));
    return isFormulaError(r) ? r : cxFmt(r.re, r.im);
  });

  /* ---------------- 8. Financial (Bonds / Depreciation / Euro) ---------------- */

  const dayDiff = (a: Date, b: Date) => (b.getTime() - a.getTime()) / 86400000;
  const bondDaysInPeriod = (freq: number, basis: number) => (basis === 2 || basis === 3 ? 365 : 360) / (freq || 2);

  const yearFraction360 = (start: Date, end: Date, basis = 0): number => {
    const actual = dayDiff(start, end);
    if (basis === 2) return actual / 360;
    if (basis === 3) return actual / 365;
    if (basis === 1) return actual / 365;
    return ((end.getUTCFullYear() - start.getUTCFullYear()) * 360
      + (end.getUTCMonth() - start.getUTCMonth()) * 30
      + (end.getUTCDate() - start.getUTCDate())) / 360;
  };

  define('ACCRINT', (args) => {
    const issue = dateArg(one(args, 0));
    const settlement = dateArg(one(args, 2));
    const rate = numArg(args, 3) as number;
    const par = numArg(args, 4, 1000) as number;
    const basis = one(args, 6) === null ? 0 : numArg(args, 6) as number;
    if (isFormulaError(issue)) return issue;
    if (isFormulaError(settlement)) return settlement;
    const fraction = yearFraction360(issue, settlement, basis);
    return fraction < 0 || rate <= 0 || par <= 0 ? ERR.num() : par * rate * fraction;
  });

  define('ACCRINTM', (args) => {
    const issue = dateArg(one(args, 0));
    const settlement = dateArg(one(args, 1));
    const rate = numArg(args, 2) as number;
    const par = numArg(args, 3, 1000) as number;
    const basis = one(args, 4) === null ? 0 : numArg(args, 4) as number;
    if (isFormulaError(issue)) return issue;
    if (isFormulaError(settlement)) return settlement;
    const actualDays = dayDiff(issue, settlement);
    let fraction: number;
    if (basis === 2) fraction = actualDays / 360;
    else if (basis === 3) fraction = actualDays / 365;
    else if (basis === 1) fraction = actualDays / 365;
    else {
      const days360 = (settlement.getUTCFullYear() - issue.getUTCFullYear()) * 360
        + (settlement.getUTCMonth() - issue.getUTCMonth()) * 30
        + (settlement.getUTCDate() - issue.getUTCDate());
      fraction = days360 / 360;
    }
    return fraction < 0 || rate <= 0 || par <= 0 ? ERR.num() : par * rate * fraction;
  });

  define('AMORLINC', (args) => {
    const cost = numArg(args, 0) as number;
    const salvage = numArg(args, 3) as number;
    const period = Math.trunc(numArg(args, 4) as number);
    const rate = numArg(args, 5) as number;
    if (cost <= 0 || rate <= 0 || period < 0) return ERR.num();
    const annual = cost * rate;
    const remaining = Math.max(0, cost - salvage - annual * period);
    return Math.min(annual, remaining);
  });

  define('AMORDEGRC', (args) => {
    const cost = numArg(args, 0) as number;
    const salvage = numArg(args, 3) as number;
    const period = Math.trunc(numArg(args, 4) as number);
    const rate = numArg(args, 5) as number;
    if (cost <= 0 || rate <= 0 || period < 0) return ERR.num();
    const life = 1 / rate;
    const coeff = life >= 6 ? 2.5 : life >= 5 ? 2 : life >= 3 ? 1.5 : 1;
    let book = cost;
    for (let p = 0; p <= period; p++) {
      const dep = Math.min(Math.round(book * rate * coeff), Math.max(0, book - salvage));
      if (p === period) return dep;
      book -= dep;
    }
    return 0;
  });

  const coupDates = (settlement: Date, maturity: Date, freq: number) => {
    const stepMonths = Math.trunc(12 / freq);
    let next = new Date(maturity.getTime());
    let prev = new Date(next.getTime());
    let count = 0;
    while (next > settlement && count < 400) {
      prev = new Date(next.getTime());
      next = new Date(Date.UTC(prev.getUTCFullYear(), prev.getUTCMonth() - stepMonths, prev.getUTCDate()));
      count++;
      if (next <= settlement) break;
    }
    return { pcd: next, ncd: prev, num: count };
  };

  define('COUPNUM', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const f = Math.trunc(numArg(args, 2, 2) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    return s >= m || ![1, 2, 4].includes(f) ? ERR.num() : coupDates(s, m, f).num;
  });
  define('COUPPCD', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const f = Math.trunc(numArg(args, 2, 2) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    return s >= m || ![1, 2, 4].includes(f) ? ERR.num() : toSerial(coupDates(s, m, f).pcd);
  });
  define('COUPNCD', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const f = Math.trunc(numArg(args, 2, 2) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    return s >= m || ![1, 2, 4].includes(f) ? ERR.num() : toSerial(coupDates(s, m, f).ncd);
  });
  define('COUPDAYBS', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const f = Math.trunc(numArg(args, 2, 2) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    return s >= m || ![1, 2, 4].includes(f) ? ERR.num() : Math.round(dayDiff(coupDates(s, m, f).pcd, s));
  });
  define('COUPDAYS', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const f = Math.trunc(numArg(args, 2, 2) as number); const basis = Math.trunc(numArg(args, 3, 0) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    return s >= m || ![1, 2, 4].includes(f) ? ERR.num() : bondDaysInPeriod(f, basis);
  });
  define('COUPDAYSNC', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const f = Math.trunc(numArg(args, 2, 2) as number);
    const basis = one(args, 3) === null ? 0 : numArg(args, 3) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    return s >= m || ![1, 2, 4].includes(f) ? ERR.num() : Math.round(yearFraction360(s, coupDates(s, m, f).ncd, basis) * 360);
  });

  const bondPrice = (n: number, rate: number, yld: number, redemption: number, freq: number, aFraction = 0): number => {
    const c = (100 * rate) / freq;
    const r = yld / freq;
    let pv = redemption / Math.pow(1 + r, n - aFraction);
    for (let k = 1; k <= n; k++) pv += c / Math.pow(1 + r, k - aFraction);
    return pv - c * aFraction;
  };

  define('PRICE', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1));
    const rate = numArg(args, 2) as number; const yld = numArg(args, 3) as number;
    const red = numArg(args, 4, 100) as number; const freq = Math.trunc(numArg(args, 5, 2) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    const cd = coupDates(s, m, freq);
    const e = Math.max(1, dayDiff(cd.pcd, cd.ncd));
    const a = Math.max(0, dayDiff(cd.pcd, s));
    return bondPrice(cd.num, rate, yld, red, freq, a / e);
  });

  define('YIELD', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1));
    const rate = numArg(args, 2) as number; const pr = numArg(args, 3) as number;
    const red = numArg(args, 4, 100) as number; const freq = Math.trunc(numArg(args, 5, 2) as number);
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    const cd = coupDates(s, m, freq);
    const e = Math.max(1, dayDiff(cd.pcd, cd.ncd));
    const a = Math.max(0, dayDiff(cd.pcd, s));
    let lo = -0.5;
    let hi = 2.0;
    for (let i = 0; i < 60; i++) {
      const mid = (lo + hi) / 2;
      if (bondPrice(cd.num, rate, mid, red, freq, a / e) > pr) lo = mid; else hi = mid;
    }
    return (lo + hi) / 2;
  });

  define('PRICEMAT', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const issue = dateArg(one(args, 2));
    const rate = numArg(args, 3) as number; const yld = numArg(args, 4) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m; if (isFormulaError(issue)) return issue;
    const basis = one(args, 5) === null ? 0 : numArg(args, 5) as number;
    const dim = yearFraction360(issue, m, basis); const dsm = yearFraction360(s, m, basis); const a = yearFraction360(issue, s, basis);
    return (100 + dim * rate * 100) / (1 + dsm * yld) - a * rate * 100;
  });

  define('YIELDMAT', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const issue = dateArg(one(args, 2));
    const rate = numArg(args, 3) as number; const pr = numArg(args, 4) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m; if (isFormulaError(issue)) return issue;
    const basis = one(args, 5) === null ? 0 : numArg(args, 5) as number;
    const dim = yearFraction360(issue, m, basis); const dsm = yearFraction360(s, m, basis); const a = yearFraction360(issue, s, basis);
    return (((100 + dim * rate * 100) / (pr + a * rate * 100)) - 1) / dsm;
  });

  const oddfPrice = (
    s: Date, m: Date, issue: Date, first: Date,
    rate: number, yld: number, red: number, freq: number, basis: number,
  ): number => {
    const cd = coupDates(s, m, freq);
    const E = yearFraction360(cd.pcd, cd.ncd, basis) * 360;
    if (!(E > 0)) return Number.NaN;
    const DSC = yearFraction360(s, cd.ncd, basis) * 360;
    const A = yearFraction360(issue, s, basis) * 360;
    const DFC = yearFraction360(issue, first, basis) * 360;
    const N = cd.num;
    const c = (100 * rate) / freq;
    const discount = 1 + yld / freq;
    let price = red / Math.pow(discount, N - 1 + DSC / E);
    price += (c * DFC / E) / Math.pow(discount, DSC / E);
    for (let k = 2; k <= N; k += 1) price += c / Math.pow(discount, k - 1 + DSC / E);
    price -= (c * A) / E;
    return price;
  };
  define('ODDFPRICE', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1));
    const issue = dateArg(one(args, 2)); const first = dateArg(one(args, 3));
    const rate = numArg(args, 4) as number; const yld = numArg(args, 5) as number;
    const red = numArg(args, 6, 100) as number; const freq = Math.trunc(numArg(args, 7, 2) as number);
    const basis = one(args, 8) === null ? 0 : numArg(args, 8) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    if (isFormulaError(issue)) return issue; if (isFormulaError(first)) return first;
    if (!(m > first && first > s && s > issue)) return ERR.num();
    const price = oddfPrice(s, m, issue, first, rate, yld, red, freq, basis);
    return Number.isFinite(price) ? price : ERR.num();
  });
  define('ODDFYIELD', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1));
    const issue = dateArg(one(args, 2)); const first = dateArg(one(args, 3));
    const rate = numArg(args, 4) as number; const pr = numArg(args, 5) as number;
    const red = numArg(args, 6, 100) as number; const freq = Math.trunc(numArg(args, 7, 2) as number);
    const basis = one(args, 8) === null ? 0 : numArg(args, 8) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m;
    if (isFormulaError(issue)) return issue; if (isFormulaError(first)) return first;
    if (!(m > first && first > s && s > issue) || pr <= 0) return ERR.num();
    let lo = -0.99; let hi = 2;
    for (let i = 0; i < 100; i += 1) {
      const mid = (lo + hi) / 2;
      if (oddfPrice(s, m, issue, first, rate, mid, red, freq, basis) > pr) lo = mid; else hi = mid;
    }
    return (lo + hi) / 2;
  });
  define('ODDLPRICE', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const last = dateArg(one(args, 2));
    const rate = numArg(args, 3) as number; const yld = numArg(args, 4) as number;
    const red = numArg(args, 5, 100) as number; const freq = Math.trunc(numArg(args, 6, 2) as number);
    const basis = one(args, 7) === null ? 0 : numArg(args, 7) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m; if (isFormulaError(last)) return last;
    const dci = yearFraction360(last, m, basis) * freq;
    const dsci = yearFraction360(s, m, basis) * freq;
    const ai = yearFraction360(last, s, basis) * freq;
    return (red + dci * 100 * rate / freq) / (dsci * yld / freq + 1) - ai * 100 * rate / freq;
  });
  define('ODDLYIELD', (args) => {
    const s = dateArg(one(args, 0)); const m = dateArg(one(args, 1)); const last = dateArg(one(args, 2));
    const rate = numArg(args, 3) as number; const pr = numArg(args, 4) as number;
    const red = numArg(args, 5, 100) as number; const freq = Math.trunc(numArg(args, 6, 2) as number);
    const basis = one(args, 7) === null ? 0 : numArg(args, 7) as number;
    if (isFormulaError(s)) return s; if (isFormulaError(m)) return m; if (isFormulaError(last)) return last;
    const dci = yearFraction360(last, m, basis) * freq;
    const dsci = yearFraction360(s, m, basis) * freq;
    const ai = yearFraction360(last, s, basis) * freq;
    return (((red + dci * 100 * rate / freq) / (pr + ai * 100 * rate / freq)) - 1) * freq / dsci;
  });

  const EURO_RATES: Record<string, number> = {
    EUR: 1, ATS: 13.7603, BEF: 40.3399, DEM: 1.95583, ESP: 166.386, FIM: 5.94573,
    FRF: 6.55957, GRD: 340.75, IEP: 0.787564, ITL: 1936.27, LUF: 40.3399,
    NLG: 2.20371, PTE: 200.482, CYP: 0.585274, EEK: 15.6466, LVL: 0.702804,
    LTL: 3.4528, MTL: 0.4293, SIT: 239.64, SKK: 30.126, HRK: 7.5345,
  };
  define('EUROCONVERT', (args) => {
    const val = numArg(args, 0) as number;
    const src = strArg(args, 1).toUpperCase();
    const dst = strArg(args, 2).toUpperCase();
    const r1 = EURO_RATES[src];
    const r2 = EURO_RATES[dst];
    return !r1 || !r2 ? ERR.value() : (val / r1) * r2;
  });
}
