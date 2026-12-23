import { EntityPickerOption, SelectOption, TableColumn } from '@shared';
import { Observable } from 'rxjs';

export type CrmCellType =
  | 'text'
  | 'code'
  | 'number'
  | 'date'
  | 'dateOnly'
  | 'badge'
  | 'enum'
  | 'referrer'
  | 'entity'
  | 'bool';

export interface CrmColumn extends TableColumn {
  cellType?: CrmCellType;
  valueKey?: string;
  valueKeys?: string[];
  enumPrefix?: string;
  emptyKey?: string;
  /** Boolean row field that renders `unlimitedKey` instead of the numeric value. */
  unlimitedKey?: string;
  unlimitedLabelKey?: string;
  requiresPermission?: string;
}

export interface CrmFilterDef {
  /** URL query param key (and API mapping key). */
  key: string;
  type: 'text' | 'select' | 'date' | 'toggle' | 'entity';
  labelKey: string;
  placeholderKey?: string;
  options?: SelectOption[];
  /** Key into the screen-provided dynamic `filterOptions` map. */
  optionsKey?: string;
  controlId?: string;
  span2?: boolean;
  visibleWhen?: { key: string; values: string[] };
  loadOptions?: (query: string) => Observable<EntityPickerOption[]>;
  emptyKey?: string;
}

export interface CrmTabDef {
  id: string;
  labelKey: string;
}

/** Active filters map keyed by URL param key. */
export type CrmFilterValues = Record<string, string>;
