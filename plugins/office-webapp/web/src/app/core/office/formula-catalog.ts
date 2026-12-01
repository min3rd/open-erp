import { catalogueNames } from './formula';

export type FormulaCategory =
  | 'all'
  | 'math'
  | 'lookup'
  | 'text'
  | 'logical'
  | 'date'
  | 'statistical'
  | 'financial'
  | 'database'
  | 'engineering'
  | 'information';

export interface FormulaCatalogEntry {
  name: string;
  category: Exclude<FormulaCategory, 'all'>;
  signature: string;
  params: string[];
}

const KNOWN_SIGNATURES: Record<string, { category: Exclude<FormulaCategory, 'all'>; params: string[] }> = {
  SUM: { category: 'math', params: ['number1', '[number2]', '...'] },
  AVERAGE: { category: 'statistical', params: ['number1', '[number2]', '...'] },
  MIN: { category: 'statistical', params: ['number1', '[number2]', '...'] },
  MAX: { category: 'statistical', params: ['number1', '[number2]', '...'] },
  MEDIAN: { category: 'statistical', params: ['number1', '[number2]', '...'] },
  COUNT: { category: 'statistical', params: ['value1', '[value2]', '...'] },
  COUNTA: { category: 'statistical', params: ['value1', '[value2]', '...'] },
  COUNTBLANK: { category: 'statistical', params: ['range'] },
  PRODUCT: { category: 'math', params: ['number1', '[number2]', '...'] },
  SUMIF: { category: 'math', params: ['range', 'criteria', '[sum_range]'] },
  SUMIFS: { category: 'math', params: ['sum_range', 'criteria_range1', 'criteria1', '...'] },
  COUNTIF: { category: 'statistical', params: ['range', 'criteria'] },
  COUNTIFS: { category: 'statistical', params: ['criteria_range1', 'criteria1', '...'] },
  AVERAGEIF: { category: 'statistical', params: ['range', 'criteria', '[average_range]'] },
  AVERAGEIFS: { category: 'statistical', params: ['average_range', 'criteria_range1', 'criteria1', '...'] },
  MAXIFS: { category: 'statistical', params: ['max_range', 'criteria_range1', 'criteria1', '...'] },
  MINIFS: { category: 'statistical', params: ['min_range', 'criteria_range1', 'criteria1', '...'] },
  SUMPRODUCT: { category: 'math', params: ['array1', '[array2]', '...'] },
  ROUND: { category: 'math', params: ['number', 'num_digits'] },
  ROUNDUP: { category: 'math', params: ['number', 'num_digits'] },
  ROUNDDOWN: { category: 'math', params: ['number', 'num_digits'] },
  ABS: { category: 'math', params: ['number'] },
  INT: { category: 'math', params: ['number'] },
  MOD: { category: 'math', params: ['number', 'divisor'] },
  POWER: { category: 'math', params: ['number', 'power'] },
  SQRT: { category: 'math', params: ['number'] },
  SEQUENCE: { category: 'math', params: ['rows', '[columns]', '[start]', '[step]'] },
  RANDARRAY: { category: 'math', params: ['[rows]', '[columns]', '[min]', '[max]', '[whole_number]'] },
  RANDBETWEEN: { category: 'math', params: ['bottom', 'top'] },
  MMULT: { category: 'math', params: ['array1', 'array2'] },
  MINVERSE: { category: 'math', params: ['array'] },
  MUNIT: { category: 'math', params: ['dimension'] },
  PERCENTOF: { category: 'math', params: ['data_subset', 'data_all'] },
  IF: { category: 'logical', params: ['logical_test', '[value_if_true]', '[value_if_false]'] },
  IFS: { category: 'logical', params: ['logical_test1', 'value_if_true1', '...'] },
  IFERROR: { category: 'logical', params: ['value', 'value_if_error'] },
  IFNA: { category: 'logical', params: ['value', 'value_if_na'] },
  SWITCH: { category: 'logical', params: ['expression', 'value1', 'result1', '...'] },
  AND: { category: 'logical', params: ['logical1', '[logical2]', '...'] },
  OR: { category: 'logical', params: ['logical1', '[logical2]', '...'] },
  XOR: { category: 'logical', params: ['logical1', '[logical2]', '...'] },
  NOT: { category: 'logical', params: ['logical'] },
  LET: { category: 'logical', params: ['name1', 'name_value1', 'calculation_or_name2', '...'] },
  LAMBDA: { category: 'logical', params: ['parameter_or_calculation', '...'] },
  MAP: { category: 'logical', params: ['array1', '[array2]', 'lambda'] },
  REDUCE: { category: 'logical', params: ['[initial_value]', 'array', 'lambda'] },
  SCAN: { category: 'logical', params: ['[initial_value]', 'array', 'lambda'] },
  BYROW: { category: 'logical', params: ['array', 'lambda'] },
  BYCOL: { category: 'logical', params: ['array', 'lambda'] },
  MAKEARRAY: { category: 'logical', params: ['rows', 'columns', 'lambda'] },
  VLOOKUP: { category: 'lookup', params: ['lookup_value', 'table_array', 'col_index_num', '[range_lookup]'] },
  HLOOKUP: { category: 'lookup', params: ['lookup_value', 'table_array', 'row_index_num', '[range_lookup]'] },
  XLOOKUP: { category: 'lookup', params: ['lookup_value', 'lookup_array', 'return_array', '[if_not_found]'] },
  XMATCH: { category: 'lookup', params: ['lookup_value', 'lookup_array'] },
  INDEX: { category: 'lookup', params: ['array', 'row_num', '[column_num]'] },
  MATCH: { category: 'lookup', params: ['lookup_value', 'lookup_array'] },
  CHOOSE: { category: 'lookup', params: ['index_num', 'value1', '[value2]', '...'] },
  LOOKUP: { category: 'lookup', params: ['lookup_value', 'lookup_vector', '[result_vector]'] },
  FILTER: { category: 'lookup', params: ['array', 'include', '[if_empty]'] },
  SORT: { category: 'lookup', params: ['array', '[sort_index]', '[sort_order]', '[by_col]'] },
  SORTBY: { category: 'lookup', params: ['array', 'by_array1', '[sort_order1]', '...'] },
  UNIQUE: { category: 'lookup', params: ['array', '[by_col]', '[exactly_once]'] },
  TRANSPOSE: { category: 'lookup', params: ['array'] },
  HSTACK: { category: 'lookup', params: ['array1', '[array2]', '...'] },
  VSTACK: { category: 'lookup', params: ['array1', '[array2]', '...'] },
  TAKE: { category: 'lookup', params: ['array', 'rows', '[columns]'] },
  DROP: { category: 'lookup', params: ['array', 'rows', '[columns]'] },
  EXPAND: { category: 'lookup', params: ['array', 'rows', '[columns]', '[pad_with]'] },
  CHOOSECOLS: { category: 'lookup', params: ['array', 'col_num1', '[col_num2]', '...'] },
  CHOOSEROWS: { category: 'lookup', params: ['array', 'row_num1', '[row_num2]', '...'] },
  TOCOL: { category: 'lookup', params: ['array', '[ignore]', '[scan_by_column]'] },
  TOROW: { category: 'lookup', params: ['array', '[ignore]', '[scan_by_column]'] },
  WRAPROWS: { category: 'lookup', params: ['vector', 'wrap_count', '[pad_with]'] },
  WRAPCOLS: { category: 'lookup', params: ['vector', 'wrap_count', '[pad_with]'] },
  TRIMRANGE: { category: 'lookup', params: ['range'] },
  GROUPBY: { category: 'lookup', params: ['row_fields', 'values', 'function'] },
  PIVOTBY: { category: 'lookup', params: ['row_fields', 'col_fields', 'values', 'function'] },
  INDIRECT: { category: 'lookup', params: ['ref_text'] },
  OFFSET: { category: 'lookup', params: ['reference', 'rows', 'cols', '[height]', '[width]'] },
  FORMULATEXT: { category: 'lookup', params: ['reference'] },
  ROW: { category: 'lookup', params: ['[reference]'] },
  COLUMN: { category: 'lookup', params: ['[reference]'] },
  ROWS: { category: 'lookup', params: ['array'] },
  COLUMNS: { category: 'lookup', params: ['array'] },
  CONCAT: { category: 'text', params: ['text1', '[text2]', '...'] },
  CONCATENATE: { category: 'text', params: ['text1', '[text2]', '...'] },
  TEXTJOIN: { category: 'text', params: ['delimiter', 'ignore_empty', 'text1', '...'] },
  TEXTSPLIT: { category: 'text', params: ['text', '[col_delimiter]', '[row_delimiter]', '[ignore_empty]', '[match_mode]', '[pad_with]'] },
  TEXTBEFORE: { category: 'text', params: ['text', 'delimiter'] },
  TEXTAFTER: { category: 'text', params: ['text', 'delimiter'] },
  REGEXTEST: { category: 'text', params: ['text', 'pattern', '[case_sensitivity]'] },
  REGEXEXTRACT: { category: 'text', params: ['text', 'pattern', '[return_mode]', '[case_sensitivity]'] },
  REGEXREPLACE: { category: 'text', params: ['text', 'pattern', 'replacement', '[occurrence]', '[case_sensitivity]'] },
  LEFT: { category: 'text', params: ['text', '[num_chars]'] },
  RIGHT: { category: 'text', params: ['text', '[num_chars]'] },
  MID: { category: 'text', params: ['text', 'start_num', 'num_chars'] },
  LEN: { category: 'text', params: ['text'] },
  TRIM: { category: 'text', params: ['text'] },
  UPPER: { category: 'text', params: ['text'] },
  LOWER: { category: 'text', params: ['text'] },
  PROPER: { category: 'text', params: ['text'] },
  SUBSTITUTE: { category: 'text', params: ['text', 'old_text', 'new_text'] },
  REPLACE: { category: 'text', params: ['old_text', 'start_num', 'num_chars', 'new_text'] },
  FIND: { category: 'text', params: ['find_text', 'within_text'] },
  SEARCH: { category: 'text', params: ['find_text', 'within_text'] },
  TEXT: { category: 'text', params: ['value', 'format_text'] },
  VALUE: { category: 'text', params: ['text'] },
  TODAY: { category: 'date', params: [] },
  NOW: { category: 'date', params: [] },
  DATE: { category: 'date', params: ['year', 'month', 'day'] },
  TIME: { category: 'date', params: ['hour', 'minute', 'second'] },
  YEAR: { category: 'date', params: ['serial_number'] },
  MONTH: { category: 'date', params: ['serial_number'] },
  DAY: { category: 'date', params: ['serial_number'] },
  DAYS: { category: 'date', params: ['end_date', 'start_date'] },
  DATEDIF: { category: 'date', params: ['start_date', 'end_date', 'unit'] },
  EDATE: { category: 'date', params: ['start_date', 'months'] },
  EOMONTH: { category: 'date', params: ['start_date', 'months'] },
  WORKDAY: { category: 'date', params: ['start_date', 'days', '[holidays]'] },
  NETWORKDAYS: { category: 'date', params: ['start_date', 'end_date', '[holidays]'] },
  PMT: { category: 'financial', params: ['rate', 'nper', 'pv', '[fv]'] },
  PV: { category: 'financial', params: ['rate', 'nper', 'pmt', '[fv]'] },
  FV: { category: 'financial', params: ['rate', 'nper', 'pmt', '[pv]', '[type]'] },
  NPV: { category: 'financial', params: ['rate', 'value1', '[value2]', '...'] },
  IRR: { category: 'financial', params: ['values', '[guess]'] },
  XIRR: { category: 'financial', params: ['values', 'dates'] },
  XNPV: { category: 'financial', params: ['rate', 'values', 'dates'] },
  RATE: { category: 'financial', params: ['nper', 'pmt', 'pv', '[fv]', '[guess]'] },
  SLN: { category: 'financial', params: ['cost', 'salvage', 'life'] },
  DSUM: { category: 'database', params: ['database', 'field', 'criteria'] },
  DAVERAGE: { category: 'database', params: ['database', 'field', 'criteria'] },
  DCOUNT: { category: 'database', params: ['database', 'field', 'criteria'] },
  DCOUNTA: { category: 'database', params: ['database', 'field', 'criteria'] },
  DGET: { category: 'database', params: ['database', 'field', 'criteria'] },
  ISBLANK: { category: 'information', params: ['value'] },
  ISERROR: { category: 'information', params: ['value'] },
  ISNUMBER: { category: 'information', params: ['value'] },
  ISTEXT: { category: 'information', params: ['value'] },
  ISNONTEXT: { category: 'information', params: ['value'] },
  ISFORMULA: { category: 'information', params: ['reference'] },
  ISREF: { category: 'information', params: ['value'] },
  ISOMITTED: { category: 'information', params: ['argument'] },
  CELL: { category: 'information', params: ['info_type', '[reference]'] },
};

function inferCategory(name: string): Exclude<FormulaCategory, 'all'> {
  const known = KNOWN_SIGNATURES[name];
  if (known) return known.category;
  if (/^D(SUM|AVERAGE|COUNT|COUNTA|MAX|MIN|PRODUCT|STDEV|VAR|GET)/.test(name)) return 'database';
  if (/^(IM|BESSEL|BIT|DEC2|BIN2|OCT2|HEX2|CONVERT|DELTA|GESTEP|COMPLEX|ERF)/.test(name)) return 'engineering';
  if (/^(ACCR|AMOR|COUP|CUM|DB|DDB|DISC|DOLLAR|DURATION|EFFECT|EURO|FV|INTRATE|IPMT|IRR|ISPMT|MDURATION|MIRR|NOMINAL|NPER|NPV|ODDF|ODDL|PDURATION|PMT|PPMT|PRICE|PV|RATE|RECEIVED|RRI|SLN|SYD|TBILL|VDB|XIRR|XNPV|YIELD)/.test(name)) return 'financial';
  if (/^(DATE|TIME|YEAR|MONTH|DAY|HOUR|MINUTE|SECOND|WEEK|ISO|NOW|TODAY|WORKDAY|NETWORKDAYS|EDATE|EOMONTH)/.test(name)) return 'date';
  if (/^(IS|NA|TYPE|ERROR\.TYPE|SHEET|SHEETS)/.test(name)) return 'information';
  if (/^(AND|OR|XOR|NOT|TRUE|FALSE|IF|SWITCH|LET|LAMBDA|MAP|REDUCE|SCAN|BYROW|BYCOL|MAKEARRAY)/.test(name)) return 'logical';
  if (/^(VLOOKUP|HLOOKUP|XLOOKUP|LOOKUP|MATCH|XMATCH|INDEX|CHOOSE|OFFSET|INDIRECT|ROW|COLUMN|FILTER|SORT|UNIQUE|TRANSPOSE|TAKE|DROP|EXPAND|HSTACK|VSTACK|TOCOL|TOROW|WRAP|GROUPBY|PIVOTBY|TRIMRANGE|AREAS|FORMULATEXT)/.test(name)) return 'lookup';
  if (/^(TEXT|LEFT|RIGHT|MID|LEN|LOWER|UPPER|PROPER|TRIM|REPT|EXACT|FIND|SEARCH|SUBSTITUTE|REPLACE|CONCAT|CHAR|CODE|UNICHAR|UNICODE|CLEAN|FIXED|BAHT|DBCS|REGEX|VALUE|ARRAYTOTEXT|VALUETOTEXT|NUMBERVALUE)/.test(name)) return 'text';
  if (/^(NORM|BINOM|POISSON|EXPON|BETA|GAMMA|CHISQ|CHI|T\.|F\.|Z\.|ZTEST|TTEST|FTEST|STDEV|VAR|CORREL|PEARSON|SLOPE|INTERCEPT|RSQ|FORECAST|TREND|GROWTH|LINEST|LOGEST|MODE|MEDIAN|PERCENTILE|QUARTILE|RANK|LARGE|SMALL|AVEDEV|DEVSQ|GEOMEAN|HARMEAN|SKEW|KURT|TRIMMEAN|GAUSS|PHI|CONFIDENCE|CRITBINOM|NEGBINOM|HYPGEOM|WEIBULL|FREQUENCY|FISHER|STANDARDIZE|PROB|PERMUTIONA)/.test(name)) return 'statistical';
  return 'math';
}

let cachedCatalog: FormulaCatalogEntry[] | null = null;

export function getFormulaCatalog(): FormulaCatalogEntry[] {
  if (cachedCatalog) return cachedCatalog;
  cachedCatalog = catalogueNames().map((name) => {
    const known = KNOWN_SIGNATURES[name];
    const params = known ? known.params : ['value', '...'];
    return {
      name,
      category: inferCategory(name),
      signature: `${name}(${params.join(', ')})`,
      params,
    };
  });
  return cachedCatalog;
}

export function searchFormulaCatalog(query: string, category: FormulaCategory = 'all'): FormulaCatalogEntry[] {
  const q = query.trim().toUpperCase();
  return getFormulaCatalog().filter((entry) => {
    if (category !== 'all' && entry.category !== category) return false;
    if (!q) return true;
    return entry.name.includes(q) || entry.signature.toUpperCase().includes(q);
  });
}

export function parseActiveCallAtCursor(
  formula: string,
  cursorPos: number,
): { name: string; paramIndex: number; prefix: string; tokenStart: number; tokenEnd: number } | null {
  if (!formula.startsWith('=')) return null;
  const before = formula.slice(0, Math.max(0, cursorPos));
  const after = formula.slice(Math.max(0, cursorPos));

  // Detect active identifier prefix being typed (e.g. `=SU` or `=SUM(A1, AV`)
  const prefixMatch = /([A-Za-z_][A-Za-z0-9_.]*)$/.exec(before);
  const afterMatch = /^[A-Za-z0-9_.]*/.exec(after);
  const prefix = prefixMatch ? prefixMatch[1].toUpperCase() : '';
  const tokenStart = prefixMatch ? before.length - prefixMatch[1].length : cursorPos;
  const tokenEnd = cursorPos + (afterMatch ? afterMatch[0].length : 0);

  // Walk backwards from cursor to find enclosing open `(` ignoring quoted strings & nested pairs
  const stack: Array<{ paramIndex: number; lparenAt: number }> = [];
  let inStr = false;
  for (let i = 1; i < before.length; i++) {
    const ch = before[i];
    if (ch === '"') {
      if (inStr && before[i + 1] === '"') { i++; continue; }
      inStr = !inStr;
      continue;
    }
    if (inStr) continue;
    if (ch === '(') {
      stack.push({ paramIndex: 0, lparenAt: i });
    } else if (ch === ')') {
      stack.pop();
    } else if ((ch === ',' || ch === ';') && stack.length > 0) {
      stack[stack.length - 1].paramIndex++;
    }
  }
  const top = stack[stack.length - 1];
  if (!top) {
    return prefix ? { name: '', paramIndex: -1, prefix, tokenStart, tokenEnd } : null;
  }
  const head = before.slice(0, top.lparenAt);
  const fnMatch = /([A-Za-z_][A-Za-z0-9_.]*)\s*$/.exec(head);
  return {
    name: fnMatch ? fnMatch[1].toUpperCase() : '',
    paramIndex: top.paramIndex,
    prefix,
    tokenStart,
    tokenEnd,
  };
}

export function findFormulaAutocomplete(
  formula: string,
  cursorPos: number,
  definedNames: string[] = [],
): Array<{ name: string; signature: string; kind: 'func' | 'name' }> {
  if (!formula.startsWith('=')) return [];
  const before = formula.slice(0, Math.max(0, cursorPos));
  // Ensure cursor is not inside a string literal
  let inStr = false;
  for (let i = 1; i < before.length; i++) {
    if (before[i] === '"') {
      if (inStr && before[i + 1] === '"') { i++; continue; }
      inStr = !inStr;
    }
  }
  if (inStr) return [];
  const m = /(?:^|[=+\-*/^&<>%(\[,;{:\s])([A-Za-z_][A-Za-z0-9_.]*)$/.exec(before);
  if (!m) return [];
  const prefix = m[1].toUpperCase();
  if (!prefix) return [];

  const funcs = getFormulaCatalog()
    .filter((f) => f.name.startsWith(prefix))
    .slice(0, 12)
    .map((f) => ({ name: f.name, signature: f.signature, kind: 'func' as const }));

  const names = definedNames
    .filter((n) => n.toUpperCase().startsWith(prefix))
    .slice(0, 6)
    .map((n) => ({ name: n, signature: n, kind: 'name' as const }));

  return [...names, ...funcs].slice(0, 12);
}
