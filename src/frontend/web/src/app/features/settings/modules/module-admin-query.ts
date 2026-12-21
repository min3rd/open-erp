import { ParamMap } from '@angular/router';
import { ModuleKey, isModuleKey } from '@shared';

export type ModuleAdminStatusFilter = 'ALL' | 'ACTIVE' | 'INACTIVE';
export type ModuleAdminPlatformFilter = 'ALL' | 'desktop' | 'mobile';
export type ModuleAdminSortDirection = 'asc' | 'desc';
export type ModuleAdminDrawerMode = 'toggle' | 'detail' | 'filters' | 'toggle.detail';

export interface ModuleAdminQueryState {
  q: string;
  status: ModuleAdminStatusFilter;
  platform: ModuleAdminPlatformFilter;
  sortField: string;
  sortDirection: ModuleAdminSortDirection;
  page: number;
  size: number;
  visibleColumns: string[];
  columnOrder: string[];
  drawer: ModuleAdminDrawerMode | null;
  moduleKey: ModuleKey | null;
}

export interface ModuleAdminQueryOptions {
  columns: readonly string[];
  defaultVisible: readonly string[];
  sortFields: readonly string[];
  defaultSortField: string;
  allowedDrawers: readonly ModuleAdminDrawerMode[];
  pinnedColumns?: readonly string[];
}

export const MODULE_ADMIN_PAGE_SIZES = [20, 50, 100, 200] as const;
export const MODULE_ADMIN_DEFAULT_PAGE_SIZE = 100;
export const MODULE_ADMIN_MAX_QUERY_LENGTH = 120;

const STATUS_FILTERS: readonly ModuleAdminStatusFilter[] = ['ALL', 'ACTIVE', 'INACTIVE'];
const PLATFORM_FILTERS: readonly ModuleAdminPlatformFilter[] = ['ALL', 'desktop', 'mobile'];
const SORT_PATTERN = /^([a-z_]+):(asc|desc)$/;

function splitTokens(raw: string | null): string[] {
  if (!raw) {
    return [];
  }
  return raw
    .split(',')
    .map((token) => token.trim())
    .filter((token) => token.length > 0);
}

/** Keeps pinned columns (e.g. actions) last while preserving the other order. */
export function pinColumns(order: readonly string[], pinned: readonly string[]): string[] {
  if (!pinned.length) {
    return [...order];
  }
  const pinnedSet = new Set(pinned);
  return [...order.filter((key) => !pinnedSet.has(key)), ...order.filter((key) => pinnedSet.has(key))];
}

/** All canonical columns, unique, with unknown tokens dropped and pinned ones last. */
export function normalizeModuleAdminColumnOrder(
  raw: string | readonly string[] | null,
  options: ModuleAdminQueryOptions,
): string[] {
  const tokens = typeof raw === 'string' ? splitTokens(raw) : [...(raw ?? [])];
  const allowed = new Set(options.columns);
  const unique: string[] = [];
  for (const token of tokens) {
    if (allowed.has(token) && !unique.includes(token)) {
      unique.push(token);
    }
  }
  for (const column of options.columns) {
    if (!unique.includes(column)) {
      unique.push(column);
    }
  }
  return pinColumns(unique, options.pinnedColumns ?? []);
}

/** Visible columns in display order; invalid/empty raw values fall back to defaults. */
export function normalizeModuleAdminVisibleColumns(
  raw: string | readonly string[] | null,
  order: readonly string[],
  options: ModuleAdminQueryOptions,
): string[] {
  const allowed = new Set(options.columns);
  const pinned = options.pinnedColumns ?? [];
  const tokens = (typeof raw === 'string' ? splitTokens(raw) : [...(raw ?? [])]).filter((key) => allowed.has(key));
  const selected = new Set(tokens.length ? tokens : options.defaultVisible.filter((key) => allowed.has(key)));
  for (const key of pinned) {
    selected.add(key);
  }
  return order.filter((key) => selected.has(key));
}

export function hiddenColumnsFromVisible(order: readonly string[], visible: readonly string[]): string[] {
  const visibleSet = new Set(visible);
  return order.filter((key) => !visibleSet.has(key));
}

export function parseModuleAdminQuery(params: ParamMap, options: ModuleAdminQueryOptions): ModuleAdminQueryState {
  const q = (params.get('q') ?? '').trim().slice(0, MODULE_ADMIN_MAX_QUERY_LENGTH);

  const statusRaw = (params.get('status') ?? 'ALL').toUpperCase();
  const status = (STATUS_FILTERS as readonly string[]).includes(statusRaw)
    ? (statusRaw as ModuleAdminStatusFilter)
    : 'ALL';

  const platformRaw = (params.get('platform') ?? 'ALL').toLowerCase();
  const platform = (PLATFORM_FILTERS as readonly string[]).includes(platformRaw)
    ? (platformRaw as ModuleAdminPlatformFilter)
    : 'ALL';

  let sortField = options.defaultSortField;
  let sortDirection: ModuleAdminSortDirection = 'asc';
  const sortMatch = SORT_PATTERN.exec((params.get('sort') ?? '').trim());
  if (sortMatch && options.sortFields.includes(sortMatch[1])) {
    sortField = sortMatch[1];
    sortDirection = sortMatch[2] === 'desc' ? 'desc' : 'asc';
  }

  const pageRaw = Number(params.get('page'));
  const page = Number.isInteger(pageRaw) && pageRaw >= 0 ? pageRaw : 0;

  const sizeRaw = Number(params.get('size'));
  const size = (MODULE_ADMIN_PAGE_SIZES as readonly number[]).includes(sizeRaw)
    ? sizeRaw
    : MODULE_ADMIN_DEFAULT_PAGE_SIZE;

  const columnOrder = normalizeModuleAdminColumnOrder(params.get('colOrder'), options);
  const visibleColumns = normalizeModuleAdminVisibleColumns(params.get('cols'), columnOrder, options);

  const drawerRaw = (params.get('drawer') ?? '').trim().toLowerCase();
  let drawer: ModuleAdminDrawerMode | null = (options.allowedDrawers as readonly string[]).includes(drawerRaw)
    ? (drawerRaw as ModuleAdminDrawerMode)
    : null;

  const moduleRaw = (params.get('module') ?? '').trim();
  let moduleKey: ModuleKey | null = isModuleKey(moduleRaw) ? moduleRaw : null;

  if (drawer === 'filters') {
    moduleKey = null;
  } else if (drawer === 'toggle' || drawer === 'detail' || drawer === 'toggle.detail') {
    if (!moduleKey) {
      drawer = null;
    }
  } else {
    drawer = null;
    moduleKey = null;
  }

  return {
    q,
    status,
    platform,
    sortField,
    sortDirection,
    page,
    size,
    visibleColumns,
    columnOrder,
    drawer,
    moduleKey,
  };
}
