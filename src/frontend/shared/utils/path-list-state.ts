import { Injectable, inject } from '@angular/core';
import { ActivatedRoute, ParamMap, Params, Router } from '@angular/router';
import { combineLatest } from 'rxjs';
import { skip } from 'rxjs/operators';
import { ModuleNavigationService } from './module-navigation.service';

/**
 * Legacy six-segment list state (encoding `path`). Kept unchanged so the ten
 * Web screens that already encode state in the URL keep their bookmarks.
 */
export interface PathListState {
  filter: string;
  sort: string;
  pageSize: number;
  page: number;
  id: string | null;
  mode: string;
}

export const PATH_LIST_DEFAULTS: PathListState = {
  filter: 'all',
  sort: '-',
  pageSize: 100,
  page: 1,
  id: null,
  mode: 'list',
};

export const PATH_LIST_EMPTY_ID = '-';

/** How list state is serialized into the browser URL. */
export type ListStateEncoding = 'path' | 'query';

/** Browser history strategy for a discrete list action. */
export type ListStateHistory = 'push' | 'replace';

/**
 * One list-state contract shared by Web, Mobile and plugins.
 *
 * - `path` encoding keeps the six legacy segments and mirrors only the
 *   extended fields (`q`, `tab`, `drawer`, `step`, `cols`, `colOrder`) in the
 *   query string.
 * - `query` encoding keeps every field in the query string and is the default
 *   for Mobile and new plugin screens.
 */
export interface ListState extends PathListState {
  /** Search keyword; trimmed, empty = no keyword. */
  q: string;
  /** Active tab key, route-addressable. */
  tab: string | null;
  /** Open drawer key; stacked drawers use `<parent>.<child>`. */
  drawer: string | null;
  /** Stepper step (1..20). */
  step: number | null;
  /** Visible columns; `null` = screen default (localStorage mirror optional). */
  columns: string[] | null;
  /** Column order; `null` = screen default. */
  columnOrder: string[] | null;
}

export const LIST_STATE_DEFAULTS: ListState = {
  ...PATH_LIST_DEFAULTS,
  q: '',
  tab: null,
  drawer: null,
  step: null,
  columns: null,
  columnOrder: null,
};

export interface ListStateOptions {
  /** Defaults to `path` so the ten existing Web screens keep their URL shape. */
  encoding?: ListStateEncoding;
  /**
   * History strategy for `set()`. Discrete actions default to `push`; search
   * debounce and column preference changes default to `replace`.
   */
  history?: ListStateHistory;
  /** Safe per-screen defaults (never required). */
  defaults?: Partial<ListState>;
  /** Stable screen id (for future localStorage-backed column preferences). */
  screenId?: string;
}

const FILTER_PATTERN = /^[a-zA-Z0-9_-]{1,64}$/;
// Sort tokens are either the legacy `-` default, a bare field name, or the
// `<field>-<asc|desc>` encoding used by table headers (e.g. `name-asc`).
// Hyphens are therefore valid inside the token, not only as a leading minus.
const SORT_PATTERN = /^-?[a-zA-Z0-9_.-]{1,64}$/;
const ID_PATTERN = /^[a-zA-Z0-9_-]{1,64}$/;
const MODE_PATTERN = /^[a-zA-Z0-9_-]{1,64}$/;
const TAB_PATTERN = /^[a-z0-9_-]{1,32}$/;
const DRAWER_PATTERN = /^[a-z0-9_.-]{1,64}$/;
const COLUMN_PATTERN = /^[a-z0-9_]{1,32}$/;
const QUERY_MAX_LENGTH = 120;
const STEP_MIN = 1;
const STEP_MAX = 20;
const PAGE_SIZE_MIN = 1;
const PAGE_SIZE_MAX = 200;

const PATH_QUERY_KEYS = ['q', 'tab', 'drawer', 'step', 'cols', 'colOrder'] as const;
const QUERY_ENCODING_KEYS = [
  'filter', 'sort', 'pageSize', 'page', 'id', 'mode', 'q', 'tab', 'drawer', 'step', 'cols', 'colOrder',
] as const;

type ParamSource = Params | ParamMap | null | undefined;

function toRecord(source: ParamSource): Record<string, unknown> {
  if (!source) {
    return {};
  }
  if (typeof (source as ParamMap).get === 'function' && Array.isArray((source as ParamMap).keys)) {
    const map = source as ParamMap;
    const record: Record<string, unknown> = {};
    for (const key of map.keys) {
      record[key] = map.get(key);
    }
    return record;
  }
  return source as Record<string, unknown>;
}

function readString(value: unknown): string | null {
  if (typeof value === 'string') {
    return value;
  }
  if (typeof value === 'number' || typeof value === 'boolean') {
    return String(value);
  }
  if (Array.isArray(value)) {
    return readString(value[0]);
  }
  return null;
}

function readInt(value: unknown): number | null {
  const text = readString(value);
  if (text === null || text.trim() === '') {
    return null;
  }
  const parsed = Number(text);
  return Number.isFinite(parsed) && Number.isInteger(parsed) ? parsed : null;
}

function readToken(value: unknown, pattern: RegExp, fallback: string): string {
  const text = readString(value)?.trim();
  return text && pattern.test(text) ? text : fallback;
}

function readNullableToken(value: unknown, pattern: RegExp): string | null {
  const text = readString(value)?.trim();
  return text && pattern.test(text) ? text : null;
}

function readCsv(value: unknown): string[] | null {
  const text = readString(value)?.trim();
  if (!text) {
    return null;
  }
  const items = text
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
  const valid = items.filter((item) => COLUMN_PATTERN.test(item));
  if (!valid.length) {
    return null;
  }
  return [...new Set(valid)].slice(0, 64);
}

function readPageSize(value: unknown, fallback: number): number {
  const parsed = readInt(value);
  if (parsed === null || parsed < PAGE_SIZE_MIN || parsed > PAGE_SIZE_MAX) {
    return fallback;
  }
  return parsed;
}

function readPage(value: unknown, fallback: number): number {
  const parsed = readInt(value);
  if (parsed === null || parsed < 1) {
    return fallback;
  }
  return parsed;
}

function readStep(value: unknown): number | null {
  const parsed = readInt(value);
  if (parsed === null || parsed < STEP_MIN || parsed > STEP_MAX) {
    return null;
  }
  return parsed;
}

function readId(value: unknown): string | null {
  const text = readString(value)?.trim();
  if (!text || text === PATH_LIST_EMPTY_ID) {
    return null;
  }
  return ID_PATTERN.test(text) ? text : null;
}

/**
 * Parses legacy six-segment list state. Kept public for compatibility; new
 * code should use `parseListState`.
 */
export function parsePathListState(params: Params): PathListState {
  const page = Number(params['page']);
  const pageSize = Number(params['pageSize']);
  const id = params['id'];
  return {
    filter: params['filter'] ?? PATH_LIST_DEFAULTS.filter,
    sort: params['sort'] ?? PATH_LIST_DEFAULTS.sort,
    pageSize: Number.isFinite(pageSize) && pageSize > 0 ? pageSize : PATH_LIST_DEFAULTS.pageSize,
    page: Number.isFinite(page) && page >= 1 ? page : PATH_LIST_DEFAULTS.page,
    id: id && id !== PATH_LIST_EMPTY_ID ? id : null,
    mode: params['mode'] ?? PATH_LIST_DEFAULTS.mode,
  };
}

/**
 * Normalizes both encodings into one model. Never throws and never logs:
 * invalid values fall back to safe defaults so a hand-edited URL cannot break
 * the screen.
 */
export function parseListState(
  params: ParamSource,
  query: ParamSource,
  options: ListStateOptions = {},
): ListState {
  const encoding = options.encoding ?? 'path';
  const defaults: ListState = { ...LIST_STATE_DEFAULTS, ...(options.defaults ?? {}) };
  const route = toRecord(params);
  const search = toRecord(query);
  const primary = encoding === 'query' ? search : route;
  const fallback = encoding === 'query' ? route : search;

  const pick = (key: string): unknown => primary[key] ?? fallback[key];

  const filter = readToken(pick('filter'), FILTER_PATTERN, defaults.filter);
  const sortRaw = readString(pick('sort'))?.trim();
  const sort = sortRaw && (sortRaw === '-' || SORT_PATTERN.test(sortRaw)) ? sortRaw : defaults.sort;
  const pageSize = readPageSize(pick('pageSize'), defaults.pageSize);
  const page = readPage(pick('page'), defaults.page);
  const id = readId(pick('id')) ?? defaults.id;
  const mode = readToken(pick('mode'), MODE_PATTERN, defaults.mode);

  const q = (readString(search['q']) ?? readString(route['q']) ?? defaults.q)
    .trim()
    .slice(0, QUERY_MAX_LENGTH);
  const tab = readNullableToken(search['tab'] ?? route['tab'], TAB_PATTERN) ?? defaults.tab;
  const drawer = readNullableToken(search['drawer'] ?? route['drawer'], DRAWER_PATTERN) ?? defaults.drawer;
  const step = readStep(search['step'] ?? route['step']) ?? defaults.step;
  const columns = readCsv(search['cols'] ?? route['cols']) ?? defaults.columns;
  const columnOrder = readCsv(search['colOrder'] ?? route['colOrder']) ?? defaults.columnOrder;

  return { filter, sort, pageSize, page, id, mode, q, tab, drawer, step, columns, columnOrder };
}

/** Legacy six-segment commands (used by the path encoding). */
export function buildPathListCommands(basePath: string, state: PathListState): unknown[] {
  return [
    basePath,
    state.filter || PATH_LIST_DEFAULTS.filter,
    state.sort || PATH_LIST_DEFAULTS.sort,
    String(state.pageSize || PATH_LIST_DEFAULTS.pageSize),
    String(state.page || PATH_LIST_DEFAULTS.page),
    state.id || PATH_LIST_EMPTY_ID,
    state.mode || PATH_LIST_DEFAULTS.mode,
  ];
}

/** Router commands for the selected encoding. */
export function buildListStateCommands(
  basePath: string,
  state: ListState,
  options: ListStateOptions = {},
): unknown[] {
  if ((options.encoding ?? 'path') === 'query') {
    return [basePath];
  }
  return buildPathListCommands(basePath, state);
}

/**
 * Query params for the selected encoding.
 *
 * `path`: only the extended fields. `query`: every canonical field, omitting
 * defaults that add no information (empty `q`, null `id`/`tab`/`drawer`/...).
 */
export function buildListStateQuery(
  state: ListState,
  options: ListStateOptions = {},
): Record<string, string> {
  const query: Record<string, string> = {};
  if ((options.encoding ?? 'path') === 'query') {
    query['filter'] = state.filter || PATH_LIST_DEFAULTS.filter;
    query['sort'] = state.sort || PATH_LIST_DEFAULTS.sort;
    query['pageSize'] = String(state.pageSize || PATH_LIST_DEFAULTS.pageSize);
    query['page'] = String(state.page || PATH_LIST_DEFAULTS.page);
    query['mode'] = state.mode || PATH_LIST_DEFAULTS.mode;
    if (state.id) {
      query['id'] = state.id;
    }
  }
  if (state.q) {
    query['q'] = state.q;
  }
  if (state.tab) {
    query['tab'] = state.tab;
  }
  if (state.drawer) {
    query['drawer'] = state.drawer;
  }
  if (state.step !== null) {
    query['step'] = String(state.step);
  }
  if (state.columns?.length) {
    query['cols'] = state.columns.join(',');
  }
  if (state.columnOrder?.length) {
    query['colOrder'] = state.columnOrder.join(',');
  }
  return query;
}

/**
 * URL-driven list state service. The URL is the single source of truth:
 * `bind()` subscribes to params + query, `set()` writes a new URL, and the
 * subscription re-applies the parsed state (F5 / Back / Forward).
 */
@Injectable()
export class PathListStateService {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private navigation = inject(ModuleNavigationService);
  private basePath = '';
  private lastKeyword = '';
  private boundOptions: ListStateOptions = {};

  bind(
    basePath: string,
    apply: (state: ListState, keyword: string) => void,
    options: ListStateOptions = {},
  ): void {
    this.basePath = basePath;
    this.boundOptions = options;
    // DES-UI-S13-005 §3.4 — seed the snapshot synchronously so the first
    // resolve/effect never sees an empty query and mistakes the URL for
    // "no warehouse" before the async subscription fires.
    const snapshotState = parseListState(
      this.route.snapshot.params,
      this.route.snapshot.queryParamMap,
      options,
    );
    this.lastKeyword = snapshotState.q;
    apply(snapshotState, snapshotState.q);
    combineLatest([this.route.params, this.route.queryParamMap]).pipe(skip(1)).subscribe(([params, query]) => {
      const state = parseListState(params, query, options);
      this.lastKeyword = state.q;
      apply(state, state.q);
    });
  }

  /** Current route state parsed from the active snapshot. */
  current(options: ListStateOptions = this.boundOptions): ListState {
    return parseListState(
      this.route.snapshot.params,
      this.route.snapshot.queryParamMap,
      { ...this.boundOptions, ...options },
    );
  }

  /**
   * Writes a new list state to the URL. Returns the router navigation promise
   * so callers can await it when they need to.
   */
  set(
    patch: Partial<ListState>,
    keyword?: string | null,
    extraQuery?: Record<string, string | null>,
    options: ListStateOptions = {},
  ): Promise<boolean> {
    const mergedOptions: ListStateOptions = { ...this.boundOptions, ...options };
    const current = this.current(mergedOptions);
    const next: ListState = { ...current, ...patch };
    if (keyword !== undefined) {
      next.q = (keyword ?? '').trim().slice(0, QUERY_MAX_LENGTH);
    }
    const query = this.buildQuery(next, keyword, extraQuery, mergedOptions);
    const history = options.history ?? this.inferHistory(patch);
    const commands = buildListStateCommands(this.basePath, next, mergedOptions);
    if (history === 'replace') {
      this.navigation.markNext('replace');
    }
    return this.router.navigate(commands, {
      queryParams: query,
      replaceUrl: history === 'replace',
    }).then((navigated) => {
      if (!navigated) {
        this.navigation.clear();
      }
      return navigated;
    }).catch(() => {
      this.navigation.clear();
      return false;
    });
  }

  /** Cache/refetch key. Deliberately excludes tab/drawer/step (no refetch). */
  listKey(state: PathListState): string {
    return `${state.filter}|${state.sort}|${state.pageSize}|${state.page}|${this.lastKeyword}`;
  }

  private inferHistory(patch: Partial<ListState>): ListStateHistory {
    if ('q' in patch && !['filter', 'sort', 'pageSize', 'tab', 'drawer', 'step', 'mode', 'id']
      .some((key) => key in patch)) {
      return 'replace';
    }
    if (Object.keys(patch).every((key) => key === 'columns' || key === 'columnOrder')) {
      return 'replace';
    }
    return 'push';
  }

  private buildQuery(
    next: ListState,
    keyword: string | null | undefined,
    extraQuery: Record<string, string | null> | undefined,
    options: ListStateOptions,
  ): Record<string, string | null> {
    const encoding = options.encoding ?? 'path';
    const current = this.currentQueryRecord();
    const query: Record<string, string | null> = extraQuery !== undefined
      ? { ...extraQuery }
      : { ...current };

    // Canonical keys are always recomputed from `next`; unknown params survive
    // (they may belong to another widget on the same screen).
    const managed = encoding === 'query' ? QUERY_ENCODING_KEYS : PATH_QUERY_KEYS;
    for (const key of managed) {
      delete query[key];
    }
    // Legacy `size` is an API alias, never a URL key.
    delete query['size'];

    Object.assign(query, buildListStateQuery(next, { ...options, encoding }));
    if (keyword !== undefined) {
      const trimmed = (keyword ?? '').trim().slice(0, QUERY_MAX_LENGTH);
      if (trimmed) {
        query['q'] = trimmed;
      } else {
        delete query['q'];
      }
    }
    return query;
  }

  private currentQueryRecord(): Record<string, string | null> {
    const map = this.route.snapshot.queryParamMap;
    const record: Record<string, string | null> = {};
    for (const key of map.keys) {
      record[key] = map.get(key);
    }
    return record;
  }
}
