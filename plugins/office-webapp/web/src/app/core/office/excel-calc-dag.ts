import { extractFormulaReferences } from './formula';
import type { ExcelSheet } from './types';

export interface CalcDag {
  /** Cell → formula cells that directly reference it. */
  dependents: Map<string, Set<string>>;
  /** Formula cell → cells it references. */
  precedents: Map<string, Set<string>>;
  formulas: Map<string, string>;
}

const RANGE_EXPAND_LIMIT = 4000;

/** Builds a dependency DAG for one sheet, expanding ranges into individual cell refs. */
export function buildCalcDag(sheet: ExcelSheet): CalcDag {
  const dependents = new Map<string, Set<string>>();
  const precedents = new Map<string, Set<string>>();
  const formulas = new Map<string, string>();
  for (const cell of sheet.cells.values()) {
    if (!cell.formula) continue;
    formulas.set(cell.ref, cell.formula);
    const refs = new Set<string>();
    for (const span of extractFormulaReferences(cell.formula)) {
      if (span.sheet && span.sheet !== sheet.name) continue;
      const cells = expandSpan(span.startRow, span.startCol, span.endRow, span.endCol);
      for (const ref of cells) {
        refs.add(ref);
        let set = dependents.get(ref);
        if (!set) { set = new Set(); dependents.set(ref, set); }
        set.add(cell.ref);
      }
    }
    precedents.set(cell.ref, refs);
  }
  return { dependents, precedents, formulas };
}

/** Transitive closure of formula cells affected by the changed refs (including the changed formulas). */
export function dirtyFormulaCells(dag: CalcDag, changed: string[]): string[] {
  const seen = new Set<string>();
  const queue: string[] = [];
  for (const ref of changed) {
    if (dag.formulas.has(ref) && !seen.has(ref)) { seen.add(ref); queue.push(ref); }
    for (const dependent of dag.dependents.get(ref) ?? []) {
      if (!seen.has(dependent)) { seen.add(dependent); queue.push(dependent); }
    }
  }
  while (queue.length) {
    const ref = queue.shift() as string;
    for (const dependent of dag.dependents.get(ref) ?? []) {
      if (!seen.has(dependent)) { seen.add(dependent); queue.push(dependent); }
    }
  }
  return [...seen].sort(cellOrder);
}

/** Deterministic evaluation order (Kahn topological sort) restricted to the dirty subset. */
export function calculationOrder(dag: CalcDag, dirty: string[]): string[] {
  const subset = new Set(dirty);
  const indegree = new Map<string, number>();
  for (const ref of dirty) {
    let count = 0;
    for (const precedent of dag.precedents.get(ref) ?? []) if (subset.has(precedent)) count += 1;
    indegree.set(ref, count);
  }
  const ready = dirty.filter((ref) => (indegree.get(ref) ?? 0) === 0).sort(cellOrder);
  const order: string[] = [];
  while (ready.length) {
    const ref = ready.shift() as string;
    order.push(ref);
    for (const dependent of dag.dependents.get(ref) ?? []) {
      if (!subset.has(dependent)) continue;
      const next = (indegree.get(dependent) ?? 0) - 1;
      indegree.set(dependent, next);
      if (next === 0) {
        ready.push(dependent);
        ready.sort(cellOrder);
      }
    }
  }
  // Cyclic references fall back to stable cell order rather than dropping cells.
  for (const ref of dirty) if (!order.includes(ref)) order.push(ref);
  return order;
}

function expandSpan(r1: number, c1: number, r2: number, c2: number): string[] {
  const refs: string[] = [];
  for (let row = Math.min(r1, r2); row <= Math.max(r1, r2); row++) {
    for (let col = Math.min(c1, c2); col <= Math.max(c1, c2); col++) {
      refs.push(`${columnLetters(col)}${row}`);
      if (refs.length >= RANGE_EXPAND_LIMIT) return refs;
    }
  }
  return refs;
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

function cellOrder(a: string, b: string): number {
  const parse = (ref: string): [number, number] => {
    const match = /^([A-Z]+)(\d+)$/i.exec(ref);
    if (!match) return [0, 0];
    let col = 0;
    for (const char of match[1].toUpperCase()) col = col * 26 + char.charCodeAt(0) - 64;
    return [Number(match[2]), col];
  };
  const [ar, ac] = parse(a);
  const [br, bc] = parse(b);
  return ar - br || ac - bc;
}
