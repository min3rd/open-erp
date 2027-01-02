import { attr, descendants, findChild, parseXml, type XmlNode } from '../binary/xml';
import { pxToEmu } from './ppt-geometry';
import {
  addRelationship,
  ensureDefaultContentType,
  ensureOverride,
  ensurePresentationReady,
  nextPartNumber,
  nextShapeId,
  presentationRelId,
  rebuildSlideSpTree,
  relativePath,
  slideRelsPath,
} from './ppt-edit';
import { saveXlsx } from './xlsx-save';
import type {
  ExcelDocument,
  PptChartData,
  PptCustomShow,
  PptDocument,
  PptHeaderFooter,
  PptInkStroke,
  PptShape,
  PptSlide,
  PptSmartArtLayout,
  PptTheme,
} from './types';

const REL_PREFIX = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';
const DIAGRAM_TYPE = 'application/vnd.openxmlformats-officedocument.drawingml.diagramData+xml';
const CHART_TYPE = 'application/vnd.openxmlformats-officedocument.drawingml.chart+xml';
const XLSX_TYPE = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet';
const THEME_TYPE = 'application/vnd.openxmlformats-officedocument.theme+xml';
const INK_TYPE = 'application/xml';

export interface PptBuiltinIcon {
  id: string;
  label: string;
  category: 'business' | 'arrows' | 'status' | 'media';
  path: string;
}

export const PPT_BUILTIN_ICONS: readonly PptBuiltinIcon[] = [
  { id: 'star', label: 'Star', category: 'status', path: 'M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z' },
  { id: 'check', label: 'Check', category: 'status', path: 'M20 6L9 17l-5-5' },
  { id: 'alert', label: 'Alert', category: 'status', path: 'M12 9v4m0 4h.01M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z' },
  { id: 'target', label: 'Target', category: 'business', path: 'M12 2a10 10 0 100 20 10 10 0 000-20zm0 4a6 6 0 100 12 6 6 0 000-12zm0 4a2 2 0 100 4 2 2 0 000-4z' },
  { id: 'chart', label: 'Chart', category: 'business', path: 'M3 3v18h18M7 16v-5m5 5V8m5 8v-3' },
  { id: 'users', label: 'Team', category: 'business', path: 'M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2m8-10a4 4 0 100-8 4 4 0 000 8zm14 10v-2a4 4 0 00-3-3.87m-4-12a4 4 0 010 7.75' },
  { id: 'briefcase', label: 'Briefcase', category: 'business', path: 'M20 7H4a2 2 0 00-2 2v10a2 2 0 002 2h16a2 2 0 002-2V9a2 2 0 00-2-2zM16 7V5a2 2 0 00-2-2h-4a2 2 0 00-2 2v2' },
  { id: 'arrow-right', label: 'Arrow Right', category: 'arrows', path: 'M5 12h14m-6-6l6 6-6 6' },
  { id: 'arrow-up', label: 'Arrow Up', category: 'arrows', path: 'M12 19V5m-6 6l6-6 6 6' },
  { id: 'trend-up', label: 'Trend Up', category: 'arrows', path: 'M23 6l-9.5 9.5-5-5L1 18m16-12h6v6' },
  { id: 'globe', label: 'Globe', category: 'business', path: 'M12 2a10 10 0 100 20 10 10 0 000-20zm-10 10h20M12 2a15 15 0 010 20M12 2a15 15 0 000 20' },
  { id: 'lightbulb', label: 'Idea', category: 'status', path: 'M9 18h6m-5 4h4M12 2a7 7 0 00-4 12.74V17h8v-2.26A7 7 0 0012 2z' },
];

export const PPT_BUILTIN_THEMES: readonly PptTheme[] = [
  { id: 'office', name: 'Office', primary: '#1D4ED8', accent: '#0F766E', background: '#FFFFFF', text: '#1E293B', fontFamily: 'Calibri', secondaryColors: ['#D97706', '#DC2626', '#7C3AED'] },
  { id: 'facet', name: 'Facet', primary: '#0F766E', accent: '#0284C7', background: '#F8FAFC', text: '#0F172A', fontFamily: 'Segoe UI', secondaryColors: ['#84CC16', '#F59E0B', '#EC4899'] },
  { id: 'integral', name: 'Integral', primary: '#7C3AED', accent: '#2563EB', background: '#FFFFFF', text: '#1E1B4B', fontFamily: 'Arial', secondaryColors: ['#10B981', '#F97316', '#EF4444'] },
  { id: 'ion', name: 'Ion', primary: '#BE123C', accent: '#0E7490', background: '#FFFBFB', text: '#1F2937', fontFamily: 'Verdana', secondaryColors: ['#A16207', '#4338CA', '#15803D'] },
  { id: 'organic', name: 'Organic', primary: '#15803D', accent: '#B45309', background: '#FAFAF9', text: '#1C1917', fontFamily: 'Georgia', secondaryColors: ['#0369A1', '#7E22CE', '#DC2626'] },
  { id: 'slice', name: 'Slice', primary: '#0369A1', accent: '#EA580C', background: '#F1F5F9', text: '#0F172A', fontFamily: 'Trebuchet MS', secondaryColors: ['#16A34A', '#9333EA', '#E11D48'] },
  { id: 'dark-slate', name: 'Dark Slate', primary: '#38BDF8', accent: '#34D399', background: '#0F172A', text: '#F8FAFC', fontFamily: 'Segoe UI', secondaryColors: ['#FBBF24', '#F87171', '#A78BFA'] },
];

export const PPT_THEME_VARIANTS: ReadonlyArray<{ id: string; label: string; shift: 'default' | 'warm' | 'cool' | 'mono' }> = [
  { id: 'default', label: 'Default', shift: 'default' },
  { id: 'warm', label: 'Warm', shift: 'warm' },
  { id: 'cool', label: 'Cool', shift: 'cool' },
  { id: 'mono', label: 'Mono', shift: 'mono' },
];

function escapeXml(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function extensionFromMime(mime: string, fallback = 'png'): string {
  const m = mime.toLowerCase();
  if (m.includes('jpeg') || m.includes('jpg')) return 'jpg';
  if (m.includes('png')) return 'png';
  if (m.includes('gif')) return 'gif';
  if (m.includes('svg')) return 'svg';
  if (m.includes('webp')) return 'webp';
  if (m.includes('mp4')) return 'mp4';
  if (m.includes('webm')) return 'webm';
  if (m.includes('mpeg') || m.includes('mp3')) return 'mp3';
  if (m.includes('wav')) return 'wav';
  if (m.includes('ogg')) return 'ogg';
  return fallback;
}

export function insertPptPicture(
  doc: PptDocument,
  slideIndex: number,
  bytes: Uint8Array,
  mime: string,
  fileName: string,
  opts: Partial<PptShape> = {},
): PptShape | null {
  const slide = doc.slides[slideIndex];
  if (!slide) return null;
  ensurePresentationReady(doc);
  const ext = extensionFromMime(mime, fileName.split('.').pop()?.toLowerCase() || 'png');
  const num = nextPartNumber(doc, 'ppt/media/image', ext);
  const mediaPath = `ppt/media/image${num}.${ext}`;
  doc.packageEntries!.set(mediaPath, bytes);
  ensureDefaultContentType(doc.packageEntries!, ext, mime || `image/${ext}`);

  const relId = `rIdImg${num}`;
  addRelationship(doc, slideRelsPath(slide.path!), relId, `${REL_PREFIX}/image`, relativePath(slide.path!, mediaPath));

  const id = nextShapeId(slide);
  const width = opts.width ?? 420;
  const height = opts.height ?? 280;
  const x = opts.x ?? 180;
  const y = opts.y ?? 160;
  const picXml = parseXml(
    `<p:pic xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" `
    + `xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" `
    + `xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">`
    + `<p:nvPicPr><p:cNvPr id="${id}" name="${escapeXml(fileName)}" descr="${escapeXml(opts.alt ?? fileName)}"/>`
    + `<p:cNvPicPr/><p:nvPr/></p:nvPicPr>`
    + `<p:blipFill><a:blip r:embed="${relId}"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>`
    + `<p:spPr><a:xfrm><a:off x="${pxToEmu(x)}" y="${pxToEmu(y)}"/><a:ext cx="${pxToEmu(width)}" cy="${pxToEmu(height)}"/></a:xfrm>`
    + `<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:pic>`,
  );
  const shape: PptShape = {
    id,
    name: fileName,
    alt: opts.alt ?? fileName,
    kind: ext === 'svg' ? 'icon' : 'image',
    text: '',
    x,
    y,
    width,
    height,
    imagePath: mediaPath,
    xmlNode: findChild(picXml, 'p:pic') ?? picXml,
    zIndex: slide.shapes.length,
  };
  slide.shapes.push(shape);
  const spTree = findChild(findChild(slide.xmlRoot ?? null, 'p:cSld'), 'p:spTree');
  spTree?.children.push(shape.xmlNode!);
  return shape;
}

export function insertPptIcon(
  doc: PptDocument,
  slideIndex: number,
  iconId: string,
  color = '#1D4ED8',
  size = 96,
  alt?: string,
): PptShape | null {
  const icon = PPT_BUILTIN_ICONS.find((i) => i.id === iconId) ?? PPT_BUILTIN_ICONS[0];
  const svg = `<svg xmlns="http://www.w3.org/2006/svg" viewBox="0 0 24 24" width="${size}" height="${size}" fill="none" stroke="${color}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="${icon.path}"/></svg>`;
  const bytes = new TextEncoder().encode(svg);
  const shape = insertPptPicture(doc, slideIndex, bytes, 'image/svg+xml', `icon-${icon.id}.svg`, {
    width: size,
    height: size,
    x: 240,
    y: 220,
    alt: alt ?? icon.label,
  });
  if (shape) {
    shape.kind = 'icon';
    shape.shapeType = 'icon';
    shape.iconId = icon.id;
    shape.color = color;
    shape.svgMarkup = svg;
  }
  return shape;
}

export function insertPptTable(
  doc: PptDocument,
  slideIndex: number,
  rows = 3,
  cols = 3,
): PptShape | null {
  const slide = doc.slides[slideIndex];
  if (!slide) return null;
  ensurePresentationReady(doc);
  const safeRows = Math.max(1, Math.min(12, rows));
  const safeCols = Math.max(1, Math.min(8, cols));
  const tableRows = Array.from({ length: safeRows }, (_, r) =>
    Array.from({ length: safeCols }, (_, c) => (r === 0 ? `Header ${c + 1}` : `R${r}C${c + 1}`)));
  const id = nextShapeId(slide);
  const shape: PptShape = {
    id,
    name: `Table ${id}`,
    kind: 'table',
    tableRows,
    text: tableRows.map((r) => r.join(' | ')).join('\n'),
    x: 120,
    y: 180,
    width: Math.min(960, safeCols * 180),
    height: Math.min(420, safeRows * 56),
    zIndex: slide.shapes.length,
  };
  slide.shapes.push(shape);
  rebuildSlideSpTree(slide);
  return shape;
}

export function updatePptTableCell(
  slide: PptSlide,
  shapeId: string,
  rowIndex: number,
  colIndex: number,
  value: string,
): boolean {
  const shape = slide.shapes.find((s) => s.id === shapeId && s.kind === 'table');
  if (!shape?.tableRows?.[rowIndex] || colIndex < 0 || colIndex >= shape.tableRows[rowIndex].length) return false;
  shape.tableRows[rowIndex][colIndex] = value;
  shape.text = shape.tableRows.map((r) => r.join(' | ')).join('\n');
  rebuildSlideSpTree(slide);
  return true;
}

export function insertPptSmartArt(
  doc: PptDocument,
  slideIndex: number,
  layout: PptSmartArtLayout,
  items: string[],
  color = '#1D4ED8',
): PptShape | null {
  const slide = doc.slides[slideIndex];
  if (!slide) return null;
  ensurePresentationReady(doc);
  const cleanItems = items.map((s) => s.trim()).filter(Boolean);
  const nodeTexts = cleanItems.length ? cleanItems : ['Step 1', 'Step 2', 'Step 3'];
  const num = nextPartNumber(doc, 'ppt/diagrams/data');
  const diagramPath = `ppt/diagrams/data${num}.xml`;
  const diagramXmlStr = buildSmartArtDataXml(layout, nodeTexts);
  doc.packageEntries!.set(diagramPath, new TextEncoder().encode(diagramXmlStr));
  ensureOverride(doc.packageEntries!, `/${diagramPath}`, DIAGRAM_TYPE);
  const relId = `rIdDgm${num}`;
  addRelationship(doc, slideRelsPath(slide.path!), relId, `${REL_PREFIX}/diagramData`, relativePath(slide.path!, diagramPath));

  const diagramRoot = parseXml(diagramXmlStr);
  const smartArtNodes = descendants(diagramRoot, 'a:t').map((n) => ({ text: n.text, node: n }));
  const id = nextShapeId(slide);
  const frameNode = parseXml(
    `<p:graphicFrame xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" `
    + `xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" `
    + `xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" `
    + `xmlns:dgm="http://schemas.openxmlformats.org/drawingml/2006/diagram">`
    + `<p:nvGraphicFramePr><p:cNvPr id="${id}" name="SmartArt ${id}"/><p:cNvGraphicFramePr/><p:nvPr/></p:nvGraphicFramePr>`
    + `<p:xfrm><a:off x="${pxToEmu(120)}" y="${pxToEmu(180)}"/><a:ext cx="${pxToEmu(1040)}" cy="${pxToEmu(320)}"/></p:xfrm>`
    + `<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/diagram">`
    + `<dgm:relIds r:dm="${relId}"/></a:graphicData></a:graphic></p:graphicFrame>`,
  );
  const shape: PptShape = {
    id,
    name: `SmartArt ${id}`,
    kind: 'smartart',
    smartArtLayout: layout,
    smartArtColor: color,
    text: nodeTexts.join(' · '),
    x: 120,
    y: 180,
    width: 1040,
    height: 320,
    diagramPath,
    diagramRoot,
    smartArtNodes,
    xmlNode: findChild(frameNode, 'p:graphicFrame') ?? frameNode,
    zIndex: slide.shapes.length,
  };
  slide.shapes.push(shape);
  findChild(findChild(slide.xmlRoot ?? null, 'p:cSld'), 'p:spTree')?.children.push(shape.xmlNode!);
  return shape;
}

export function updatePptSmartArt(
  doc: PptDocument,
  shape: PptShape,
  layout: PptSmartArtLayout,
  items: string[],
  color?: string,
): boolean {
  if (shape.kind !== 'smartart') return false;
  const cleanItems = items.map((s) => s.trim()).filter(Boolean);
  if (!cleanItems.length) return false;
  shape.smartArtLayout = layout;
  if (color) shape.smartArtColor = color;
  const xmlStr = buildSmartArtDataXml(layout, cleanItems);
  const diagramRoot = parseXml(xmlStr);
  shape.diagramRoot = diagramRoot;
  shape.smartArtNodes = descendants(diagramRoot, 'a:t').map((n) => ({ text: n.text, node: n }));
  shape.text = cleanItems.join(' · ');
  if (shape.diagramPath && doc.packageEntries) {
    doc.packageEntries.set(shape.diagramPath, new TextEncoder().encode(xmlStr));
  }
  return true;
}

function buildSmartArtDataXml(layout: PptSmartArtLayout, items: string[]): string {
  const pts = items.map((text, idx) =>
    `<dgm:pt modelId="${idx + 1}"><dgm:t><a:p><a:r><a:t>${escapeXml(text)}</a:t></a:r></a:p></dgm:t></dgm:pt>`).join('');
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + `<dgm:dataModel xmlns:dgm="http://schemas.openxmlformats.org/drawingml/2006/diagram" `
    + `xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" layout="${layout}">`
    + `<dgm:ptLst>${pts}</dgm:ptLst></dgm:dataModel>`;
}

export async function insertPptChart(
  doc: PptDocument,
  slideIndex: number,
  spec: Omit<PptChartData, 'chartPath' | 'workbookPath'>,
): Promise<PptShape | null> {
  const slide = doc.slides[slideIndex];
  if (!slide) return null;
  ensurePresentationReady(doc);
  const num = nextPartNumber(doc, 'ppt/charts/chart');
  const chartPath = `ppt/charts/chart${num}.xml`;
  const workbookPath = `ppt/embeddings/Microsoft_Excel_Worksheet${num}.xlsx`;
  const chartData: PptChartData = { ...spec, chartPath, workbookPath };

  const chartXmlStr = buildChartXml(chartData);
  doc.packageEntries!.set(chartPath, new TextEncoder().encode(chartXmlStr));
  ensureOverride(doc.packageEntries!, `/${chartPath}`, CHART_TYPE);

  // Embed real minimal .xlsx workbook for PowerPoint compatibility
  const cells = new Map<string, { ref: string; row: number; col: number; value: string; type: 'string' | 'number' }>();
  cells.set('A1', { ref: 'A1', row: 1, col: 1, value: 'Category', type: 'string' });
  spec.series.forEach((s, sIdx) => {
    const col = sIdx + 2;
    const ref = `${colLetter(col)}1`;
    cells.set(ref, { ref, row: 1, col, value: s.label, type: 'string' });
  });
  spec.categories.forEach((cat, rIdx) => {
    const row = rIdx + 2;
    cells.set(`A${row}`, { ref: `A${row}`, row, col: 1, value: cat, type: 'string' });
    spec.series.forEach((s, sIdx) => {
      const col = sIdx + 2;
      const ref = `${colLetter(col)}${row}`;
      cells.set(ref, { ref, row, col, value: String(s.values[rIdx] ?? 0), type: 'number' });
    });
  });
  const wbDoc: ExcelDocument = {
    sheets: [{
      name: 'Sheet1',
      cells,
      maxRow: spec.categories.length + 1,
      maxCol: spec.series.length + 1,
      merges: [],
    }],
    warnings: [],
  };
  const xlsxBytes = await saveXlsx(wbDoc, null);
  doc.packageEntries!.set(workbookPath, xlsxBytes);
  ensureDefaultContentType(doc.packageEntries!, 'xlsx', XLSX_TYPE);
  addRelationship(doc, slideRelsPath(chartPath), 'rId1', `${REL_PREFIX}/package`, relativePath(chartPath, workbookPath));

  const relId = `rIdCht${num}`;
  addRelationship(doc, slideRelsPath(slide.path!), relId, `${REL_PREFIX}/chart`, relativePath(slide.path!, chartPath));

  const id = nextShapeId(slide);
  const frameNode = parseXml(
    `<p:graphicFrame xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" `
    + `xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" `
    + `xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" `
    + `xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart">`
    + `<p:nvGraphicFramePr><p:cNvPr id="${id}" name="Chart ${id}"/><p:cNvGraphicFramePr/><p:nvPr/></p:nvGraphicFramePr>`
    + `<p:xfrm><a:off x="${pxToEmu(180)}" y="${pxToEmu(140)}"/><a:ext cx="${pxToEmu(880)}" cy="${pxToEmu(440)}"/></p:xfrm>`
    + `<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart">`
    + `<c:chart r:id="${relId}"/></a:graphicData></a:graphic></p:graphicFrame>`,
  );
  const shape: PptShape = {
    id,
    name: `Chart ${id}`,
    kind: 'chart',
    chartData,
    text: spec.title ?? 'Chart',
    x: 180,
    y: 140,
    width: 880,
    height: 440,
    xmlNode: findChild(frameNode, 'p:graphicFrame') ?? frameNode,
    zIndex: slide.shapes.length,
  };
  slide.shapes.push(shape);
  findChild(findChild(slide.xmlRoot ?? null, 'p:cSld'), 'p:spTree')?.children.push(shape.xmlNode!);
  return shape;
}

export function updatePptChart(doc: PptDocument, shape: PptShape, patch: Partial<PptChartData>): boolean {
  if (shape.kind !== 'chart' || !shape.chartData) return false;
  shape.chartData = { ...shape.chartData, ...patch };
  shape.text = shape.chartData.title ?? 'Chart';
  if (shape.chartData.chartPath && doc.packageEntries) {
    doc.packageEntries.set(shape.chartData.chartPath, new TextEncoder().encode(buildChartXml(shape.chartData)));
  }
  return true;
}

function buildChartXml(data: PptChartData): string {
  const tag = data.type === 'line' ? 'c:lineChart'
    : data.type === 'pie' ? 'c:pieChart'
    : data.type === 'area' ? 'c:areaChart'
    : 'c:barChart';
  const dir = data.type === 'bar' ? 'bar' : 'col';
  const seriesXml = data.series.map((s, idx) => {
    const cats = data.categories.map((c, i) => `<c:pt idx="${i}"><c:v>${escapeXml(c)}</c:v></c:pt>`).join('');
    const vals = s.values.map((v, i) => `<c:pt idx="${i}"><c:v>${Number.isFinite(v) ? v : 0}</c:v></c:pt>`).join('');
    const clr = (s.color || '#2563EB').replace('#', '').toUpperCase();
    return `<c:ser><c:idx val="${idx}"/><c:order val="${idx}"/>`
      + `<c:tx><c:v>${escapeXml(s.label)}</c:v></c:tx>`
      + `<c:spPr><a:solidFill><a:srgbClr val="${clr}"/></a:solidFill></c:spPr>`
      + `<c:cat><c:strLit><c:ptCount val="${data.categories.length}"/>${cats}</c:strLit></c:cat>`
      + `<c:val><c:numLit><c:ptCount val="${s.values.length}"/>${vals}</c:numLit></c:val></c:ser>`;
  }).join('');
  const titleXml = data.title
    ? `<c:title><c:tx><c:rich><a:bodyPr/><a:lstStyle/><a:p><a:r><a:t>${escapeXml(data.title)}</a:t></a:r></a:p></c:rich></c:tx></c:title>`
    : '';
  const legendXml = data.showLegend !== false ? '<c:legend><c:legendPos val="b"/></c:legend>' : '';
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart" '
    + 'xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" '
    + 'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">'
    + `<c:chart>${titleXml}<c:plotArea><${tag}>`
    + (tag === 'c:barChart' ? `<c:barDir val="${dir}"/>` : '')
    + `${seriesXml}</${tag}></c:plotArea>${legendXml}</c:chart></c:chartSpace>`;
}

export function insertPptMedia(
  doc: PptDocument,
  slideIndex: number,
  kind: 'video' | 'audio',
  bytes: Uint8Array,
  mime: string,
  fileName: string,
): PptShape | null {
  const slide = doc.slides[slideIndex];
  if (!slide) return null;
  ensurePresentationReady(doc);
  const ext = extensionFromMime(mime, kind === 'video' ? 'mp4' : 'mp3');
  const num = nextPartNumber(doc, `ppt/media/${kind}`, ext);
  const mediaPath = `ppt/media/${kind}${num}.${ext}`;
  doc.packageEntries!.set(mediaPath, bytes);
  ensureDefaultContentType(doc.packageEntries!, ext, mime || (kind === 'video' ? 'video/mp4' : 'audio/mpeg'));
  const relId = `rIdMed${num}`;
  addRelationship(doc, slideRelsPath(slide.path!), relId, `${REL_PREFIX}/${kind}`, relativePath(slide.path!, mediaPath));

  const id = nextShapeId(slide);
  const width = kind === 'video' ? 480 : 320;
  const height = kind === 'video' ? 270 : 64;
  const tag = kind === 'video' ? 'a:videoFile' : 'a:audioFile';
  const picXml = parseXml(
    `<p:pic xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" `
    + `xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" `
    + `xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">`
    + `<p:nvPicPr><p:cNvPr id="${id}" name="${escapeXml(fileName)}"/>`
    + `<p:cNvPicPr/><p:nvPr><${tag} r:link="${relId}"/></p:nvPr></p:nvPicPr>`
    + `<p:blipFill><a:stretch><a:fillRect/></a:stretch></p:blipFill>`
    + `<p:spPr><a:xfrm><a:off x="${pxToEmu(200)}" y="${pxToEmu(180)}"/><a:ext cx="${pxToEmu(width)}" cy="${pxToEmu(height)}"/></a:xfrm>`
    + `<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr></p:pic>`,
  );
  const shape: PptShape = {
    id,
    name: fileName,
    kind,
    text: kind === 'video' ? '[video]' : '[audio]',
    x: 200,
    y: 180,
    width,
    height,
    mediaPath,
    xmlNode: findChild(picXml, 'p:pic') ?? picXml,
    zIndex: slide.shapes.length,
  };
  slide.shapes.push(shape);
  findChild(findChild(slide.xmlRoot ?? null, 'p:cSld'), 'p:spTree')?.children.push(shape.xmlNode!);
  return shape;
}

export function setPptShapeLink(doc: PptDocument, slideIndex: number, shapeId: string, link: string): boolean {
  const slide = doc.slides[slideIndex];
  const shape = slide?.shapes.find((s) => s.id === shapeId);
  if (!slide || !shape) return false;
  ensurePresentationReady(doc);
  shape.link = link.trim() || undefined;
  if (shape.xmlNode) {
    const cNvPr = descendants(shape.xmlNode, 'p:cNvPr')[0];
    if (cNvPr) {
      cNvPr.children = cNvPr.children.filter((c) => c.name !== 'a:hlinkClick');
      if (shape.link) {
        const relId = `rIdLnk${shape.id}`;
        addRelationship(doc, slideRelsPath(slide.path!), relId, `${REL_PREFIX}/hyperlink`, shape.link);
        cNvPr.children.push({ name: 'a:hlinkClick', attrs: { 'r:id': relId }, text: '', children: [] });
      }
    }
  }
  return true;
}

export function applyPptTheme(doc: PptDocument, themeId: string, variantId = 'default'): PptTheme | null {
  const base = PPT_BUILTIN_THEMES.find((t) => t.id === themeId);
  if (!base) return null;
  ensurePresentationReady(doc);
  const variant = variantId === 'warm'
    ? { primary: '#C2410C', accent: '#CA8A04' }
    : variantId === 'cool'
      ? { primary: '#0369A1', accent: '#4F46E5' }
      : variantId === 'mono'
        ? { primary: '#334155', accent: '#64748B' }
        : { primary: base.primary, accent: base.accent };
  const applied: PptTheme = { ...base, ...variant, variantId };
  doc.theme = applied;

  const themeXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + `<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="${escapeXml(applied.name)}">`
    + '<a:themeElements>'
    + `<a:clrScheme name="${escapeXml(applied.name)}">`
    + `<a:dk1><a:srgbClr val="${applied.text.replace('#', '')}"/></a:dk1>`
    + `<a:lt1><a:srgbClr val="${applied.background.replace('#', '')}"/></a:lt1>`
    + `<a:accent1><a:srgbClr val="${applied.primary.replace('#', '')}"/></a:accent1>`
    + `<a:accent2><a:srgbClr val="${applied.accent.replace('#', '')}"/></a:accent2>`
    + '</a:clrScheme>'
    + `<a:fontScheme name="${escapeXml(applied.fontFamily)}">`
    + `<a:majorFont><a:latin typeface="${escapeXml(applied.fontFamily)}"/></a:majorFont>`
    + `<a:minorFont><a:latin typeface="${escapeXml(applied.fontFamily)}"/></a:minorFont>`
    + '</a:fontScheme><a:fmtScheme name="Office"/></a:themeElements></a:theme>';
  doc.packageEntries!.set('ppt/theme/theme1.xml', new TextEncoder().encode(themeXml));
  ensureOverride(doc.packageEntries!, '/ppt/theme/theme1.xml', THEME_TYPE);

  for (const slide of doc.slides) {
    slide.background = applied.background;
    delete slide.backgroundGradient;
    for (const s of slide.shapes) {
      if ((s.kind ?? 'text') === 'text') {
        s.fontFamily = applied.fontFamily;
        s.color = applied.text;
      } else if (s.kind === 'shape') {
        s.fill = applied.primary;
      }
    }
    rebuildSlideSpTree(slide);
  }
  return applied;
}

export function setSlideBackgroundGradient(doc: PptDocument, slideIndex: number, startColor: string, endColor: string): boolean {
  const slide = doc.slides[slideIndex];
  if (!slide) return false;
  ensurePresentationReady(doc);
  const c1 = startColor.replace('#', '').toUpperCase();
  const c2 = endColor.replace('#', '').toUpperCase();
  slide.backgroundGradient = `linear-gradient(135deg, #${c1} 0%, #${c2} 100%)`;
  delete slide.backgroundImagePath;
  const cSld = findChild(slide.xmlRoot ?? null, 'p:cSld');
  if (cSld) {
    cSld.children = cSld.children.filter((c) => c.name !== 'p:bg');
    cSld.children.unshift(parseXml(
      `<p:bg xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">`
      + `<p:bgPr><a:gradFill><a:gsLst>`
      + `<a:gs pos="0"><a:srgbClr val="${c1}"/></a:gs>`
      + `<a:gs pos="100000"><a:srgbClr val="${c2}"/></a:gs>`
      + `</a:gsLst><a:lin ang="2700000" scaled="1"/></a:gradFill><a:effectLst/></p:bgPr></p:bg>`,
    ).children[0]);
  }
  return true;
}

export function applyPptHeaderFooter(doc: PptDocument, slideIndex: number, opts: PptHeaderFooter, applyAll = false): void {
  ensurePresentationReady(doc);
  doc.headerFooter = { ...opts };
  const targets = applyAll ? doc.slides : [doc.slides[slideIndex]].filter(Boolean);
  targets.forEach((slide) => {
    slide.headerFooter = { ...opts };
    if (!slide.xmlRoot) return;
    slide.xmlRoot.children = slide.xmlRoot.children.filter((c) => c.name !== 'p:hf');
    slide.xmlRoot.children.push({
      name: 'p:hf',
      attrs: {
        dt: opts.showDate ? '1' : '0',
        ftr: opts.showFooter ? '1' : '0',
        sldNum: opts.showSlideNumber ? '1' : '0',
      },
      text: '',
      children: [],
    });
  });
}

export function saveCustomShow(doc: PptDocument, name: string, slideIndexes: number[]): PptCustomShow {
  ensurePresentationReady(doc);
  const cleanName = name.trim() || 'Custom Show';
  const validIndexes = [...new Set(slideIndexes.filter((i) => i >= 0 && i < doc.slides.length))];
  const list = doc.customShows ?? [];
  const id = list.reduce((m, s) => Math.max(m, s.id), 0) + 1;
  const show: PptCustomShow = { id, name: cleanName, slideIndexes: validIndexes.length ? validIndexes : [0] };
  list.push(show);
  doc.customShows = list;
  syncCustomShowsXml(doc);
  return show;
}

export function deleteCustomShow(doc: PptDocument, showId: number): boolean {
  if (!doc.customShows) return false;
  const before = doc.customShows.length;
  doc.customShows = doc.customShows.filter((s) => s.id !== showId);
  if (doc.customShows.length !== before) {
    syncCustomShowsXml(doc);
    return true;
  }
  return false;
}

function syncCustomShowsXml(doc: PptDocument): void {
  const root = doc.presentationRoot;
  if (!root) return;
  root.children = root.children.filter((c) => c.name !== 'p:custShowLst');
  if (!doc.customShows?.length) return;
  const showsXml = doc.customShows.map((show) => {
    const slds = show.slideIndexes.map((idx) => {
      const rId = presentationRelId(doc, doc.slides[idx]?.path) ?? `rId${idx + 1}`;
      return `<p:sld r:id="${rId}"/>`;
    }).join('');
    return `<p:custShow name="${escapeXml(show.name)}" id="${show.id}"><p:sldLst>${slds}</p:sldLst></p:custShow>`;
  }).join('');
  const node = findChild(parseXml(
    `<p:custShowLst xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" `
    + `xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">${showsXml}</p:custShowLst>`,
  ), 'p:custShowLst');
  if (node) root.children.push(node);
}

export function addSlideInkStroke(doc: PptDocument, slideIndex: number, stroke: PptInkStroke): boolean {
  const slide = doc.slides[slideIndex];
  if (!slide || !stroke.points.length) return false;
  ensurePresentationReady(doc);
  const strokes = [...(slide.inkStrokes ?? []), stroke];
  slide.inkStrokes = strokes;
  persistSlideInk(doc, slide);
  return true;
}

export function eraseSlideInkAt(doc: PptDocument, slideIndex: number, x: number, y: number, radius = 24): number {
  const slide = doc.slides[slideIndex];
  if (!slide?.inkStrokes?.length) return 0;
  const before = slide.inkStrokes.length;
  slide.inkStrokes = slide.inkStrokes.filter((stroke) =>
    !stroke.points.some((p) => Math.hypot(p.x - x, p.y - y) <= radius));
  const removed = before - slide.inkStrokes.length;
  if (removed > 0) persistSlideInk(doc, slide);
  return removed;
}

export function clearSlideInk(doc: PptDocument, slideIndex: number): void {
  const slide = doc.slides[slideIndex];
  if (!slide) return;
  slide.inkStrokes = [];
  if (slide.inkPath) persistSlideInk(doc, slide);
}

function persistSlideInk(doc: PptDocument, slide: PptDocument['slides'][number]): void {
  const entries = doc.packageEntries;
  if (!entries || !slide.path) return;
  if (!slide.inkPath) {
    const n = nextPartNumber(doc, 'ppt/ink/inkSlide');
    slide.inkPath = `ppt/ink/inkSlide${n}.xml`;
    addRelationship(doc, slideRelsPath(slide.path), 'rIdInk', `${REL_PREFIX}/ink`, relativePath(slide.path, slide.inkPath));
    ensureOverride(entries, `/${slide.inkPath}`, INK_TYPE);
  }
  const xml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<ink xmlns="urn:open-office-webapp:ppt-ink">'
    + (slide.inkStrokes ?? []).map((s) => {
      const pts = s.points.map((p) => `${Math.round(p.x)},${Math.round(p.y)}`).join(' ');
      return `<stroke id="${escapeXml(s.id)}" tool="${s.tool}" color="${escapeXml(s.color)}" width="${s.width}" points="${pts}"/>`;
    }).join('')
    + '</ink>';
  entries.set(slide.inkPath, new TextEncoder().encode(xml));
}

export interface PptFindMatch {
  slideIndex: number;
  shapeId: string;
  shapeName: string;
  snippet: string;
  count: number;
}

export function findInPpt(doc: PptDocument, query: string, caseSensitive = false): PptFindMatch[] {
  const q = query.trim();
  if (!q) return [];
  const needle = caseSensitive ? q : q.toLowerCase();
  const out: PptFindMatch[] = [];
  doc.slides.forEach((slide, slideIndex) => {
    for (const shape of slide.shapes) {
      const haystack = shape.text ?? '';
      const norm = caseSensitive ? haystack : haystack.toLowerCase();
      if (!norm.includes(needle)) continue;
      let count = 0;
      let pos = 0;
      while ((pos = norm.indexOf(needle, pos)) >= 0) { count++; pos += needle.length; }
      const first = norm.indexOf(needle);
      const snippet = haystack.slice(Math.max(0, first - 16), Math.min(haystack.length, first + q.length + 24));
      out.push({
        slideIndex,
        shapeId: shape.id,
        shapeName: shape.name ?? shape.id,
        snippet,
        count,
      });
    }
  });
  return out;
}

export function replaceInPpt(doc: PptDocument, query: string, replacement: string, caseSensitive = false): number {
  const q = query.trim();
  if (!q) return 0;
  const flags = caseSensitive ? 'g' : 'gi';
  const re = new RegExp(q.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), flags);
  let replaced = 0;
  for (const slide of doc.slides) {
    let changed = false;
    for (const shape of slide.shapes) {
      if (!shape.text) continue;
      const matches = shape.text.match(re);
      if (matches?.length) {
        shape.text = shape.text.replace(re, replacement);
        if (shape.textNode) shape.textNode.text = shape.text;
        replaced += matches.length;
        changed = true;
      }
    }
    if (changed) rebuildSlideSpTree(slide);
  }
  return replaced;
}

export interface PptAccessibilityIssue {
  slideIndex: number;
  shapeId?: string;
  code: 'MISSING_SLIDE_TITLE' | 'MISSING_ALT_TEXT' | 'EMPTY_SLIDE';
  message: string;
}

export function checkPptAccessibility(doc: PptDocument): PptAccessibilityIssue[] {
  const issues: PptAccessibilityIssue[] = [];
  doc.slides.forEach((slide, slideIndex) => {
    if (!slide.shapes.length) {
      issues.push({ slideIndex, code: 'EMPTY_SLIDE', message: `Slide ${slideIndex + 1} has no content` });
      return;
    }
    const hasTitle = slide.shapes.some((s) =>
      (s.kind ?? 'text') === 'text' && s.text.trim().length > 0 && ((s.fontSizePt ?? 16) >= 24 || /title/i.test(s.name ?? '')));
    if (!hasTitle) {
      issues.push({ slideIndex, code: 'MISSING_SLIDE_TITLE', message: `Slide ${slideIndex + 1} is missing a title` });
    }
    for (const shape of slide.shapes) {
      if ((shape.kind === 'image' || shape.kind === 'chart' || shape.kind === 'smartart') && !shape.alt?.trim()) {
        issues.push({
          slideIndex,
          shapeId: shape.id,
          code: 'MISSING_ALT_TEXT',
          message: `Slide ${slideIndex + 1}: "${shape.name ?? shape.id}" is missing alt text`,
        });
      }
    }
  });
  return issues;
}

const PPT_SPELL_MAP: Record<string, string> = {
  teh: 'the', recieve: 'receive', adress: 'address', occured: 'occurred',
  seperate: 'separate', definately: 'definitely', enviroment: 'environment',
  goverment: 'government', recomend: 'recommend', succesful: 'successful',
  'chương trinh': 'chương trình', 'tài liêu': 'tài liệu', 'báo cao': 'báo cáo',
  'dữ liêu': 'dữ liệu', 'hệ thông': 'hệ thống', 'công nghê': 'công nghệ',
};

export interface PptSpellIssue {
  slideIndex: number;
  shapeId: string;
  word: string;
  suggestion: string;
}

export function checkPptSpelling(doc: PptDocument): PptSpellIssue[] {
  const issues: PptSpellIssue[] = [];
  doc.slides.forEach((slide, slideIndex) => {
    for (const shape of slide.shapes) {
      const text = shape.text ?? '';
      if (!text) continue;
      const lower = text.toLowerCase();
      for (const [bad, good] of Object.entries(PPT_SPELL_MAP)) {
        const re = bad.includes(' ')
          ? new RegExp(bad, 'i')
          : new RegExp(`\\b${bad}\\b`, 'i');
        if (re.test(lower)) {
          issues.push({ slideIndex, shapeId: shape.id, word: bad, suggestion: good });
        }
      }
    }
  });
  return issues;
}

function colLetter(col: number): string {
  let n = col;
  let s = '';
  while (n > 0) {
    const r = (n - 1) % 26;
    s = String.fromCharCode(65 + r) + s;
    n = Math.floor((n - 1) / 26);
  }
  return s;
}
