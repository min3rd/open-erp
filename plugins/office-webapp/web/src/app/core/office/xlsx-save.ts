import { findChild, serializeXml } from '../binary/xml';
import { readZip, writeZip, type ZipWriteEntry } from '../binary/zip';
import type { ExcelDocument, ExcelSheet } from './types';
import { analysisPart, type SavedTable } from './xlsx-analysis';
import { writeSheetThreads } from './excel-threads';
import { writeExcelInk } from './excel-ink';
import { ensureWorkbookXmlStructure, syncSheetRuntimeToXml } from './xlsx-xml-sync';

const XML_DECL = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';
const TABLE_CONTENT_TYPE = 'application/vnd.openxmlformats-officedocument.spreadsheetml.table+xml';

export async function saveXlsx(doc: ExcelDocument, original: ArrayBuffer | null): Promise<Uint8Array> {
  ensureWorkbookXmlStructure(doc);
  doc.sheets.forEach((sheet, idx) => syncSheetRuntimeToXml(sheet, idx));

  const zip = original ? await readZip(original) : null;
  const activeSheetPaths = new Set(doc.sheets.map((s) => s.path).filter((p): p is string => Boolean(p)));
  let entries: ZipWriteEntry[] = zip
    ? zip.order
        .filter((name) => !/^xl\/worksheets\/sheet\d+\.xml$/.test(name) || activeSheetPaths.has(name))
        .map((name) => ({ name, data: zip.entries.get(name) ?? new Uint8Array() }))
    : buildSyntheticXlsxEntries(doc);
  for (const name of ['xl/_rels/workbook.xml.rels', '[Content_Types].xml', '_rels/.rels', 'xl/styles.xml', 'xl/sharedStrings.xml']) {
    const bytes = doc.packageEntries?.get(name);
    if (!bytes) continue;
    const entry = entries.find((item) => item.name === name);
    if (entry) entry.data = bytes;
    else entries.push({ name, data: bytes });
  }
  if (doc.workbookRoot) {
    const root = findChild(doc.workbookRoot, 'workbook') ?? doc.workbookRoot;
    const data = new TextEncoder().encode(XML_DECL + serializeXml(root));
    const entry = entries.find((item) => item.name === 'xl/workbook.xml');
    if (entry) entry.data = data;
    else entries.push({ name: 'xl/workbook.xml', data });
  }
  for (const [name, bytes] of doc.packageEntries ?? []) {
    if (/^xl\/comments\d*\.xml$/.test(name) || /^xl\/drawings\/vmlDrawing\d*\.vml$/.test(name)
      || /^xl\/worksheets\/_rels\/.*\.rels$/.test(name)) {
      const entry = entries.find((item) => item.name === name);
      if (entry) entry.data = bytes;
      else entries.push({ name, data: bytes });
    }
  }
  // Threaded comments are runtime state (sheet.threads); rewrite their parts and relationships on save.
  entries = entries.filter((entry) => !/^xl\/threadedComments\/.*\.xml$/.test(entry.name) && entry.name !== 'xl/persons/person.xml');
  const threadEntries = new Map(entries.map((entry) => [entry.name, entry.data] as const));
  for (const sheet of doc.sheets) {
    writeSheetThreads(threadEntries, sheet);
  }
  entries = [...threadEntries].map(([name, data]) => ({ name, data }));
  const inkEntries = new Map(entries.map((entry) => [entry.name, entry.data] as const));
  writeExcelInk(inkEntries, doc);
  entries = [...inkEntries].map(([name, data]) => ({ name, data }));
  const tables = doc.analysis?.tables ?? [];
  entries = entries.filter((entry) => !/^xl\/tables\/table\d+\.xml$/.test(entry.name));
  for (const s of doc.sheets) {
    if (s.xmlRoot) s.xmlRoot.children = s.xmlRoot.children.filter((c) => c.name !== 'tableParts');
  }
  if (tables.length) {
    writeTableParts(doc, entries, tables);
  }
  for (const sheet of doc.sheets) {
    if (!sheet.path || !sheet.xmlRoot) continue;
    const data = new TextEncoder().encode(XML_DECL + serializeXml(sheet.xmlRoot));
    const entry = entries.find((item) => item.name === sheet.path);
    if (entry) entry.data = data;
    else entries.push({ name: sheet.path, data });
  }
  const analysis = analysisPart(doc);
  if (analysis) {
    const entry = entries.find((item) => item.name === analysis.name);
    if (entry) entry.data = new TextEncoder().encode(analysis.data);
    else entries.push({ name: analysis.name, data: new TextEncoder().encode(analysis.data) });
  }
  return writeZip(entries);
}

function buildSyntheticXlsxEntries(doc: ExcelDocument): ZipWriteEntry[] {
  const enc = new TextEncoder();
  const sheets: ExcelSheet[] = doc.sheets.length ? doc.sheets : [{ name: 'Sheet1', cells: new Map(), maxRow: 0, maxCol: 0, merges: [] }];
  const sheetOverrides = sheets.map((_, i) =>
    `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`).join('');
  const contentTypes = `${XML_DECL}<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">`
    + `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>`
    + `<Default Extension="xml" ContentType="application/xml"/>`
    + `<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>`
    + `<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>`
    + `${sheetOverrides}</Types>`;
  const pkgRels = `${XML_DECL}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">`
    + `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>`
    + `</Relationships>`;
  const workbookRels = `${XML_DECL}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">`
    + sheets.map((_, i) =>
      `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`).join('')
    + `<Relationship Id="rId${sheets.length + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>`
    + `</Relationships>`;
  const workbookXml = `${XML_DECL}<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">`
    + `<sheets>${sheets.map((s, i) => `<sheet name="${escapeAttr(s.name || `Sheet${i + 1}`)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`).join('')}</sheets></workbook>`;
  const stylesXml = `${XML_DECL}<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">`
    + `<fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>`
    + `<fills count="1"><fill><patternFill patternType="none"/></fill></fills>`
    + `<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>`
    + `<cellXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellXfs></styleSheet>`;
  const out: ZipWriteEntry[] = [
    { name: '[Content_Types].xml', data: enc.encode(contentTypes) },
    { name: '_rels/.rels', data: enc.encode(pkgRels) },
    { name: 'xl/_rels/workbook.xml.rels', data: enc.encode(workbookRels) },
    { name: 'xl/workbook.xml', data: enc.encode(workbookXml) },
    { name: 'xl/styles.xml', data: enc.encode(stylesXml) },
  ];
  sheets.forEach((sheet, idx) => {
    const byRow = new Map<number, Array<{ col: number; xml: string }>>();
    for (const [ref, cell] of sheet.cells.entries()) {
      const row = cell.row;
      const list = byRow.get(row) ?? [];
      let cellXml = '';
      if (cell.formula) {
        const cleanF = cell.formula.startsWith('=') ? cell.formula.slice(1) : cell.formula;
        if (cell.type === 'boolean') {
          cellXml = `<c r="${escapeAttr(ref)}" t="b"><f>${escapeAttr(cleanF)}</f><v>${cell.value.toUpperCase() === 'TRUE' ? '1' : '0'}</v></c>`;
        } else if (cell.type === 'error') {
          cellXml = `<c r="${escapeAttr(ref)}" t="e"><f>${escapeAttr(cleanF)}</f><v>${escapeAttr(cell.value)}</v></c>`;
        } else if (cell.type === 'number' && cell.value !== '' && Number.isFinite(Number(cell.value))) {
          cellXml = `<c r="${escapeAttr(ref)}"><f>${escapeAttr(cleanF)}</f><v>${escapeAttr(cell.value)}</v></c>`;
        } else if (cell.value !== '') {
          cellXml = `<c r="${escapeAttr(ref)}" t="str"><f>${escapeAttr(cleanF)}</f><v>${escapeAttr(cell.value)}</v></c>`;
        } else {
          cellXml = `<c r="${escapeAttr(ref)}"><f>${escapeAttr(cleanF)}</f></c>`;
        }
      } else if (cell.type === 'boolean') {
        cellXml = `<c r="${escapeAttr(ref)}" t="b"><v>${cell.value.toUpperCase() === 'TRUE' ? '1' : '0'}</v></c>`;
      } else if (cell.type === 'error') {
        cellXml = `<c r="${escapeAttr(ref)}" t="e"><v>${escapeAttr(cell.value)}</v></c>`;
      } else if (cell.type === 'number' && cell.value !== '' && Number.isFinite(Number(cell.value))) {
        cellXml = `<c r="${escapeAttr(ref)}"><v>${escapeAttr(cell.value)}</v></c>`;
      } else if (cell.value !== '') {
        cellXml = `<c r="${escapeAttr(ref)}" t="inlineStr"><is><t xml:space="preserve">${escapeAttr(cell.value)}</t></is></c>`;
      }
      if (cellXml) {
        list.push({ col: cell.col, xml: cellXml });
        byRow.set(row, list);
      }
    }
    const rowXml = [...byRow.entries()]
      .sort((a, b) => a[0] - b[0])
      .map(([row, cells]) => `<row r="${row}">${cells.sort((a, b) => a.col - b.col).map((c) => c.xml).join('')}</row>`)
      .join('');
    const mergeXml = sheet.merges.length
      ? `<mergeCells count="${sheet.merges.length}">${sheet.merges.map((m) => `<mergeCell ref="${escapeAttr(m)}"/>`).join('')}</mergeCells>`
      : '';
    const sheetPath = sheet.path || `xl/worksheets/sheet${idx + 1}.xml`;
    sheet.path = sheetPath;
    out.push({
      name: sheetPath,
      data: enc.encode(`${XML_DECL}<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>${rowXml}</sheetData>${mergeXml}</worksheet>`),
    });
  });
  return out;
}

function writeTableParts(doc: ExcelDocument, entries: ZipWriteEntry[], tables: SavedTable[]): void {
  const bySheet = new Map<number, Array<{ table: SavedTable; globalIdx: number }>>();
  tables.forEach((table, idx) => {
    const sIdx = table.sheetIndex !== undefined && doc.sheets[table.sheetIndex] ? table.sheetIndex : 0;
    const list = bySheet.get(sIdx) ?? [];
    list.push({ table, globalIdx: idx });
    bySheet.set(sIdx, list);
  });

  const typesName = '[Content_Types].xml';
  let typesEntry = entries.find((entry) => entry.name === typesName);
  if (!typesEntry) {
    typesEntry = {
      name: typesName,
      data: new TextEncoder().encode(`${XML_DECL}<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">`
        + `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>`
        + `<Default Extension="xml" ContentType="application/xml"/></Types>`),
    };
    entries.push(typesEntry);
  }
  let types = new TextDecoder('utf-8').decode(typesEntry.data);

  for (const [sIdx, items] of bySheet.entries()) {
    const sheet = doc.sheets[sIdx];
    if (!sheet?.xmlRoot) continue;
    if (!sheet.xmlRoot.attrs['xmlns:r']) {
      sheet.xmlRoot.attrs['xmlns:r'] = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
    }
    sheet.xmlRoot.children = sheet.xmlRoot.children.filter((child) => child.name !== 'tableParts');
    const parts = items.map(({ table, globalIdx }) => ({
      id: globalIdx + 1,
      relId: `rIdTable${globalIdx + 1}`,
      name: uniqueTableName(table.name, globalIdx, tables),
      table,
    }));
    const node = {
      name: 'tableParts',
      attrs: { count: String(parts.length) },
      text: '',
      children: parts.map((part) => ({
        name: 'tablePart', attrs: { 'r:id': part.relId }, text: '', children: [],
      })),
    };
    const anchor = sheet.xmlRoot.children.findIndex((child) => child.name === 'extLst');
    if (anchor < 0) sheet.xmlRoot.children.push(node);
    else sheet.xmlRoot.children.splice(anchor, 0, node);

    const sheetFile = sheet.path?.split('/').pop() ?? `sheet${sIdx + 1}.xml`;
    const relsPath = `xl/worksheets/_rels/${sheetFile}.rels`;
    const relsEntry = entries.find((entry) => entry.name === relsPath);
    let rels = relsEntry
      ? new TextDecoder('utf-8').decode(relsEntry.data)
      : `${XML_DECL}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"></Relationships>`;
    rels = rels.replace(/<Relationship[^>]*Type="[^"]*\/table"[^>]*\/>/g, '');
    for (const part of parts) {
      rels = rels.replace('</Relationships>',
        `<Relationship Id="${part.relId}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/table" Target="../tables/table${part.id}.xml"/></Relationships>`);
      const xml = nativeTableXml(part.table, part.id, part.name);
      const path = `xl/tables/table${part.id}.xml`;
      const entry = entries.find((item) => item.name === path);
      if (entry) entry.data = new TextEncoder().encode(xml);
      else entries.push({ name: path, data: new TextEncoder().encode(xml) });
      const partName = `/xl/tables/table${part.id}.xml`;
      if (!types.includes(`PartName="${partName}"`)) {
        types = types.includes('</Types>')
          ? types.replace('</Types>', `<Override PartName="${partName}" ContentType="${TABLE_CONTENT_TYPE}"/></Types>`)
          : `${types}<Override PartName="${partName}" ContentType="${TABLE_CONTENT_TYPE}"/>`;
      }
    }
    const relsData = new TextEncoder().encode(rels);
    if (relsEntry) relsEntry.data = relsData;
    else entries.push({ name: relsPath, data: relsData });
  }

  if (!types.includes('Extension="rels"')) {
    types = types.includes('</Types>')
      ? types.replace('</Types>', `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/></Types>`)
      : `${types}<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>`;
  }
  typesEntry.data = new TextEncoder().encode(types);
}

function nativeTableXml(table: SavedTable, id: number, name: string): string {
  const ref = table.source.replace(/\$/g, '');
  const columns = table.columns.map((column, index) =>
    `<tableColumn id="${index + 1}" name="${escapeAttr(column || `Column${index + 1}`)}"/>`).join('');
  const headerAttr = table.showHeaderRow === false ? ' headerRowCount="0"' : '';
  const totalsAttr = table.totalRow ? ' totalsRowCount="1" totalsRowShown="1"' : ' totalsRowShown="0"';
  const styleName = table.styleName || 'TableStyleMedium2';
  const rowStripes = table.showBandedRows === false ? '0' : '1';
  const colStripes = table.showBandedColumns ? '1' : '0';
  const autoFilterXml = table.showFilterButton === false ? '' : `<autoFilter ref="${escapeAttr(ref)}"/>`;
  return `${XML_DECL}<table xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"`
    + ` id="${id}" name="${escapeAttr(name)}" displayName="${escapeAttr(name)}" ref="${escapeAttr(ref)}"${headerAttr}${totalsAttr}>`
    + `${autoFilterXml}`
    + `<tableColumns count="${table.columns.length}">${columns}</tableColumns>`
    + `<tableStyleInfo name="${escapeAttr(styleName)}" showFirstColumn="0" showLastColumn="0" showRowStripes="${rowStripes}" showColumnStripes="${colStripes}"/>`
    + `</table>`;
}

function uniqueTableName(value: string, index: number, tables: SavedTable[]): string {
  let name = (value || `Table${index + 1}`).replace(/[^A-Za-z0-9_]/g, '_');
  if (!/^[A-Za-z_]/.test(name)) name = `Table_${name}`;
  const used = new Set(tables.slice(0, index).map((table) => table.name.replace(/[^A-Za-z0-9_]/g, '_')));
  let candidate = name;
  let counter = 2;
  while (used.has(candidate)) candidate = `${name}_${counter++}`;
  return candidate;
}

function escapeAttr(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

export function saveCsv(doc: ExcelDocument, sheetIndex = 0): Uint8Array {
  const sheet = doc.sheets[sheetIndex] ?? doc.sheets[0];
  if (!sheet) return new Uint8Array();
  const rows: string[][] = [];
  for (let row = 1; row <= Math.max(sheet.maxRow, 1); row++) {
    const values: string[] = [];
    for (let col = 1; col <= Math.max(sheet.maxCol, 1); col++) {
      const ref = `${columnName(col)}${row}`;
      values.push(sheet.cells.get(ref)?.value ?? '');
    }
    rows.push(values);
  }
  const text = rows.map((row) => row.map(escapeCsv).join(',')).join('\r\n');
  return new TextEncoder().encode(`\ufeff${text}`);
}

function escapeCsv(value: string): string {
  return /[",\r\n]/.test(value) ? `"${value.replace(/"/g, '""')}"` : value;
}

function columnName(value: number): string {
  let column = '';
  let current = value;
  while (current > 0) {
    const remainder = (current - 1) % 26;
    column = String.fromCharCode(65 + remainder) + column;
    current = Math.floor((current - 1) / 26);
  }
  return column;
}
