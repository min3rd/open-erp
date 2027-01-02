import { attr, descendants, findChild, findChildren, parseXml, textOf, type XmlNode } from '../binary/xml';
import { readZip, type ZipArchive } from '../binary/zip';
import type { ChartType } from './chart';
import { parseAnimations, parseTransition, hasUnknownEffect } from './ppt-effects';
import { emuToPx, PPT_EMU_PER_PX } from './ppt-geometry';
import type {
  PptChartData,
  PptComment,
  PptCustomShow,
  PptDocument,
  PptHeaderFooter,
  PptInkStroke,
  PptLayoutInfo,
  PptMasterInfo,
  PptShape,
  PptShapeType,
  PptSlide,
  PptTheme,
} from './types';

export async function parsePptx(buffer: ArrayBuffer | Uint8Array): Promise<PptDocument> {
  let zip: ZipArchive;
  try {
    zip = await readZip(buffer);
  } catch {
    throw new Error('OFFICE_PPTX_PARSE_FAILED');
  }
  const presentationBytes = zip.entries.get('ppt/presentation.xml');
  if (!presentationBytes) throw new Error('OFFICE_PPTX_PARSE_FAILED');
  let presentation: XmlNode;
  try {
    presentation = parseXml(new TextDecoder('utf-8').decode(presentationBytes));
  } catch {
    throw new Error('OFFICE_PPTX_PARSE_FAILED');
  }
  const root = findChild(presentation, 'p:presentation') ?? presentation;
  const relsRaw = zip.entries.get('ppt/_rels/presentation.xml.rels')
    ? new TextDecoder('utf-8').decode(zip.entries.get('ppt/_rels/presentation.xml.rels'))
    : '';
  const rels = parseRelations(zip.entries.get('ppt/_rels/presentation.xml.rels'));
  const sizeNode = findChild(root, 'p:sldSz');
  const width = emuToPx(Number(attr(sizeNode, 'cx') ?? 12192000));
  const height = emuToPx(Number(attr(sizeNode, 'cy') ?? 6858000));
  const slideIds = findChildren(findChild(root, 'p:sldIdLst'), 'p:sldId');
  const slides: PptSlide[] = [];
  const warnings: string[] = [];

  const theme = parseTheme(zip);
  const masters = parseMasters(zip);
  const layouts = parseLayouts(zip);
  const customShows = parseCustomShows(root, slideIds);

  for (const [index, slideId] of slideIds.entries()) {
    const relId = attr(slideId, 'r:id');
    const target = relId ? rels.get(relId) : undefined;
    const path = target ? normalizeTarget(target) : `ppt/slides/slide${index + 1}.xml`;
    const bytes = zip.entries.get(path);
    if (!bytes) {
      warnings.push('OFFICE_SLIDE_RENDER_PARTIAL');
      slides.push({ index: index + 1, shapes: [], path });
      continue;
    }
    try {
      const slideRels = parseRelations(zip.entries.get(relsPath(path)));
      const slide = parseSlide(index + 1, bytes, path, zip, slideRels, warnings);
      slides.push(slide);
    } catch {
      warnings.push('OFFICE_SLIDE_RENDER_PARTIAL');
      slides.push({ index: index + 1, shapes: [], path });
    }
  }

  if (slides.length === 0) slides.push({ index: 1, shapes: [] });
  const uniqueWarnings = unique(warnings);
  return {
    slides,
    width,
    height,
    warnings: uniqueWarnings,
    theme,
    masters,
    layouts,
    customShows,
    packageEntries: zip.entries,
    presentationRoot: root,
    presentationRelsRaw: relsRaw,
    presentationRels: rels,
    removedParts: new Set(),
  };
}

function parseSlide(
  index: number,
  bytes: Uint8Array,
  path: string,
  zip: ZipArchive,
  rels: Map<string, string>,
  warnings: string[],
): PptSlide {
  const doc = parseXml(new TextDecoder('utf-8').decode(bytes));
  const root = findChild(doc, 'p:sld') ?? doc;
  const tree = findChild(root, 'p:cSld');
  const spTree = findChild(tree, 'p:spTree');
  const shapes: PptShape[] = [];

  if (spTree) {
    let z = 0;
    for (const child of spTree.children) {
      if (child.name === 'p:sp') {
        const shape = parseShape(child, rels);
        if (shape) { shape.zIndex = z++; shapes.push(shape); }
      } else if (child.name === 'p:pic') {
        const pic = parsePicture(child, rels, path);
        pic.zIndex = z++;
        shapes.push(pic);
      } else if (child.name === 'p:cxnSp') {
        const line = parseConnector(child);
        if (line) { line.zIndex = z++; shapes.push(line); }
      } else if (child.name === 'p:grpSp') {
        const group = parseGroup(child, rels, path);
        if (group) { group.zIndex = z++; shapes.push(group); }
      } else if (child.name === 'p:graphicFrame') {
        const frame = parseGraphicFrame(child, rels, zip, path);
        if (frame) { frame.zIndex = z++; shapes.push(frame); }
      }
    }
  }

  const relsPathValue = relsPath(path);
  const notesPath = findRelationshipTarget(zip, relsPathValue, '/notesSlide');
  const commentsPath = findRelationshipTarget(zip, relsPathValue, '/comments');
  const layoutPath = findRelationshipTarget(zip, relsPathValue, '/slideLayout');
  const inkPath = findRelationshipTarget(zip, relsPathValue, '/ink')
    ?? findRelationshipTarget(zip, relsPathValue, '/inkSlide');
  const notes = notesPath ? notesText(zip, notesPath) : undefined;
  const comments = commentsPath ? parseComments(zip, commentsPath) : undefined;
  const inkStrokes = inkPath ? parseInkPart(zip, inkPath) : undefined;

  const backgroundNode = findChild(tree, 'p:bg');
  const bgPr = findChild(backgroundNode, 'p:bgPr');
  const bgSolidClr = attr(descendants(findChild(bgPr, 'a:solidFill') ?? backgroundNode, 'a:srgbClr')[0], 'val');
  const gradFill = findChild(bgPr, 'a:gradFill');
  let backgroundGradient: string | undefined;
  if (gradFill) {
    const stops = descendants(gradFill, 'a:gs')
      .map((gs) => {
        const pos = Math.round(Number(attr(gs, 'pos') ?? 0) / 1000);
        const clr = attr(descendants(gs, 'a:srgbClr')[0], 'val');
        return clr ? `#${clr.toUpperCase()} ${pos}%` : '';
      })
      .filter(Boolean);
    if (stops.length >= 2) backgroundGradient = `linear-gradient(135deg, ${stops.join(', ')})`;
  }
  const bgBlip = attr(descendants(findChild(bgPr, 'a:blipFill'), 'a:blip')[0], 'r:embed');
  const bgImgTarget = bgBlip ? rels.get(bgBlip) : undefined;
  const backgroundImagePath = bgImgTarget ? resolvePart(path, bgImgTarget) : undefined;

  const layoutName = layoutPath ? slideLayoutName(zip, layoutPath) : undefined;
  const hfNode = findChild(root, 'p:hf');
  const headerFooter: PptHeaderFooter | undefined = hfNode ? {
    showDate: attr(hfNode, 'dt') !== '0',
    showFooter: attr(hfNode, 'ftr') !== '0',
    showSlideNumber: attr(hfNode, 'sldNum') !== '0',
  } : undefined;

  if (hasUnknownEffect(root)) {
    warnings.push('OFFICE_EFFECT_PARTIAL');
  }

  return {
    index,
    shapes,
    path,
    xmlRoot: root,
    transition: parseTransition(root),
    animations: parseAnimations(root),
    hidden: attr(root, 'show') === '0',
    notes,
    notesPath: notesPath ?? undefined,
    comments,
    commentsPath: commentsPath ?? undefined,
    background: bgSolidClr ? `#${bgSolidClr.toUpperCase()}` : undefined,
    backgroundGradient,
    backgroundImagePath,
    layoutPath: layoutPath ?? undefined,
    layoutName,
    headerFooter,
    inkStrokes,
    inkPath: inkPath ?? undefined,
  };
}

function parsePicture(node: XmlNode, rels: Map<string, string>, basePart: string): PptShape {
  const props = findChild(node, 'p:spPr');
  const xfrm = findChild(props, 'a:xfrm');
  const off = findChild(xfrm, 'a:off');
  const ext = findChild(xfrm, 'a:ext');
  const rotRaw = Number(attr(xfrm, 'rot') ?? 0);
  const cNvPr = findChild(findChild(node, 'p:nvPicPr'), 'p:cNvPr');
  const video = findChild(findChild(findChild(node, 'p:nvPicPr'), 'p:nvPr'), 'a:videoFile');
  const audio = findChild(findChild(findChild(node, 'p:nvPicPr'), 'p:nvPr'), 'a:audioFile');
  const link = attr(video ?? audio, 'r:link');
  const mediaTarget = link ? rels.get(link) : undefined;
  const blip = findChild(findChild(node, 'p:blipFill'), 'a:blip');
  const embed = attr(blip, 'r:embed');
  const imgTarget = embed ? rels.get(embed) : undefined;
  const resolvedImg = imgTarget ? resolvePart(basePart, imgTarget) : undefined;
  const hlink = findChild(cNvPr, 'a:hlinkClick');
  const hlinkId = attr(hlink, 'r:id');
  const hlinkTarget = hlinkId ? rels.get(hlinkId) : undefined;
  const isSvgIcon = resolvedImg?.toLowerCase().endsWith('.svg');
  const kind: PptShape['kind'] = video ? 'video' : audio ? 'audio' : isSvgIcon ? 'icon' : 'image';
  return {
    id: attr(cNvPr, 'id') ?? `pic-${Math.random().toString(36).slice(2)}`,
    name: attr(cNvPr, 'name'),
    alt: attr(cNvPr, 'descr') ?? undefined,
    hidden: attr(cNvPr, 'hidden') === '1',
    text: kind === 'video' ? '[video]' : kind === 'audio' ? '[audio]' : kind === 'icon' ? '[icon]' : '',
    x: emuToPx(Number(attr(off, 'x') ?? 0)),
    y: emuToPx(Number(attr(off, 'y') ?? 0)),
    width: emuToPx(Number(attr(ext, 'cx') ?? 0)),
    height: emuToPx(Number(attr(ext, 'cy') ?? 0)),
    rotation: rotRaw ? Math.round(rotRaw / 60000) : undefined,
    kind,
    link: hlinkTarget,
    mediaPath: mediaTarget ? resolvePart(basePart, mediaTarget) : undefined,
    imagePath: !video && !audio ? resolvedImg : undefined,
    xmlNode: node,
  };
}

function parseConnector(node: XmlNode): PptShape | null {
  const spPr = findChild(node, 'p:spPr');
  const xfrm = findChild(spPr, 'a:xfrm');
  const off = findChild(xfrm, 'a:off');
  const ext = findChild(xfrm, 'a:ext');
  const cNvPr = findChild(findChild(node, 'p:nvCxnSpPr'), 'p:cNvPr');
  const ln = findChild(spPr, 'a:ln');
  const strokeClr = attr(descendants(findChild(ln, 'a:solidFill'), 'a:srgbClr')[0], 'val');
  const strokeW = attr(ln, 'w');
  const tailEnd = findChild(ln, 'a:tailEnd');
  const isArrow = attr(tailEnd, 'type') === 'triangle' || attr(tailEnd, 'type') === 'arrow';
  const rotRaw = Number(attr(xfrm, 'rot') ?? 0);
  return {
    id: attr(cNvPr, 'id') ?? `cxn-${Math.random().toString(36).slice(2)}`,
    name: attr(cNvPr, 'name'),
    alt: attr(cNvPr, 'descr') ?? undefined,
    hidden: attr(cNvPr, 'hidden') === '1',
    text: '',
    kind: 'line',
    shapeType: isArrow ? 'arrow' : 'line',
    x: emuToPx(Number(attr(off, 'x') ?? 0)),
    y: emuToPx(Number(attr(off, 'y') ?? 0)),
    width: Math.max(12, emuToPx(Number(attr(ext, 'cx') ?? 0))),
    height: Math.max(4, emuToPx(Number(attr(ext, 'cy') ?? 0))),
    rotation: rotRaw ? Math.round(rotRaw / 60000) : undefined,
    stroke: strokeClr ? `#${strokeClr.toUpperCase()}` : '#334155',
    strokeWidth: strokeW ? Math.max(1, Math.round(Number(strokeW) / 12700)) : 2,
    xmlNode: node,
  };
}

function parseGroup(node: XmlNode, rels: Map<string, string>, basePart: string): PptShape | null {
  const cNvPr = findChild(findChild(node, 'p:nvGrpSpPr'), 'p:cNvPr');
  const grpSpPr = findChild(node, 'p:grpSpPr');
  const xfrm = findChild(grpSpPr, 'a:xfrm');
  const off = findChild(xfrm, 'a:off');
  const ext = findChild(xfrm, 'a:ext');
  const chOff = findChild(xfrm, 'a:chOff');
  const chExt = findChild(xfrm, 'a:chExt');
  const rotRaw = Number(attr(xfrm, 'rot') ?? 0);
  const children: PptShape[] = [];
  for (const child of node.children) {
    if (child.name === 'p:sp') {
      const s = parseShape(child, rels);
      if (s) children.push(s);
    } else if (child.name === 'p:pic') {
      children.push(parsePicture(child, rels, basePart));
    } else if (child.name === 'p:cxnSp') {
      const c = parseConnector(child);
      if (c) children.push(c);
    } else if (child.name === 'p:grpSp') {
      const g = parseGroup(child, rels, basePart);
      if (g) children.push(g);
    }
  }
  const gx = emuToPx(Number(attr(off, 'x') ?? 0));
  const gy = emuToPx(Number(attr(off, 'y') ?? 0));
  const gw = emuToPx(Number(attr(ext, 'cx') ?? 0));
  const gh = emuToPx(Number(attr(ext, 'cy') ?? 0));
  const cox = emuToPx(Number(attr(chOff, 'x') ?? 0));
  const coy = emuToPx(Number(attr(chOff, 'y') ?? 0));
  const cw = emuToPx(Number(attr(chExt, 'cx') ?? 0)) || gw || 1;
  const ch = emuToPx(Number(attr(chExt, 'cy') ?? 0)) || gh || 1;
  const scaleX = gw > 0 ? gw / cw : 1;
  const scaleY = gh > 0 ? gh / ch : 1;
  for (const child of children) {
    child.x = Math.round((child.x - cox) * scaleX);
    child.y = Math.round((child.y - coy) * scaleY);
    child.width = Math.max(8, Math.round(child.width * scaleX));
    child.height = Math.max(8, Math.round(child.height * scaleY));
  }
  return {
    id: attr(cNvPr, 'id') ?? `grp-${Math.random().toString(36).slice(2)}`,
    name: attr(cNvPr, 'name'),
    alt: attr(cNvPr, 'descr') ?? undefined,
    hidden: attr(cNvPr, 'hidden') === '1',
    kind: 'group',
    text: children.map((c) => c.text).filter(Boolean).join(' '),
    x: gx,
    y: gy,
    width: gw || Math.max(40, ...children.map((c) => c.x + c.width)),
    height: gh || Math.max(40, ...children.map((c) => c.y + c.height)),
    rotation: rotRaw ? Math.round(rotRaw / 60000) : undefined,
    children,
    xmlNode: node,
  };
}

function parseGraphicFrame(node: XmlNode, rels: Map<string, string>, zip: ZipArchive, basePart: string): PptShape | null {
  const xfrm = findChild(node, 'p:xfrm');
  const off = findChild(xfrm, 'a:off');
  const ext = findChild(xfrm, 'a:ext');
  const cNvPr = findChild(findChild(node, 'p:nvGraphicFramePr'), 'p:cNvPr');
  const data = findChild(findChild(node, 'a:graphic'), 'a:graphicData');
  if (!data) return null;
  const base: PptShape = {
    id: attr(cNvPr, 'id') ?? `frame-${Math.random().toString(36).slice(2)}`,
    name: attr(cNvPr, 'name'),
    alt: attr(cNvPr, 'descr') ?? undefined,
    hidden: attr(cNvPr, 'hidden') === '1',
    text: '[graphic]',
    x: emuToPx(Number(attr(off, 'x') ?? 0)),
    y: emuToPx(Number(attr(off, 'y') ?? 0)),
    width: emuToPx(Number(attr(ext, 'cx') ?? 0)),
    height: emuToPx(Number(attr(ext, 'cy') ?? 0)),
    xmlNode: node,
  };

  const diagram = findChild(data, 'dgm:relIds');
  if (diagram) {
    const relId = attr(diagram, 'r:dm');
    const target = relId ? rels.get(relId) : undefined;
    const diagramPath = target ? resolvePart(basePart, target) : undefined;
    const diagramBytes = diagramPath ? zip.entries.get(diagramPath) : undefined;
    const diagramRoot = diagramBytes
      ? parseXml(new TextDecoder('utf-8').decode(diagramBytes))
      : undefined;
    const smartArtNodes = diagramRoot
      ? descendants(diagramRoot, 'a:t').map((n) => ({ text: n.text, node: n }))
      : [];
    const texts = unique(smartArtNodes.map((item) => item.text).filter(Boolean));
    const layoutHint = attr(diagramRoot ?? null, 'layout') as PptShape['smartArtLayout'] | undefined;
    return {
      ...base,
      kind: 'smartart',
      smartArtLayout: layoutHint && ['list', 'process', 'cycle', 'hierarchy', 'relationship'].includes(layoutHint)
        ? layoutHint : 'process',
      text: texts.length ? texts.join(' · ') : '[SmartArt]',
      diagramPath,
      diagramRoot,
      smartArtNodes,
    };
  }

  const chart = findChild(data, 'c:chart');
  if (chart) {
    const relId = attr(chart, 'r:id');
    const target = relId ? rels.get(relId) : undefined;
    const chartPath = target ? resolvePart(basePart, target) : undefined;
    const chartBytes = chartPath ? zip.entries.get(chartPath) : undefined;
    const chartData = chartBytes ? parseChartXml(chartBytes, chartPath) : undefined;
    const rawTitles = chartBytes
      ? descendants(parseXml(new TextDecoder('utf-8').decode(chartBytes)), 'a:t').map((item) => item.text).filter(Boolean)
      : [];
    const titles = rawTitles.length ? rawTitles : (chartData?.title ? [chartData.title] : []);
    return {
      ...base,
      kind: 'chart',
      chartData,
      text: titles.length ? `[chart] ${titles.slice(0, 3).join(' · ')}` : '[chart]',
    };
  }

  const table = findChild(data, 'a:tbl');
  if (table) {
    const tableRows = findChildren(table, 'a:tr').map((row) =>
      findChildren(row, 'a:tc').map((cell) => textOf(cell).trim()));
    return {
      ...base,
      kind: 'table',
      tableRows,
      text: tableRows.map((r) => r.filter(Boolean).join(' | ')).filter(Boolean).join('\n') || '[table]',
    };
  }
  return null;
}

function parseChartXml(bytes: Uint8Array, chartPath?: string): PptChartData {
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const plotArea = findChild(findChild(root, 'c:chart') ?? root, 'c:plotArea');
  let type: ChartType = 'column';
  if (findChild(plotArea, 'c:barChart')) {
    const dir = attr(findChild(findChild(plotArea, 'c:barChart'), 'c:barDir'), 'val');
    type = dir === 'bar' ? 'bar' : 'column';
  } else if (findChild(plotArea, 'c:lineChart')) {
    type = 'line';
  } else if (findChild(plotArea, 'c:pieChart')) {
    type = 'pie';
  } else if (findChild(plotArea, 'c:areaChart')) {
    type = 'area';
  }
  const titleNode = findChild(findChild(root, 'c:chart') ?? root, 'c:title');
  const title = descendants(titleNode, 'a:t').map((t) => t.text).join('').trim() || undefined;
  const serNodes = descendants(plotArea, 'c:ser');
  const defaultPalette = ['#2563EB', '#16A34A', '#D97706', '#DC2626', '#7C3AED'];
  let categories: string[] = [];
  const series = serNodes.map((ser, idx) => {
    const tx = findChild(ser, 'c:tx');
    const label = descendants(tx, 'c:v')[0]?.text ?? descendants(tx, 'a:t')[0]?.text ?? `Series ${idx + 1}`;
    if (idx === 0) {
      const cat = findChild(ser, 'c:cat');
      categories = descendants(cat, 'c:pt').map((pt) => textOf(findChild(pt, 'c:v')).trim());
    }
    const val = findChild(ser, 'c:val');
    const values = descendants(val, 'c:pt').map((pt) => Number(textOf(findChild(pt, 'c:v'))) || 0);
    const srgb = attr(descendants(findChild(ser, 'c:spPr'), 'a:srgbClr')[0], 'val');
    return {
      label,
      values,
      color: srgb ? `#${srgb.toUpperCase()}` : defaultPalette[idx % defaultPalette.length],
    };
  });
  return {
    type,
    title,
    categories: categories.length ? categories : ['Q1', 'Q2', 'Q3', 'Q4'],
    series: series.length ? series : [{ label: 'Series 1', values: [10, 20, 30, 25], color: '#2563EB' }],
    chartPath,
    showLegend: Boolean(findChild(findChild(root, 'c:chart') ?? root, 'c:legend')),
  };
}

function parseTheme(zip: ZipArchive): PptTheme | undefined {
  const bytes = zip.entries.get('ppt/theme/theme1.xml');
  if (!bytes) return undefined;
  try {
    const root = parseXml(new TextDecoder('utf-8').decode(bytes));
    const themeNode = findChild(root, 'a:theme') ?? root;
    const name = attr(themeNode, 'name') ?? 'Office';
    const elements = findChild(themeNode, 'a:themeElements');
    const clrScheme = findChild(elements, 'a:clrScheme');
    const readClr = (tag: string, fallback: string): string => {
      const n = findChild(clrScheme, tag);
      const srgb = attr(findChild(n, 'a:srgbClr'), 'val');
      if (srgb) return `#${srgb.toUpperCase()}`;
      const sys = attr(findChild(n, 'a:sysClr'), 'lastClr');
      if (sys) return `#${sys.toUpperCase()}`;
      return fallback;
    };
    const fontScheme = findChild(elements, 'a:fontScheme');
    const latin = attr(findChild(findChild(fontScheme, 'a:majorFont'), 'a:latin'), 'typeface')
      ?? attr(findChild(findChild(fontScheme, 'a:minorFont'), 'a:latin'), 'typeface')
      ?? 'Calibri';
    return {
      id: name.toLowerCase().replace(/[^a-z0-9]+/g, '-') || 'office',
      name,
      primary: readClr('a:accent1', '#1D4ED8'),
      accent: readClr('a:accent2', '#0F766E'),
      background: readClr('a:lt1', '#FFFFFF'),
      text: readClr('a:dk1', '#1E293B'),
      fontFamily: latin,
      secondaryColors: [
        readClr('a:accent3', '#D97706'),
        readClr('a:accent4', '#DC2626'),
        readClr('a:accent5', '#7C3AED'),
      ],
    };
  } catch {
    return undefined;
  }
}

function parseMasters(zip: ZipArchive): PptMasterInfo[] {
  const out: PptMasterInfo[] = [];
  for (const [name, bytes] of zip.entries) {
    if (!/^ppt\/slideMasters\/slideMaster\d+\.xml$/.test(name)) continue;
    try {
      const root = parseXml(new TextDecoder('utf-8').decode(bytes));
      const master = findChild(root, 'p:sldMaster') ?? root;
      const cSld = findChild(master, 'p:cSld');
      const bgClr = attr(descendants(findChild(cSld, 'p:bg'), 'a:srgbClr')[0], 'val');
      out.push({
        path: name,
        name: attr(cSld, 'name') || name.split('/').pop()?.replace(/\.xml$/, '') || 'Slide Master',
        background: bgClr ? `#${bgClr.toUpperCase()}` : '#FFFFFF',
      });
    } catch {
      // Skip malformed master metadata
    }
  }
  return out;
}

function parseLayouts(zip: ZipArchive): PptLayoutInfo[] {
  const out: PptLayoutInfo[] = [];
  for (const [name, bytes] of zip.entries) {
    if (!/^ppt\/slideLayouts\/slideLayout\d+\.xml$/.test(name)) continue;
    try {
      const root = parseXml(new TextDecoder('utf-8').decode(bytes));
      const layout = findChild(root, 'p:sldLayout') ?? root;
      const cSld = findChild(layout, 'p:cSld');
      const layoutName = attr(cSld, 'name') || name.split('/').pop()?.replace(/\.xml$/, '') || 'Layout';
      out.push({
        id: name.split('/').pop()?.replace(/\.xml$/, '') || layoutName,
        name: layoutName,
        path: name,
      });
    } catch {
      // Skip malformed layout metadata
    }
  }
  return out;
}

function parseCustomShows(presRoot: XmlNode, slideIds: XmlNode[]): PptCustomShow[] {
  const list = findChild(presRoot, 'p:custShowLst');
  if (!list) return [];
  const rIdToIndex = new Map<string, number>();
  slideIds.forEach((node, idx) => {
    const rId = attr(node, 'r:id');
    if (rId) rIdToIndex.set(rId, idx);
  });
  return findChildren(list, 'p:custShow').map((show, idx) => {
    const sldLst = findChild(show, 'p:sldLst');
    const slideIndexes = findChildren(sldLst, 'p:sld')
      .map((s) => rIdToIndex.get(attr(s, 'r:id') ?? ''))
      .filter((v): v is number => v !== undefined);
    return {
      id: Number(attr(show, 'id') ?? idx + 1),
      name: attr(show, 'name') ?? `Show ${idx + 1}`,
      slideIndexes,
    };
  });
}

function parseInkPart(zip: ZipArchive, path: string): PptInkStroke[] {
  const bytes = zip.entries.get(path);
  if (!bytes) return [];
  try {
    const root = parseXml(new TextDecoder('utf-8').decode(bytes));
    return descendants(root, 'stroke').map((node, idx) => {
      const pointsRaw = attr(node, 'points') ?? node.text ?? '';
      const points = pointsRaw.trim().split(/\s+/).map((pair) => {
        const [xs, ys] = pair.split(',');
        return { x: Number(xs) || 0, y: Number(ys) || 0 };
      }).filter((p) => Number.isFinite(p.x) && Number.isFinite(p.y));
      return {
        id: attr(node, 'id') ?? `ink-${idx + 1}`,
        tool: (attr(node, 'tool') === 'highlighter' ? 'highlighter' : 'pen') as PptInkStroke['tool'],
        color: attr(node, 'color') ?? '#dc2626',
        width: Number(attr(node, 'width') ?? 3) || 3,
        points,
      };
    }).filter((s) => s.points.length > 0);
  } catch {
    return [];
  }
}

export function mediaMimeType(path: string): string {
  const extension = path.slice(path.lastIndexOf('.') + 1).toLowerCase();
  const map: Record<string, string> = {
    mp4: 'video/mp4',
    m4v: 'video/mp4',
    webm: 'video/webm',
    ogv: 'video/ogg',
    mov: 'video/quicktime',
    avi: 'video/x-msvideo',
    wmv: 'video/x-ms-wmv',
    mp3: 'audio/mpeg',
    m4a: 'audio/mp4',
    wav: 'audio/wav',
    ogg: 'audio/ogg',
    wma: 'audio/x-ms-wma',
    aac: 'audio/aac',
    png: 'image/png',
    jpg: 'image/jpeg',
    jpeg: 'image/jpeg',
    gif: 'image/gif',
    bmp: 'image/bmp',
    svg: 'image/svg+xml',
    webp: 'image/webp',
    ico: 'image/x-icon',
    tif: 'image/tiff',
    tiff: 'image/tiff',
  };
  return map[extension] ?? 'application/octet-stream';
}

function unique(values: string[]): string[] {
  return [...new Set(values)];
}

function relsPath(partPath: string): string {
  const slash = partPath.lastIndexOf('/');
  const directory = partPath.slice(0, slash);
  const file = partPath.slice(slash + 1);
  return `${directory}/_rels/${file}.rels`;
}

function findRelationshipTarget(zip: ZipArchive, relsPathValue: string, typeSuffix: string): string | null {
  const bytes = zip.entries.get(relsPathValue);
  if (!bytes) return null;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const base = relsPathValue.replace('/_rels/', '/').replace(/\.rels$/, '');
  for (const relationship of descendants(root, 'Relationship')) {
    if (!(attr(relationship, 'Type') ?? '').endsWith(typeSuffix)) continue;
    const target = attr(relationship, 'Target');
    if (target) return resolvePart(base, target);
  }
  return null;
}

function notesText(zip: ZipArchive, path: string): string | undefined {
  const bytes = zip.entries.get(path);
  if (!bytes) return undefined;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  return descendants(root, 'a:t').map((node) => node.text).join('').trim();
}

function parseComments(zip: ZipArchive, path: string): PptComment[] {
  const bytes = zip.entries.get(path);
  if (!bytes) return [];
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const authorBytes = zip.entries.get('ppt/commentAuthors.xml');
  const authors = new Map<string, string>();
  if (authorBytes) {
    const authorRoot = parseXml(new TextDecoder('utf-8').decode(authorBytes));
    for (const author of descendants(authorRoot, 'p:cmAuthor')) {
      const id = attr(author, 'id');
      const name = attr(author, 'name');
      if (id !== undefined && name) authors.set(id, name);
    }
  }
  return descendants(root, 'p:cm').map((node) => {
    const rawText = textOf(findChild(node, 'p:text'));
    const resolved = attr(node, 'resolved') === '1';
    const replies = findChildren(node, 'p:reply').map((r, rIdx) => ({
      id: Number(attr(r, 'id') ?? rIdx + 1),
      author: attr(r, 'author') ?? 'Author',
      text: textOf(r),
      date: attr(r, 'dt'),
    })).filter((r) => r.text);
    return {
      id: Number(attr(node, 'idx') ?? 0),
      author: authors.get(attr(node, 'authorId') ?? '') ?? 'Author',
      text: rawText,
      date: attr(node, 'dt'),
      resolved,
      replies: replies.length ? replies : undefined,
    };
  }).filter((comment) => comment.text);
}

function slideLayoutName(zip: ZipArchive, path: string): string | undefined {
  const bytes = zip.entries.get(path);
  if (!bytes) return undefined;
  const root = parseXml(new TextDecoder('utf-8').decode(bytes));
  const layout = findChild(root, 'p:sldLayout') ?? root;
  const name = attr(findChild(layout, 'p:cSld'), 'name');
  if (name) return name;
  return path.split('/').pop()?.replace(/\.xml$/, '');
}

const VALID_SHAPE_TYPES: Record<string, PptShapeType> = {
  rect: 'rect',
  roundRect: 'roundRect',
  ellipse: 'ellipse',
  triangle: 'triangle',
  diamond: 'diamond',
  rightArrow: 'arrowRight',
  line: 'line',
};

function parseShape(node: XmlNode, rels: Map<string, string>): PptShape | null {
  const spPr = findChild(node, 'p:spPr');
  const xfrm = findChild(spPr, 'a:xfrm');
  const off = findChild(xfrm, 'a:off');
  const ext = findChild(xfrm, 'a:ext');
  const rotRaw = Number(attr(xfrm, 'rot') ?? 0);
  const cNvPr = findChild(findChild(node, 'p:nvSpPr'), 'p:cNvPr');
  const txBody = findChild(node, 'p:txBody');
  const paragraphNodes = findChildren(txBody, 'a:p');
  const paragraphs = paragraphNodes.map((paragraph) => textOf(paragraph)).filter((text) => text.length > 0);
  const text = paragraphs.join('\n');
  const textNode = paragraphNodes.length > 0 ? descendants(paragraphNodes[0], 'a:t')[0] ?? null : null;

  const firstP = paragraphNodes[0];
  const pPr = findChild(firstP, 'a:pPr');
  const algnRaw = attr(pPr, 'algn');
  const align: PptShape['align'] = algnRaw === 'ctr' ? 'center'
    : algnRaw === 'r' ? 'right'
    : algnRaw === 'just' ? 'justify'
    : algnRaw === 'l' ? 'left' : undefined;
  const bullet = Boolean(findChild(pPr, 'a:buChar') || findChild(pPr, 'a:buAutoNum'));

  const firstRun = findChild(firstP, 'a:r');
  const rPr = findChild(firstRun, 'a:rPr');
  const size = attr(rPr, 'sz');
  const solid = findChild(rPr, 'a:solidFill');
  const color = attr(findChild(solid, 'a:srgbClr'), 'val');
  const latinFont = attr(findChild(rPr, 'a:latin'), 'typeface');

  const prst = attr(findChild(spPr, 'a:prstGeom'), 'prst') ?? '';
  const shapeType: PptShapeType = VALID_SHAPE_TYPES[prst] ?? (text ? 'textbox' : 'rect');
  const fillClr = attr(findChild(findChild(spPr, 'a:solidFill'), 'a:srgbClr'), 'val');
  const fillAlpha = attr(findChild(findChild(findChild(spPr, 'a:solidFill'), 'a:srgbClr'), 'a:alpha'), 'val');
  const ln = findChild(spPr, 'a:ln');
  const strokeClr = attr(findChild(findChild(ln, 'a:solidFill'), 'a:srgbClr'), 'val');
  const strokeW = attr(ln, 'w');
  const hlink = findChild(cNvPr, 'a:hlinkClick') ?? findChild(rPr, 'a:hlinkClick');
  const hlinkId = attr(hlink, 'r:id');
  const link = hlinkId ? rels.get(hlinkId) : undefined;

  if (!text && !off && !ext) return null;
  const isGeometricShape = Boolean(fillClr || strokeClr || (prst && prst !== 'rect')) && !text;
  return {
    id: attr(cNvPr, 'id') ?? `shape-${Math.random().toString(36).slice(2)}`,
    name: attr(cNvPr, 'name'),
    alt: attr(cNvPr, 'descr') ?? undefined,
    hidden: attr(cNvPr, 'hidden') === '1',
    kind: isGeometricShape ? 'shape' : 'text',
    shapeType,
    text,
    x: emuToPx(Number(attr(off, 'x') ?? 0)),
    y: emuToPx(Number(attr(off, 'y') ?? 0)),
    width: emuToPx(Number(attr(ext, 'cx') ?? 0)),
    height: emuToPx(Number(attr(ext, 'cy') ?? 0)),
    rotation: rotRaw ? Math.round(rotRaw / 60000) : undefined,
    fill: fillClr ? `#${fillClr.toUpperCase()}` : undefined,
    opacity: fillAlpha ? Math.max(0, Math.min(1, Number(fillAlpha) / 100000)) : undefined,
    stroke: strokeClr ? `#${strokeClr.toUpperCase()}` : undefined,
    strokeWidth: strokeW ? Math.max(1, Math.round(Number(strokeW) / 12700)) : undefined,
    fontSizePt: size ? Number(size) / 100 : undefined,
    fontFamily: latinFont ?? undefined,
    color: color ? `#${color.toUpperCase()}` : undefined,
    bold: attr(rPr, 'b') === '1',
    italic: attr(rPr, 'i') === '1',
    underline: Boolean(attr(rPr, 'u') && attr(rPr, 'u') !== 'none'),
    align,
    bullet: bullet || undefined,
    link,
    textNode: textNode ?? undefined,
    xmlNode: node,
  };
}

function parseRelations(bytes: Uint8Array | undefined): Map<string, string> {
  const map = new Map<string, string>();
  if (!bytes) return map;
  const doc = parseXml(new TextDecoder('utf-8').decode(bytes));
  for (const rel of descendants(doc, 'Relationship')) {
    const id = attr(rel, 'Id');
    const target = attr(rel, 'Target');
    if (id && target) map.set(id, target);
  }
  return map;
}

function normalizeTarget(target: string): string {
  const clean = target.replace(/^\.\//, '');
  if (clean.startsWith('/')) return clean.slice(1);
  return clean.startsWith('ppt/') ? clean : `ppt/${clean}`;
}

function resolvePart(basePart: string, target: string): string {
  if (target.startsWith('/')) return target.slice(1);
  const baseDir = basePart.slice(0, basePart.lastIndexOf('/'));
  const stack: string[] = [];
  for (const segment of `${baseDir}/${target}`.split('/')) {
    if (!segment || segment === '.') continue;
    if (segment === '..') stack.pop();
    else stack.push(segment);
  }
  return stack.join('/');
}

export { PPT_EMU_PER_PX };
