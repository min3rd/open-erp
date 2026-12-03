import { attr, findChild, findChildren, parseXml, serializeXml, type XmlNode } from '../binary/xml';
import type { ExcelCell, ExcelDocument, ExcelSheet } from './types';

const XML_DECL = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
const SPREADSHEET_NS = 'http://schemas.openxmlformats.org/spreadsheetml/2006/main';
const REL_NS = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
const PKG_REL_NS = 'http://schemas.openxmlformats.org/package/2006/relationships';
const CONTENT_TYPES_NS = 'http://schemas.openxmlformats.org/package/2006/content-types';

const WORKSHEET_CT = 'application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml';
const WORKBOOK_CT = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml';
const STYLES_CT = 'application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml';
const WORKSHEET_REL_TYPE = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet';
const STYLES_REL_TYPE = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles';

const DEFAULT_STYLES_XML = `${XML_DECL}<styleSheet xmlns="${SPREADSHEET_NS}">`
  + `<fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>`
  + `<fills count="1"><fill><patternFill patternType="none"/></fill></fills>`
  + `<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>`
  + `<cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellXfs></styleSheet>`;

const DEFAULT_PKG_RELS = `${XML_DECL}<Relationships xmlns="${PKG_REL_NS}">`
  + `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>`
  + `</Relationships>`;

/**
 * Ensures a worksheet has both a canonical package path and an XML `<worksheet>` root
 * so formatting, rules, protection, merges, and save operations always work on new/duplicated sheets.
 */
export function ensureSheetXmlPart(sheet: ExcelSheet, sheetIndex = 0, usedPaths?: Set<string>): XmlNode {
  if (!sheet.path || usedPaths?.has(sheet.path)) {
    let idx = Math.max(1, sheetIndex + 1);
    while (usedPaths?.has(`xl/worksheets/sheet${idx}.xml`)) idx++;
    sheet.path = `xl/worksheets/sheet${idx}.xml`;
  }
  usedPaths?.add(sheet.path);
  if (!sheet.xmlRoot) {
    sheet.xmlRoot = {
      name: 'worksheet',
      attrs: { xmlns: SPREADSHEET_NS, 'xmlns:r': REL_NS },
      text: '',
      children: [{ name: 'sheetData', attrs: {}, text: '', children: [] }],
    };
  }
  return sheet.xmlRoot;
}

/**
 * Ensures workbookRoot, relationships, styles.xml, content types, and sheet XML parts exist
 * and reflect the live `doc.sheets` collection (added, duplicated, renamed, deleted sheets).
 */
export function ensureWorkbookXmlStructure(doc: ExcelDocument): void {
  if (!doc.sheets.length) {
    doc.sheets.push({ name: 'Sheet1', cells: new Map(), maxRow: 0, maxCol: 0, merges: [] });
  }
  if (!doc.packageEntries) doc.packageEntries = new Map();
  const entries = doc.packageEntries;
  const enc = new TextEncoder();
  const dec = new TextDecoder('utf-8');

  if (!entries.has('xl/styles.xml')) entries.set('xl/styles.xml', enc.encode(DEFAULT_STYLES_XML));
  if (!entries.has('_rels/.rels')) entries.set('_rels/.rels', enc.encode(DEFAULT_PKG_RELS));

  const usedPaths = new Set<string>();
  doc.sheets.forEach((sheet, idx) => ensureSheetXmlPart(sheet, idx, usedPaths));

  if (!doc.workbookRoot) {
    const existingWb = entries.get('xl/workbook.xml');
    if (existingWb) {
      const parsed = parseXml(dec.decode(existingWb));
      doc.workbookRoot = findChild(parsed, 'workbook') ?? parsed;
    } else {
      doc.workbookRoot = {
        name: 'workbook',
        attrs: { xmlns: SPREADSHEET_NS, 'xmlns:r': REL_NS },
        text: '',
        children: [{ name: 'sheets', attrs: {}, text: '', children: [] }],
      };
    }
  }
  if (!doc.workbookRoot.attrs['xmlns:r']) doc.workbookRoot.attrs['xmlns:r'] = REL_NS;

  // Rebuild workbook rels keeping non-worksheet relationships intact.
  const wbRelsPath = 'xl/_rels/workbook.xml.rels';
  let relsRoot: XmlNode;
  const existingRels = entries.get(wbRelsPath);
  if (existingRels) {
    const parsed = parseXml(dec.decode(existingRels));
    relsRoot = findChild(parsed, 'Relationships') ?? parsed;
  } else {
    relsRoot = { name: 'Relationships', attrs: { xmlns: PKG_REL_NS }, text: '', children: [] };
  }
  const preservedRels = relsRoot.children.filter(
    (rel) => rel.name === 'Relationship' && attr(rel, 'Type') !== WORKSHEET_REL_TYPE,
  );
  const usedRelIds = new Set(preservedRels.map((r) => attr(r, 'Id') ?? '').filter(Boolean));
  if (!preservedRels.some((r) => attr(r, 'Type') === STYLES_REL_TYPE)) {
    let styleRid = 'rIdStyles';
    let n = 1;
    while (usedRelIds.has(styleRid)) styleRid = `rIdStyles${n++}`;
    usedRelIds.add(styleRid);
    preservedRels.push({
      name: 'Relationship',
      attrs: { Id: styleRid, Type: STYLES_REL_TYPE, Target: 'styles.xml' },
      text: '',
      children: [],
    });
  }

  let sheetsNode = findChild(doc.workbookRoot, 'sheets');
  if (!sheetsNode) {
    sheetsNode = { name: 'sheets', attrs: {}, text: '', children: [] };
    doc.workbookRoot.children.unshift(sheetsNode);
  }
  const sheetRels: XmlNode[] = [];
  const nextSheetNodes: XmlNode[] = doc.sheets.map((sheet, idx) => {
    let rid = `rIdSheet${idx + 1}`;
    let c = idx + 1;
    while (usedRelIds.has(rid)) rid = `rIdSheet${++c}`;
    usedRelIds.add(rid);
    const relTarget = (sheet.path ?? `xl/worksheets/sheet${idx + 1}.xml`).replace(/^xl\//, '');
    sheetRels.push({
      name: 'Relationship',
      attrs: { Id: rid, Type: WORKSHEET_REL_TYPE, Target: relTarget },
      text: '',
      children: [],
    });
    return {
      name: 'sheet',
      attrs: {
        name: sheet.name || `Sheet${idx + 1}`,
        sheetId: String(idx + 1),
        'r:id': rid,
      },
      text: '',
      children: [],
    };
  });
  sheetsNode.children = nextSheetNodes;
  relsRoot.children = [...sheetRels, ...preservedRels];
  entries.set(wbRelsPath, enc.encode(XML_DECL + serializeXml(relsRoot)));

  // Sync [Content_Types].xml with workbook, styles, and all active worksheets.
  const ctPath = '[Content_Types].xml';
  let ctRoot: XmlNode;
  const existingCt = entries.get(ctPath);
  if (existingCt) {
    const parsed = parseXml(dec.decode(existingCt));
    ctRoot = findChild(parsed, 'Types') ?? parsed;
  } else {
    ctRoot = {
      name: 'Types',
      attrs: { xmlns: CONTENT_TYPES_NS },
      text: '',
      children: [
        { name: 'Default', attrs: { Extension: 'rels', ContentType: 'application/vnd.openxmlformats-package.relationships+xml' }, text: '', children: [] },
        { name: 'Default', attrs: { Extension: 'xml', ContentType: 'application/xml' }, text: '', children: [] },
      ],
    };
  }
  const hasDefault = (ext: string) => ctRoot.children.some((n) => n.name === 'Default' && attr(n, 'Extension') === ext);
  if (!hasDefault('rels')) {
    ctRoot.children.unshift({ name: 'Default', attrs: { Extension: 'rels', ContentType: 'application/vnd.openxmlformats-package.relationships+xml' }, text: '', children: [] });
  }
  if (!hasDefault('xml')) {
    ctRoot.children.unshift({ name: 'Default', attrs: { Extension: 'xml', ContentType: 'application/xml' }, text: '', children: [] });
  }
  // Remove stale worksheet overrides so deleted sheets aren't dangling, keep others.
  ctRoot.children = ctRoot.children.filter(
    (n) => !(n.name === 'Override' && attr(n, 'ContentType') === WORKSHEET_CT),
  );
  const ensureOverride = (partName: string, contentType: string): void => {
    if (!ctRoot.children.some((n) => n.name === 'Override' && attr(n, 'PartName') === partName)) {
      ctRoot.children.push({ name: 'Override', attrs: { PartName: partName, ContentType: contentType }, text: '', children: [] });
    }
  };
  ensureOverride('/xl/workbook.xml', WORKBOOK_CT);
  ensureOverride('/xl/styles.xml', STYLES_CT);
  for (const sheet of doc.sheets) {
    ensureOverride(`/${sheet.path}`, WORKSHEET_CT);
  }
  entries.set(ctPath, enc.encode(XML_DECL + serializeXml(ctRoot)));
}

/**
 * Synchronizes runtime sheet properties (`cells`, `merges`, `tabColor`, `colWidths`,
 * `rowHeights`, `hiddenRows`, `hiddenCols`, `view`, `freeze`) into `sheet.xmlRoot`.
 */
export function syncSheetRuntimeToXml(sheet: ExcelSheet, sheetIndex = 0): void {
  const root = ensureSheetXmlPart(sheet, sheetIndex);
  if (!root.attrs['xmlns']) root.attrs['xmlns'] = SPREADSHEET_NS;
  if (!root.attrs['xmlns:r']) root.attrs['xmlns:r'] = REL_NS;

  syncTabColor(root, sheet.tabColor);
  syncSheetView(root, sheet);
  syncCols(root, sheet);
  syncSheetData(root, sheet);
  syncMerges(root, sheet.merges);
}

function syncTabColor(root: XmlNode, tabColor: string | undefined): void {
  let sheetPr = findChild(root, 'sheetPr');
  if (tabColor) {
    const clean = tabColor.replace(/^#/, '').toUpperCase();
    const argb = clean.length === 6 ? `FF${clean}` : clean;
    if (!sheetPr) {
      sheetPr = { name: 'sheetPr', attrs: {}, text: '', children: [] };
      root.children.unshift(sheetPr);
    }
    let tc = findChild(sheetPr, 'tabColor');
    if (!tc) {
      tc = { name: 'tabColor', attrs: {}, text: '', children: [] };
      sheetPr.children.unshift(tc);
    }
    tc.attrs['rgb'] = argb;
  } else if (sheetPr) {
    sheetPr.children = sheetPr.children.filter((c) => c.name !== 'tabColor');
  }
}

function syncSheetView(root: XmlNode, sheet: ExcelSheet): void {
  const sv = sheet.view;
  if (!sv && !sheet.freeze) return;
  let sheetViews = findChild(root, 'sheetViews');
  if (!sheetViews) {
    sheetViews = { name: 'sheetViews', attrs: {}, text: '', children: [] };
    const idx = root.children.findIndex((c) => c.name === 'sheetFormatPr' || c.name === 'cols' || c.name === 'sheetData');
    root.children.splice(idx < 0 ? root.children.length : idx, 0, sheetViews);
  }
  let view = findChild(sheetViews, 'sheetView');
  if (!view) {
    view = { name: 'sheetView', attrs: { workbookViewId: '0' }, text: '', children: [] };
    sheetViews.children.push(view);
  }
  if (sv?.showGridLines === false) view.attrs['showGridLines'] = '0';
  else if (sv?.showGridLines === true) delete view.attrs['showGridLines'];
  if (sv?.showHeadings === false) view.attrs['showRowColHeaders'] = '0';
  else if (sv?.showHeadings === true) delete view.attrs['showRowColHeaders'];
  if (sv?.rightToLeft) view.attrs['rightToLeft'] = '1';
  else if (sv?.rightToLeft === false) delete view.attrs['rightToLeft'];
  if (sv?.view && sv.view !== 'normal') view.attrs['view'] = sv.view;
  else if (sv?.view === 'normal') delete view.attrs['view'];
  if (sv?.zoomScale && sv.zoomScale !== 100) view.attrs['zoomScale'] = String(Math.round(sv.zoomScale));
}

function syncCols(root: XmlNode, sheet: ExcelSheet): void {
  const widths = sheet.colWidths;
  const hidden = sheet.hiddenCols;
  if ((!widths || !widths.size) && (!hidden || !hidden.size)) return;
  const colsSet = new Set<number>([
    ...(widths ? widths.keys() : []),
    ...(hidden ? hidden.keys() : []),
  ]);
  const sortedCols = [...colsSet].sort((a, b) => a - b);
  const colNodes: XmlNode[] = sortedCols.map((col) => {
    const attrs: Record<string, string> = { min: String(col), max: String(col) };
    const px = widths?.get(col);
    if (px !== undefined) {
      const charW = Math.max(1, Math.round(((px - 5) / 7) * 100) / 100);
      attrs['width'] = String(charW);
      attrs['customWidth'] = '1';
    } else {
      attrs['width'] = '11.3';
    }
    if (hidden?.has(col)) attrs['hidden'] = '1';
    return { name: 'col', attrs, text: '', children: [] };
  });
  let colsNode = findChild(root, 'cols');
  if (!colsNode) {
    colsNode = { name: 'cols', attrs: {}, text: '', children: colNodes };
    const anchor = root.children.findIndex((c) => c.name === 'sheetData');
    root.children.splice(anchor < 0 ? root.children.length : anchor, 0, colsNode);
  } else {
    colsNode.children = colNodes;
  }
}

function syncSheetData(root: XmlNode, sheet: ExcelSheet): void {
  let sheetData = findChild(root, 'sheetData');
  if (!sheetData) {
    sheetData = { name: 'sheetData', attrs: {}, text: '', children: [] };
    root.children.push(sheetData);
  }
  const existingRows = new Map<number, XmlNode>();
  for (const rowNode of findChildren(sheetData, 'row')) {
    const r = Number(attr(rowNode, 'r') ?? 0);
    if (r > 0) existingRows.set(r, rowNode);
  }
  const byRow = new Map<number, ExcelCell[]>();
  for (const cell of sheet.cells.values()) {
    if (cell.spillParent) continue;
    const list = byRow.get(cell.row) ?? [];
    list.push(cell);
    byRow.set(cell.row, list);
  }
  if (sheet.rowHeights) {
    for (const r of sheet.rowHeights.keys()) {
      if (!byRow.has(r)) byRow.set(r, []);
    }
  }
  if (sheet.hiddenRows) {
    for (const r of sheet.hiddenRows.keys()) {
      if (!byRow.has(r)) byRow.set(r, []);
    }
  }

  const rows: XmlNode[] = [];
  for (const row of [...byRow.keys()].sort((a, b) => a - b)) {
    const existingRow = existingRows.get(row);
    const rowAttrs: Record<string, string> = existingRow ? { ...existingRow.attrs, r: String(row) } : { r: String(row) };
    const px = sheet.rowHeights?.get(row);
    if (px !== undefined) {
      rowAttrs['ht'] = String(Math.round((px / 1.333) * 100) / 100);
      rowAttrs['customHeight'] = '1';
    }
    if (sheet.hiddenRows?.has(row)) rowAttrs['hidden'] = '1';
    else delete rowAttrs['hidden'];

    const cells = (byRow.get(row) ?? []).sort((a, b) => a.col - b.col);
    const cellNodes: XmlNode[] = [];
    for (const cell of cells) {
      const node = buildCellNode(cell);
      if (node) cellNodes.push(node);
    }
    if (cellNodes.length || px !== undefined || sheet.hiddenRows?.has(row)) {
      rows.push({ name: 'row', attrs: rowAttrs, text: '', children: cellNodes });
    }
  }
  sheetData.children = rows;
}

function buildCellNode(cell: ExcelCell): XmlNode | null {
  const hasStyle = cell.styleIndex !== undefined && cell.styleIndex > 0;
  if (!cell.formula && cell.value === '' && cell.type === 'empty' && !hasStyle) return null;
  const attrs: Record<string, string> = { r: cell.ref };
  if (hasStyle) attrs['s'] = String(cell.styleIndex);
  const children: XmlNode[] = [];
  if (cell.formula) {
    const cleanF = cell.formula.startsWith('=') ? cell.formula.slice(1) : cell.formula;
    children.push({ name: 'f', attrs: {}, text: cleanF, children: [] });
  }
  if (cell.type === 'boolean') {
    attrs['t'] = 'b';
    children.push({ name: 'v', attrs: {}, text: cell.value.toUpperCase() === 'TRUE' ? '1' : '0', children: [] });
  } else if (cell.type === 'error') {
    attrs['t'] = 'e';
    children.push({ name: 'v', attrs: {}, text: cell.value || '#VALUE!', children: [] });
  } else if (cell.type === 'number' && cell.value !== '' && Number.isFinite(Number(cell.value))) {
    children.push({ name: 'v', attrs: {}, text: cell.value, children: [] });
  } else if (cell.value !== '') {
    if (cell.formula) {
      attrs['t'] = 'str';
      children.push({ name: 'v', attrs: {}, text: cell.value, children: [] });
    } else {
      attrs['t'] = 'inlineStr';
      children.push({
        name: 'is',
        attrs: {},
        text: '',
        children: [{ name: 't', attrs: { 'xml:space': 'preserve' }, text: cell.value, children: [] }],
      });
    }
  }
  const node: XmlNode = { name: 'c', attrs, text: '', children };
  cell.xmlNode = node;
  return node;
}

function syncMerges(root: XmlNode, merges: string[]): void {
  root.children = root.children.filter((c) => c.name !== 'mergeCells');
  if (!merges.length) return;
  const mergeNode: XmlNode = {
    name: 'mergeCells',
    attrs: { count: String(merges.length) },
    text: '',
    children: merges.map((m) => ({ name: 'mergeCell', attrs: { ref: m }, text: '', children: [] })),
  };
  const dataIdx = root.children.findIndex((c) => c.name === 'sheetData');
  root.children.splice(dataIdx >= 0 ? dataIdx + 1 : root.children.length, 0, mergeNode);
}
