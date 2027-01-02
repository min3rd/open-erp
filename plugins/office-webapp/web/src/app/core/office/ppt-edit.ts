import { attr, descendants, findChild, findChildren, parseXml, serializeXml, type XmlNode } from '../binary/xml';
import {
  alignShapeBoxes,
  distributeShapeBoxes,
  pxToEmu,
  PPT_EMU_PER_PX,
  type PptAlignMode,
} from './ppt-geometry';
import type {
  PptComment,
  PptDocument,
  PptLayoutId,
  PptShape,
  PptShapeType,
  PptSlide,
} from './types';

const NOTES_TYPE = 'application/vnd.openxmlformats-officedocument.presentationml.notesSlide+xml';
const COMMENTS_TYPE = 'application/vnd.openxmlformats-officedocument.presentationml.comments+xml';
const AUTHORS_TYPE = 'application/vnd.openxmlformats-officedocument.presentationml.commentAuthors+xml';
const SLIDE_TYPE = 'application/vnd.openxmlformats-officedocument.presentationml.slide+xml';
const REL_PREFIX = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships';

export interface PptLayoutTemplate {
  id: PptLayoutId;
  labelKey: string;
  placeholders: Array<{
    role: 'title' | 'subtitle' | 'body' | 'left' | 'right' | 'caption';
    x: number; y: number; width: number; height: number;
    fontSizePt: number; bold?: boolean; align?: 'left' | 'center';
    defaultText: string;
  }>;
}

export const PPT_LAYOUT_TEMPLATES: readonly PptLayoutTemplate[] = [
  {
    id: 'TITLE',
    labelKey: 'office.ppt.layout.title',
    placeholders: [
      { role: 'title', x: 100, y: 200, width: 1080, height: 140, fontSizePt: 44, bold: true, align: 'center', defaultText: 'Click to add title' },
      { role: 'subtitle', x: 180, y: 360, width: 920, height: 100, fontSizePt: 22, align: 'center', defaultText: 'Click to add subtitle' },
    ],
  },
  {
    id: 'TITLE_CONTENT',
    labelKey: 'office.ppt.layout.titleContent',
    placeholders: [
      { role: 'title', x: 64, y: 40, width: 1152, height: 90, fontSizePt: 32, bold: true, align: 'left', defaultText: 'Click to add title' },
      { role: 'body', x: 64, y: 150, width: 1152, height: 490, fontSizePt: 20, align: 'left', defaultText: 'Click to add text' },
    ],
  },
  {
    id: 'SECTION_HEADER',
    labelKey: 'office.ppt.layout.sectionHeader',
    placeholders: [
      { role: 'title', x: 80, y: 260, width: 1120, height: 120, fontSizePt: 40, bold: true, align: 'left', defaultText: 'Section title' },
      { role: 'subtitle', x: 80, y: 400, width: 1120, height: 80, fontSizePt: 20, align: 'left', defaultText: 'Section description' },
    ],
  },
  {
    id: 'TWO_CONTENT',
    labelKey: 'office.ppt.layout.twoContent',
    placeholders: [
      { role: 'title', x: 64, y: 40, width: 1152, height: 90, fontSizePt: 32, bold: true, align: 'left', defaultText: 'Click to add title' },
      { role: 'left', x: 64, y: 150, width: 556, height: 490, fontSizePt: 18, align: 'left', defaultText: 'Left content' },
      { role: 'right', x: 660, y: 150, width: 556, height: 490, fontSizePt: 18, align: 'left', defaultText: 'Right content' },
    ],
  },
  {
    id: 'COMPARISON',
    labelKey: 'office.ppt.layout.comparison',
    placeholders: [
      { role: 'title', x: 64, y: 36, width: 1152, height: 80, fontSizePt: 30, bold: true, align: 'left', defaultText: 'Comparison' },
      { role: 'left', x: 64, y: 136, width: 556, height: 50, fontSizePt: 20, bold: true, align: 'center', defaultText: 'Option A' },
      { role: 'right', x: 660, y: 136, width: 556, height: 50, fontSizePt: 20, bold: true, align: 'center', defaultText: 'Option B' },
      { role: 'body', x: 64, y: 200, width: 556, height: 440, fontSizePt: 18, align: 'left', defaultText: 'Details A' },
      { role: 'caption', x: 660, y: 200, width: 556, height: 440, fontSizePt: 18, align: 'left', defaultText: 'Details B' },
    ],
  },
  {
    id: 'TITLE_ONLY',
    labelKey: 'office.ppt.layout.titleOnly',
    placeholders: [
      { role: 'title', x: 64, y: 40, width: 1152, height: 90, fontSizePt: 32, bold: true, align: 'left', defaultText: 'Click to add title' },
    ],
  },
  {
    id: 'BLANK',
    labelKey: 'office.ppt.layout.blank',
    placeholders: [],
  },
  {
    id: 'CONTENT_CAPTION',
    labelKey: 'office.ppt.layout.contentCaption',
    placeholders: [
      { role: 'title', x: 64, y: 80, width: 380, height: 100, fontSizePt: 28, bold: true, align: 'left', defaultText: 'Title' },
      { role: 'caption', x: 64, y: 200, width: 380, height: 420, fontSizePt: 16, align: 'left', defaultText: 'Caption text' },
      { role: 'body', x: 480, y: 80, width: 736, height: 560, fontSizePt: 18, align: 'left', defaultText: 'Main content' },
    ],
  },
  {
    id: 'PICTURE_CAPTION',
    labelKey: 'office.ppt.layout.pictureCaption',
    placeholders: [
      { role: 'body', x: 80, y: 60, width: 1120, height: 440, fontSizePt: 18, align: 'center', defaultText: 'Picture area' },
      { role: 'title', x: 80, y: 520, width: 1120, height: 64, fontSizePt: 24, bold: true, align: 'left', defaultText: 'Caption title' },
      { role: 'caption', x: 80, y: 590, width: 1120, height: 70, fontSizePt: 16, align: 'left', defaultText: 'Caption description' },
    ],
  },
];

export function ensurePresentationReady(doc: PptDocument): void {
  if (!doc.packageEntries) doc.packageEntries = new Map();
  if (!doc.removedParts) doc.removedParts = new Set();
  if (!doc.presentationRoot) {
    const cx = pxToEmu(doc.width || 1280);
    const cy = pxToEmu(doc.height || 720);
    const presXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" '
      + 'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">'
      + '<p:sldIdLst/>'
      + `<p:sldSz cx="${cx}" cy="${cy}"/></p:presentation>`;
    const parsed = parseXml(presXml);
    doc.presentationRoot = findChild(parsed, 'p:presentation') ?? parsed;
  }
  if (!doc.presentationRelsRaw) {
    doc.presentationRelsRaw = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"></Relationships>';
  }
  for (const slide of doc.slides) {
    if (!slide.path) {
      const n = nextPartNumber(doc, 'ppt/slides/slide');
      slide.path = `ppt/slides/slide${n}.xml`;
    }
    if (!slide.xmlRoot) {
      slide.xmlRoot = blankSlide();
      for (const shape of slide.shapes) {
        appendShapeNodeToSlide(slide, shape);
      }
    }
    if (!presentationRelId(doc, slide.path)) {
      const relId = nextPresentationRelId(doc);
      addPresentationRelationship(doc, relId, `${REL_PREFIX}/slide`, relativePath('ppt/presentation.xml', slide.path));
      addSlideId(doc, relId);
      ensureOverride(doc.packageEntries, `/${slide.path}`, SLIDE_TYPE);
    }
  }
}

export function addSlide(doc: PptDocument, duplicateIndex?: number): PptSlide {
  ensurePresentationReady(doc);
  const source = duplicateIndex === undefined ? null : doc.slides[duplicateIndex];
  const number = nextPartNumber(doc, 'ppt/slides/slide');
  const path = `ppt/slides/slide${number}.xml`;
  const root = source?.xmlRoot ? cloneSlideRoot(source) : blankSlide();
  const shapes = source ? cloneShapes(source, root) : [];
  const layoutPath = source?.layoutPath ?? doc.slides.find((slide) => slide.layoutPath)?.layoutPath;
  const slide: PptSlide = {
    index: doc.slides.length + 1,
    shapes,
    path,
    xmlRoot: root,
    layoutPath,
    layoutId: source?.layoutId,
    background: source?.background ?? doc.theme?.background,
    backgroundGradient: source?.backgroundGradient,
    headerFooter: source?.headerFooter ? { ...source.headerFooter } : undefined,
  };
  if (layoutPath) {
    const relPath = slideRelsPath(path);
    addRelationship(doc, relPath, 'rIdLayout', `${REL_PREFIX}/slideLayout`, relativePath(path, layoutPath));
  }
  const relId = nextPresentationRelId(doc);
  addPresentationRelationship(doc, relId, `${REL_PREFIX}/slide`, relativePath('ppt/presentation.xml', path));
  addSlideId(doc, relId);
  ensureOverride(doc.packageEntries!, `/${path}`, SLIDE_TYPE);
  doc.slides.push(slide);
  reindex(doc);
  return slide;
}

export function addSlideWithLayout(doc: PptDocument, layoutId: PptLayoutId): PptSlide {
  const slide = addSlide(doc);
  applySlideLayout(doc, doc.slides.length - 1, layoutId);
  return slide;
}

export function applySlideLayout(doc: PptDocument, slideIndex: number, layoutId: PptLayoutId): boolean {
  const slide = doc.slides[slideIndex];
  const template = PPT_LAYOUT_TEMPLATES.find((t) => t.id === layoutId);
  if (!slide || !template) return false;
  ensurePresentationReady(doc);
  const existingTexts = slide.shapes
    .filter((s) => (s.kind ?? 'text') === 'text' && s.text.trim())
    .map((s) => s.text);
  const nonTextShapes = slide.shapes.filter((s) => (s.kind ?? 'text') !== 'text');
  slide.layoutId = layoutId;
  slide.layoutName = layoutId;

  const newTextShapes: PptShape[] = template.placeholders.map((ph, idx) => {
    const id = nextShapeId(slide);
    const scaleX = (doc.width || 1280) / 1280;
    const scaleY = (doc.height || 720) / 720;
    return {
      id,
      name: `${ph.role} ${idx + 1}`,
      kind: 'text',
      shapeType: 'textbox',
      text: existingTexts[idx] ?? ph.defaultText,
      x: Math.round(ph.x * scaleX),
      y: Math.round(ph.y * scaleY),
      width: Math.round(ph.width * scaleX),
      height: Math.round(ph.height * scaleY),
      fontSizePt: ph.fontSizePt,
      fontFamily: doc.theme?.fontFamily ?? 'Calibri',
      bold: ph.bold,
      align: ph.align ?? 'left',
      color: doc.theme?.text ?? '#1E293B',
    };
  });

  // Preserve leftover text shapes if target layout has fewer placeholders
  if (existingTexts.length > template.placeholders.length && template.placeholders.length > 0) {
    const last = newTextShapes[newTextShapes.length - 1];
    last.text = [last.text, ...existingTexts.slice(template.placeholders.length)].join('\n');
  }

  slide.shapes = [...newTextShapes, ...nonTextShapes];
  rebuildSlideSpTree(slide);
  return true;
}

export function deleteSlide(doc: PptDocument, index: number): boolean {
  if (doc.slides.length <= 1) return false;
  const slide = doc.slides[index];
  if (!slide) return false;
  const relId = presentationRelId(doc, slide.path);
  if (relId) {
    removeSlideId(doc, relId);
    removePresentationRelationship(doc, relId);
  }
  if (slide.path) {
    doc.removedParts ??= new Set();
    doc.removedParts.add(slide.path);
    doc.removedParts.add(slideRelsPath(slide.path));
  }
  doc.slides.splice(index, 1);
  if (!doc.slides.length) doc.slides.push(blankSlideModel(doc));
  reindex(doc);
  return true;
}

export function moveSlide(doc: PptDocument, from: number, to: number): boolean {
  if (from < 0 || from >= doc.slides.length || to < 0 || to >= doc.slides.length || from === to) return false;
  const [slide] = doc.slides.splice(from, 1);
  doc.slides.splice(to, 0, slide);
  reindex(doc);
  reorderSlideIds(doc);
  return true;
}

export function toggleSlideHidden(doc: PptDocument, index: number): boolean {
  const slide = doc.slides[index];
  if (!slide) return false;
  ensurePresentationReady(doc);
  slide.hidden = !slide.hidden;
  if (slide.xmlRoot) {
    if (slide.hidden) slide.xmlRoot.attrs['show'] = '0';
    else delete slide.xmlRoot.attrs['show'];
  }
  return true;
}

export function setSlideSize(doc: PptDocument, widthPx: number, heightPx: number): void {
  ensurePresentationReady(doc);
  const root = doc.presentationRoot;
  const sizeNode = root ? findChild(root, 'p:sldSz') : null;
  if (!sizeNode) return;
  const width = Math.round(widthPx);
  const height = Math.round(heightPx);
  sizeNode.attrs['cx'] = String(width * PPT_EMU_PER_PX);
  sizeNode.attrs['cy'] = String(height * PPT_EMU_PER_PX);
  doc.width = width;
  doc.height = height;
}

export function setSlideBackground(doc: PptDocument, index: number, color: string | null): boolean {
  const slide = doc.slides[index];
  if (!slide) return false;
  ensurePresentationReady(doc);
  const cSld = slide.xmlRoot ? findChild(slide.xmlRoot, 'p:cSld') : null;
  if (!cSld) return false;
  cSld.children = cSld.children.filter((child) => child.name !== 'p:bg');
  delete slide.backgroundGradient;
  delete slide.backgroundImagePath;
  if (color) {
    const clean = color.replace('#', '').toUpperCase();
    cSld.children.unshift({
      name: 'p:bg', attrs: {}, text: '', children: [{
        name: 'p:bgPr', attrs: {}, text: '', children: [
          { name: 'a:solidFill', attrs: {}, text: '', children: [
            { name: 'a:srgbClr', attrs: { val: clean }, text: '', children: [] },
          ] },
          { name: 'a:effectLst', attrs: {}, text: '', children: [] },
        ],
      }],
    });
    slide.background = `#${clean}`;
  } else {
    delete slide.background;
  }
  return true;
}

export function insertPptShape(
  doc: PptDocument,
  slideIndex: number,
  shapeType: PptShapeType,
  opts: Partial<PptShape> = {},
): PptShape | null {
  const slide = doc.slides[slideIndex];
  if (!slide) return null;
  ensurePresentationReady(doc);
  const id = nextShapeId(slide);
  const isLine = shapeType === 'line' || shapeType === 'arrow';
  const isText = shapeType === 'textbox';
  const shape: PptShape = {
    id,
    name: opts.name ?? `${shapeType} ${id}`,
    kind: isLine ? 'line' : isText ? 'text' : 'shape',
    shapeType,
    text: opts.text ?? (isText ? 'Text box' : ''),
    x: opts.x ?? 180,
    y: opts.y ?? 160,
    width: opts.width ?? (isLine ? 240 : isText ? 340 : 220),
    height: opts.height ?? (isLine ? 24 : isText ? 90 : 140),
    fill: opts.fill ?? (isLine || isText ? undefined : (doc.theme?.primary ?? '#2563EB')),
    stroke: opts.stroke ?? (isText ? undefined : (isLine ? '#1E293B' : '#1E3A8A')),
    strokeWidth: opts.strokeWidth ?? (isText ? 0 : 2),
    color: opts.color ?? (isText ? (doc.theme?.text ?? '#1E293B') : '#FFFFFF'),
    fontSizePt: opts.fontSizePt ?? (isText ? 18 : 16),
    fontFamily: opts.fontFamily ?? doc.theme?.fontFamily ?? 'Calibri',
    bold: opts.bold,
    italic: opts.italic,
    underline: opts.underline,
    align: opts.align ?? (isText ? 'left' : 'center'),
    bullet: opts.bullet,
    rotation: opts.rotation ?? 0,
    opacity: opts.opacity ?? 1,
    zIndex: slide.shapes.length,
  };
  slide.shapes.push(shape);
  appendShapeNodeToSlide(slide, shape);
  return shape;
}

export function updatePptShapeGeometry(
  slide: PptSlide,
  shapeId: string,
  geom: Partial<Pick<PptShape, 'x' | 'y' | 'width' | 'height' | 'rotation'>>,
): boolean {
  const shape = slide.shapes.find((s) => s.id === shapeId);
  if (!shape) return false;
  if (geom.x !== undefined) shape.x = Math.round(geom.x);
  if (geom.y !== undefined) shape.y = Math.round(geom.y);
  if (geom.width !== undefined) shape.width = Math.max(12, Math.round(geom.width));
  if (geom.height !== undefined) shape.height = Math.max(4, Math.round(geom.height));
  if (geom.rotation !== undefined) shape.rotation = Math.round(geom.rotation) % 360;
  syncShapeXmlGeometry(shape);
  return true;
}

export function updatePptShapeText(slide: PptSlide, shapeId: string, text: string): boolean {
  const shape = slide.shapes.find((s) => s.id === shapeId);
  if (!shape) return false;
  shape.text = text;
  if (shape.xmlNode && shape.xmlNode.name === 'p:sp') {
    const txBody = findChild(shape.xmlNode, 'p:txBody');
    if (txBody) {
      const bodyPr = findChild(txBody, 'a:bodyPr') ?? { name: 'a:bodyPr', attrs: {}, text: '', children: [] };
      const lstStyle = findChild(txBody, 'a:lstStyle') ?? { name: 'a:lstStyle', attrs: {}, text: '', children: [] };
      const paras = buildParagraphNodes(shape);
      txBody.children = [bodyPr, lstStyle, ...paras];
      shape.textNode = descendants(paras[0], 'a:t')[0];
      return true;
    }
  }
  if (shape.textNode) {
    shape.textNode.text = text;
  } else {
    rebuildSlideSpTree(slide);
  }
  return true;
}

export function updatePptShapeStyle(slide: PptSlide, shapeId: string, patch: Partial<PptShape>): boolean {
  const shape = slide.shapes.find((s) => s.id === shapeId);
  if (!shape) return false;
  Object.assign(shape, patch);
  rebuildSlideSpTree(slide);
  return true;
}

export function deletePptShapes(slide: PptSlide, shapeIds: string[]): number {
  const removeSet = new Set(shapeIds);
  const before = slide.shapes.length;
  slide.shapes = slide.shapes.filter((s) => !removeSet.has(s.id));
  const removed = before - slide.shapes.length;
  if (removed > 0) rebuildSlideSpTree(slide);
  return removed;
}

export function duplicatePptShapes(slide: PptSlide, shapeIds: string[]): PptShape[] {
  const created: PptShape[] = [];
  for (const id of shapeIds) {
    const src = slide.shapes.find((s) => s.id === id);
    if (!src) continue;
    const newId = nextShapeId(slide);
    const copy: PptShape = {
      ...src,
      id: newId,
      name: `${src.name ?? src.shapeType ?? 'Shape'} copy`,
      x: src.x + 24,
      y: src.y + 24,
      zIndex: slide.shapes.length,
      tableRows: src.tableRows ? src.tableRows.map((r) => [...r]) : undefined,
      xmlNode: undefined,
      textNode: undefined,
    };
    slide.shapes.push(copy);
    created.push(copy);
  }
  if (created.length) rebuildSlideSpTree(slide);
  return created;
}

export function reorderPptShapeZ(
  slide: PptSlide,
  shapeId: string,
  action: 'front' | 'back' | 'forward' | 'backward',
): boolean {
  const idx = slide.shapes.findIndex((s) => s.id === shapeId);
  if (idx < 0) return false;
  const [shape] = slide.shapes.splice(idx, 1);
  if (action === 'front') slide.shapes.push(shape);
  else if (action === 'back') slide.shapes.unshift(shape);
  else if (action === 'forward') slide.shapes.splice(Math.min(slide.shapes.length, idx + 1), 0, shape);
  else slide.shapes.splice(Math.max(0, idx - 1), 0, shape);
  slide.shapes.forEach((s, i) => { s.zIndex = i; });
  rebuildSlideSpTree(slide);
  return true;
}

export function alignPptShapes(
  doc: PptDocument,
  slideIndex: number,
  shapeIds: string[],
  mode: PptAlignMode,
): boolean {
  const slide = doc.slides[slideIndex];
  if (!slide || !shapeIds.length) return false;
  const targets = slide.shapes.filter((s) => shapeIds.includes(s.id));
  if (!targets.length) return false;
  const aligned = alignShapeBoxes(
    targets.map((s) => ({ x: s.x, y: s.y, width: s.width, height: s.height })),
    mode,
    doc.width,
    doc.height,
  );
  targets.forEach((s, i) => {
    s.x = aligned[i].x;
    s.y = aligned[i].y;
    syncShapeXmlGeometry(s);
  });
  return true;
}

export function distributePptShapes(
  slide: PptSlide,
  shapeIds: string[],
  axis: 'horizontal' | 'vertical',
): boolean {
  if (shapeIds.length < 3) return false;
  const targets = slide.shapes.filter((s) => shapeIds.includes(s.id));
  if (targets.length < 3) return false;
  const dist = distributeShapeBoxes(
    targets.map((s) => ({ x: s.x, y: s.y, width: s.width, height: s.height })),
    axis,
  );
  targets.forEach((s, i) => {
    s.x = dist[i].x;
    s.y = dist[i].y;
    syncShapeXmlGeometry(s);
  });
  return true;
}

export function groupPptShapes(slide: PptSlide, shapeIds: string[]): PptShape | null {
  if (shapeIds.length < 2) return null;
  const targets = slide.shapes.filter((s) => shapeIds.includes(s.id));
  if (targets.length < 2) return null;
  const minX = Math.min(...targets.map((s) => s.x));
  const minY = Math.min(...targets.map((s) => s.y));
  const maxX = Math.max(...targets.map((s) => s.x + s.width));
  const maxY = Math.max(...targets.map((s) => s.y + s.height));
  const groupId = nextShapeId(slide);
  const children = targets.map((s) => ({
    ...s,
    x: s.x - minX,
    y: s.y - minY,
  }));
  const group: PptShape = {
    id: groupId,
    name: `Group ${groupId}`,
    kind: 'group',
    text: children.map((c) => c.text).filter(Boolean).join(' '),
    x: minX,
    y: minY,
    width: Math.max(20, maxX - minX),
    height: Math.max(20, maxY - minY),
    children,
  };
  const idSet = new Set(shapeIds);
  slide.shapes = slide.shapes.filter((s) => !idSet.has(s.id));
  slide.shapes.push(group);
  rebuildSlideSpTree(slide);
  return group;
}

export function ungroupPptShape(slide: PptSlide, groupId: string): PptShape[] {
  const idx = slide.shapes.findIndex((s) => s.id === groupId && s.kind === 'group');
  if (idx < 0) return [];
  const group = slide.shapes[idx];
  const kids = (group.children ?? []).map((child) => ({
    ...child,
    x: group.x + child.x,
    y: group.y + child.y,
    xmlNode: undefined,
  }));
  slide.shapes.splice(idx, 1, ...kids);
  rebuildSlideSpTree(slide);
  return kids;
}

export function renamePptShape(slide: PptSlide, shapeId: string, name: string): boolean {
  const shape = slide.shapes.find((s) => s.id === shapeId);
  if (!shape || !name.trim()) return false;
  shape.name = name.trim();
  if (shape.xmlNode) {
    const cNvPr = descendants(shape.xmlNode, 'p:cNvPr')[0];
    if (cNvPr) cNvPr.attrs['name'] = shape.name;
  }
  return true;
}

export function togglePptShapeHidden(slide: PptSlide, shapeId: string): boolean {
  const shape = slide.shapes.find((s) => s.id === shapeId);
  if (!shape) return false;
  shape.hidden = !shape.hidden;
  if (shape.xmlNode) {
    const cNvPr = descendants(shape.xmlNode, 'p:cNvPr')[0];
    if (cNvPr) {
      if (shape.hidden) cNvPr.attrs['hidden'] = '1';
      else delete cNvPr.attrs['hidden'];
    }
  }
  return true;
}

export function setSlideNotes(doc: PptDocument, index: number, text: string): boolean {
  const slide = doc.slides[index];
  if (!slide) return false;
  ensurePresentationReady(doc);
  const entries = doc.packageEntries!;
  if (!slide.notesPath) {
    const number = nextPartNumber(doc, 'ppt/notesSlides/notesSlide');
    slide.notesPath = `ppt/notesSlides/notesSlide${number}.xml`;
    addRelationship(doc, slideRelsPath(slide.path!), 'rIdNotes', `${REL_PREFIX}/notesSlide`,
      relativePath(slide.path!, slide.notesPath));
    ensureOverride(entries, `/${slide.notesPath}`, NOTES_TYPE);
  }
  slide.notes = text;
  entries.set(slide.notesPath, new TextEncoder().encode(notesXml(text)));
  return true;
}

export function addSlideComment(doc: PptDocument, index: number, text: string, author: string, date: string): boolean {
  const slide = doc.slides[index];
  if (!slide || !text.trim()) return false;
  ensurePresentationReady(doc);
  const entries = doc.packageEntries!;
  if (!slide.commentsPath) {
    const number = nextPartNumber(doc, 'ppt/comments/comment');
    slide.commentsPath = `ppt/comments/comment${number}.xml`;
    addRelationship(doc, slideRelsPath(slide.path!), 'rIdComments', `${REL_PREFIX}/comments`,
      relativePath(slide.path!, slide.commentsPath));
    ensureOverride(entries, `/${slide.commentsPath}`, COMMENTS_TYPE);
  }
  const comments = slide.comments ?? [];
  const authorId = ensureAuthor(doc, author);
  const comment: PptComment = {
    id: (comments.reduce((max, item) => Math.max(max, item.id), 0) || 0) + 1,
    author,
    text: text.trim(),
    date,
    resolved: false,
    replies: [],
  };
  comments.push(comment);
  slide.comments = comments;
  entries.set(slide.commentsPath, new TextEncoder().encode(commentsXml(comments, authorId)));
  return true;
}

export function replyToSlideComment(
  doc: PptDocument,
  index: number,
  commentId: number,
  text: string,
  author: string,
  date: string,
): boolean {
  const slide = doc.slides[index];
  const comment = slide?.comments?.find((c) => c.id === commentId);
  if (!slide?.commentsPath || !comment || !text.trim()) return false;
  const replies = comment.replies ?? [];
  const nextId = replies.reduce((m, r) => Math.max(m, r.id), 0) + 1;
  replies.push({ id: nextId, author, text: text.trim(), date });
  comment.replies = replies;
  const authorId = ensureAuthor(doc, author);
  doc.packageEntries?.set(slide.commentsPath, new TextEncoder().encode(commentsXml(slide.comments!, authorId)));
  return true;
}

export function toggleResolveSlideComment(doc: PptDocument, index: number, commentId: number): boolean {
  const slide = doc.slides[index];
  const comment = slide?.comments?.find((c) => c.id === commentId);
  if (!slide?.commentsPath || !comment) return false;
  comment.resolved = !comment.resolved;
  const authorId = ensureAuthor(doc, comment.author || 'Author');
  doc.packageEntries?.set(slide.commentsPath, new TextEncoder().encode(commentsXml(slide.comments!, authorId)));
  return true;
}

export function deleteSlideComment(doc: PptDocument, index: number, commentId: number): boolean {
  const slide = doc.slides[index];
  if (!slide?.commentsPath || !slide.comments) return false;
  const comments = slide.comments.filter((comment) => comment.id !== commentId);
  slide.comments = comments;
  const authorId = ensureAuthor(doc, 'Author');
  doc.packageEntries?.set(slide.commentsPath, new TextEncoder().encode(commentsXml(comments, authorId)));
  return true;
}

export function nextShapeId(slide: PptSlide): string {
  let max = 1;
  const visit = (list: PptShape[]) => {
    for (const s of list) {
      const n = Number(s.id);
      if (Number.isFinite(n) && n > max) max = n;
      if (s.children) visit(s.children);
    }
  };
  visit(slide.shapes);
  return String(max + 1);
}

export function rebuildSlideSpTree(slide: PptSlide): void {
  if (!slide.xmlRoot) slide.xmlRoot = blankSlide();
  const cSld = findChild(slide.xmlRoot, 'p:cSld');
  const spTree = findChild(cSld, 'p:spTree');
  if (!spTree) return;
  const header = spTree.children.filter((c) => c.name === 'p:nvGrpSpPr' || c.name === 'p:grpSpPr');
  spTree.children = [...header];
  for (const shape of slide.shapes) {
    // Keep original XML for complex graphic frames (chart/smartart) if unchanged
    if (shape.xmlNode && (shape.kind === 'chart' || shape.kind === 'smartart' || shape.kind === 'video' || shape.kind === 'audio')) {
      syncShapeXmlGeometry(shape);
      spTree.children.push(shape.xmlNode);
    } else if (shape.kind === 'group' && shape.children) {
      const grpNode = buildGroupXml(shape);
      shape.xmlNode = grpNode;
      spTree.children.push(grpNode);
    } else if (shape.kind === 'line') {
      const cxnNode = buildConnectorXml(shape);
      shape.xmlNode = cxnNode;
      spTree.children.push(cxnNode);
    } else if (shape.kind === 'table' && shape.tableRows) {
      const tblNode = buildTableFrameXml(shape);
      shape.xmlNode = tblNode;
      spTree.children.push(tblNode);
    } else if (shape.kind === 'image' || shape.kind === 'icon') {
      if (shape.xmlNode) {
        syncShapeXmlGeometry(shape);
        spTree.children.push(shape.xmlNode);
      }
    } else {
      const spNode = buildShapeXml(shape);
      shape.xmlNode = spNode;
      shape.textNode = descendants(spNode, 'a:t')[0];
      spTree.children.push(spNode);
    }
  }
}

export function appendShapeNodeToSlide(slide: PptSlide, shape: PptShape): void {
  if (!slide.xmlRoot) slide.xmlRoot = blankSlide();
  const spTree = findChild(findChild(slide.xmlRoot, 'p:cSld'), 'p:spTree');
  if (!spTree) return;
  if (shape.kind === 'line') {
    const node = buildConnectorXml(shape);
    shape.xmlNode = node;
    spTree.children.push(node);
  } else if (shape.kind === 'table' && shape.tableRows) {
    const node = buildTableFrameXml(shape);
    shape.xmlNode = node;
    spTree.children.push(node);
  } else if (shape.kind === 'group' && shape.children) {
    const node = buildGroupXml(shape);
    shape.xmlNode = node;
    spTree.children.push(node);
  } else {
    const node = buildShapeXml(shape);
    shape.xmlNode = node;
    shape.textNode = descendants(node, 'a:t')[0];
    spTree.children.push(node);
  }
}

function syncShapeXmlGeometry(shape: PptShape): void {
  if (!shape.xmlNode) return;
  const xfrm = shape.xmlNode.name === 'p:graphicFrame'
    ? findChild(shape.xmlNode, 'p:xfrm')
    : findChild(findChild(shape.xmlNode, shape.xmlNode.name === 'p:grpSp' ? 'p:grpSpPr' : 'p:spPr'), 'a:xfrm');
  if (!xfrm) return;
  if (shape.rotation) xfrm.attrs['rot'] = String(Math.round(shape.rotation * 60000));
  else delete xfrm.attrs['rot'];
  const off = findChild(xfrm, 'a:off');
  const ext = findChild(xfrm, 'a:ext');
  if (off) {
    off.attrs['x'] = String(pxToEmu(shape.x));
    off.attrs['y'] = String(pxToEmu(shape.y));
  }
  if (ext) {
    ext.attrs['cx'] = String(pxToEmu(shape.width));
    ext.attrs['cy'] = String(pxToEmu(shape.height));
  }
}

function buildParagraphNodes(shape: PptShape): XmlNode[] {
  const algnMap: Record<string, string> = { left: 'l', center: 'ctr', right: 'r', justify: 'just' };
  const pPrAttrs: Record<string, string> = {};
  if (shape.align && algnMap[shape.align]) pPrAttrs['algn'] = algnMap[shape.align];
  const rPrAttrs: Record<string, string> = {};
  if (shape.fontSizePt) rPrAttrs['sz'] = String(Math.round(shape.fontSizePt * 100));
  if (shape.bold) rPrAttrs['b'] = '1';
  if (shape.italic) rPrAttrs['i'] = '1';
  if (shape.underline) rPrAttrs['u'] = 'sng';
  const rPrChildren: XmlNode[] = [];
  if (shape.color) {
    rPrChildren.push({
      name: 'a:solidFill', attrs: {}, text: '', children: [
        { name: 'a:srgbClr', attrs: { val: shape.color.replace('#', '').toUpperCase() }, text: '', children: [] },
      ],
    });
  }
  if (shape.fontFamily) {
    rPrChildren.push({ name: 'a:latin', attrs: { typeface: shape.fontFamily }, text: '', children: [] });
  }
  const lines = (shape.text ?? '').split(/\r?\n/);
  return lines.map((line) => {
    const pPrChildren: XmlNode[] = [];
    if (shape.bullet) pPrChildren.push({ name: 'a:buChar', attrs: { char: '•' }, text: '', children: [] });
    return {
      name: 'a:p',
      attrs: {},
      text: '',
      children: [
        ...(Object.keys(pPrAttrs).length || pPrChildren.length
          ? [{ name: 'a:pPr', attrs: pPrAttrs, text: '', children: pPrChildren }]
          : []),
        {
          name: 'a:r',
          attrs: {},
          text: '',
          children: [
            { name: 'a:rPr', attrs: rPrAttrs, text: '', children: rPrChildren },
            { name: 'a:t', attrs: {}, text: line, children: [] },
          ],
        },
      ],
    };
  });
}

function buildShapeXml(shape: PptShape): XmlNode {
  const prstMap: Record<string, string> = {
    rect: 'rect',
    roundRect: 'roundRect',
    ellipse: 'ellipse',
    triangle: 'triangle',
    diamond: 'diamond',
    arrowRight: 'rightArrow',
    textbox: 'rect',
  };
  const prst = prstMap[shape.shapeType ?? 'rect'] ?? 'rect';
  const xfrmAttrs: Record<string, string> = {};
  if (shape.rotation) xfrmAttrs['rot'] = String(Math.round(shape.rotation * 60000));
  const spPrChildren: XmlNode[] = [
    {
      name: 'a:xfrm', attrs: xfrmAttrs, text: '', children: [
        { name: 'a:off', attrs: { x: String(pxToEmu(shape.x)), y: String(pxToEmu(shape.y)) }, text: '', children: [] },
        { name: 'a:ext', attrs: { cx: String(pxToEmu(shape.width)), cy: String(pxToEmu(shape.height)) }, text: '', children: [] },
      ],
    },
    { name: 'a:prstGeom', attrs: { prst }, text: '', children: [{ name: 'a:avLst', attrs: {}, text: '', children: [] }] },
  ];
  if (shape.fill) {
    const clrChildren: XmlNode[] = [];
    if (shape.opacity !== undefined && shape.opacity < 1) {
      clrChildren.push({ name: 'a:alpha', attrs: { val: String(Math.round(shape.opacity * 100000)) }, text: '', children: [] });
    }
    spPrChildren.push({
      name: 'a:solidFill', attrs: {}, text: '', children: [
        { name: 'a:srgbClr', attrs: { val: shape.fill.replace('#', '').toUpperCase() }, text: '', children: clrChildren },
      ],
    });
  } else {
    spPrChildren.push({ name: 'a:noFill', attrs: {}, text: '', children: [] });
  }
  if (shape.stroke && (shape.strokeWidth ?? 1) > 0) {
    spPrChildren.push({
      name: 'a:ln', attrs: { w: String((shape.strokeWidth ?? 1) * 12700) }, text: '', children: [
        {
          name: 'a:solidFill', attrs: {}, text: '', children: [
            { name: 'a:srgbClr', attrs: { val: shape.stroke.replace('#', '').toUpperCase() }, text: '', children: [] },
          ],
        },
      ],
    });
  }
  const cNvPrAttrs: Record<string, string> = { id: shape.id, name: shape.name ?? `Shape ${shape.id}` };
  if (shape.alt) cNvPrAttrs['descr'] = shape.alt;
  if (shape.hidden) cNvPrAttrs['hidden'] = '1';
  const cNvSpAttrs: Record<string, string> = {};
  if (shape.kind === 'text') cNvSpAttrs['txBox'] = '1';
  return {
    name: 'p:sp',
    attrs: {},
    text: '',
    children: [
      {
        name: 'p:nvSpPr', attrs: {}, text: '', children: [
          { name: 'p:cNvPr', attrs: cNvPrAttrs, text: '', children: [] },
          { name: 'p:cNvSpPr', attrs: cNvSpAttrs, text: '', children: [] },
          { name: 'p:nvPr', attrs: {}, text: '', children: [] },
        ],
      },
      { name: 'p:spPr', attrs: {}, text: '', children: spPrChildren },
      {
        name: 'p:txBody', attrs: {}, text: '', children: [
          { name: 'a:bodyPr', attrs: { wrap: 'square' }, text: '', children: [] },
          { name: 'a:lstStyle', attrs: {}, text: '', children: [] },
          ...buildParagraphNodes(shape),
        ],
      },
    ],
  };
}

function buildConnectorXml(shape: PptShape): XmlNode {
  const lnChildren: XmlNode[] = [{
    name: 'a:solidFill', attrs: {}, text: '', children: [
      { name: 'a:srgbClr', attrs: { val: (shape.stroke ?? '#1E293B').replace('#', '').toUpperCase() }, text: '', children: [] },
    ],
  }];
  if (shape.shapeType === 'arrow') {
    lnChildren.push({ name: 'a:tailEnd', attrs: { type: 'triangle' }, text: '', children: [] });
  }
  const xfrmAttrs: Record<string, string> = {};
  if (shape.rotation) xfrmAttrs['rot'] = String(Math.round(shape.rotation * 60000));
  return {
    name: 'p:cxnSp',
    attrs: {},
    text: '',
    children: [
      {
        name: 'p:nvCxnSpPr', attrs: {}, text: '', children: [
          { name: 'p:cNvPr', attrs: { id: shape.id, name: shape.name ?? `Line ${shape.id}` }, text: '', children: [] },
          { name: 'p:cNvCxnSpPr', attrs: {}, text: '', children: [] },
          { name: 'p:nvPr', attrs: {}, text: '', children: [] },
        ],
      },
      {
        name: 'p:spPr', attrs: {}, text: '', children: [
          {
            name: 'a:xfrm', attrs: xfrmAttrs, text: '', children: [
              { name: 'a:off', attrs: { x: String(pxToEmu(shape.x)), y: String(pxToEmu(shape.y)) }, text: '', children: [] },
              { name: 'a:ext', attrs: { cx: String(pxToEmu(shape.width)), cy: String(pxToEmu(shape.height)) }, text: '', children: [] },
            ],
          },
          { name: 'a:prstGeom', attrs: { prst: 'line' }, text: '', children: [{ name: 'a:avLst', attrs: {}, text: '', children: [] }] },
          { name: 'a:ln', attrs: { w: String((shape.strokeWidth ?? 2) * 12700) }, text: '', children: lnChildren },
        ],
      },
    ],
  };
}

function buildGroupXml(shape: PptShape): XmlNode {
  const kids = (shape.children ?? []).map((child) => {
    if (child.kind === 'line') return buildConnectorXml(child);
    if (child.kind === 'table' && child.tableRows) return buildTableFrameXml(child);
    return buildShapeXml(child);
  });
  return {
    name: 'p:grpSp',
    attrs: {},
    text: '',
    children: [
      {
        name: 'p:nvGrpSpPr', attrs: {}, text: '', children: [
          { name: 'p:cNvPr', attrs: { id: shape.id, name: shape.name ?? `Group ${shape.id}` }, text: '', children: [] },
          { name: 'p:cNvGrpSpPr', attrs: {}, text: '', children: [] },
          { name: 'p:nvPr', attrs: {}, text: '', children: [] },
        ],
      },
      {
        name: 'p:grpSpPr', attrs: {}, text: '', children: [
          {
            name: 'a:xfrm', attrs: {}, text: '', children: [
              { name: 'a:off', attrs: { x: String(pxToEmu(shape.x)), y: String(pxToEmu(shape.y)) }, text: '', children: [] },
              { name: 'a:ext', attrs: { cx: String(pxToEmu(shape.width)), cy: String(pxToEmu(shape.height)) }, text: '', children: [] },
              { name: 'a:chOff', attrs: { x: '0', y: '0' }, text: '', children: [] },
              { name: 'a:chExt', attrs: { cx: String(pxToEmu(shape.width)), cy: String(pxToEmu(shape.height)) }, text: '', children: [] },
            ],
          },
        ],
      },
      ...kids,
    ],
  };
}

function buildTableFrameXml(shape: PptShape): XmlNode {
  const rows = shape.tableRows ?? [['', '']];
  const colsCount = Math.max(1, ...rows.map((r) => r.length));
  const colW = Math.round(pxToEmu(shape.width) / colsCount);
  const rowH = Math.round(pxToEmu(shape.height) / Math.max(1, rows.length));
  const trNodes: XmlNode[] = rows.map((row) => ({
    name: 'a:tr',
    attrs: { h: String(rowH) },
    text: '',
    children: row.map((cell) => ({
      name: 'a:tc',
      attrs: {},
      text: '',
      children: [{
        name: 'a:txBody', attrs: {}, text: '', children: [
          { name: 'a:bodyPr', attrs: {}, text: '', children: [] },
          { name: 'a:lstStyle', attrs: {}, text: '', children: [] },
          {
            name: 'a:p', attrs: {}, text: '', children: [
              { name: 'a:r', attrs: {}, text: '', children: [{ name: 'a:t', attrs: {}, text: cell, children: [] }] },
            ],
          },
        ],
      }],
    })),
  }));
  return {
    name: 'p:graphicFrame',
    attrs: {},
    text: '',
    children: [
      {
        name: 'p:nvGraphicFramePr', attrs: {}, text: '', children: [
          { name: 'p:cNvPr', attrs: { id: shape.id, name: shape.name ?? `Table ${shape.id}` }, text: '', children: [] },
          { name: 'p:cNvGraphicFramePr', attrs: {}, text: '', children: [] },
          { name: 'p:nvPr', attrs: {}, text: '', children: [] },
        ],
      },
      {
        name: 'p:xfrm', attrs: {}, text: '', children: [
          { name: 'a:off', attrs: { x: String(pxToEmu(shape.x)), y: String(pxToEmu(shape.y)) }, text: '', children: [] },
          { name: 'a:ext', attrs: { cx: String(pxToEmu(shape.width)), cy: String(pxToEmu(shape.height)) }, text: '', children: [] },
        ],
      },
      {
        name: 'a:graphic', attrs: {}, text: '', children: [{
          name: 'a:graphicData',
          attrs: { uri: 'http://schemas.openxmlformats.org/drawingml/2006/table' },
          text: '',
          children: [{
            name: 'a:tbl', attrs: {}, text: '', children: [
              {
                name: 'a:tblGrid', attrs: {}, text: '', children: Array.from({ length: colsCount }, () => ({
                  name: 'a:gridCol', attrs: { w: String(colW) }, text: '', children: [],
                })),
              },
              ...trNodes,
            ],
          }],
        }],
      },
    ],
  };
}

export function blankSlide(): XmlNode {
  return {
    name: 'p:sld',
    attrs: {
      'xmlns:p': 'http://schemas.openxmlformats.org/presentationml/2006/main',
      'xmlns:a': 'http://schemas.openxmlformats.org/drawingml/2006/main',
      'xmlns:r': 'http://schemas.openxmlformats.org/officeDocument/2006/relationships',
    },
    text: '',
    children: [
      {
        name: 'p:cSld', attrs: {}, text: '', children: [{
          name: 'p:spTree', attrs: {}, text: '', children: [
            {
              name: 'p:nvGrpSpPr', attrs: {}, text: '', children: [
                { name: 'p:cNvPr', attrs: { id: '1', name: '' }, text: '', children: [] },
                { name: 'p:cNvGrpSpPr', attrs: {}, text: '', children: [] },
                { name: 'p:nvPr', attrs: {}, text: '', children: [] },
              ],
            },
            {
              name: 'p:grpSpPr', attrs: {}, text: '', children: [{
                name: 'a:xfrm', attrs: {}, text: '', children: [
                  { name: 'a:off', attrs: { x: '0', y: '0' }, text: '', children: [] },
                  { name: 'a:ext', attrs: { cx: '0', cy: '0' }, text: '', children: [] },
                  { name: 'a:chOff', attrs: { x: '0', y: '0' }, text: '', children: [] },
                  { name: 'a:chExt', attrs: { cx: '0', cy: '0' }, text: '', children: [] },
                ],
              }],
            },
          ],
        }],
      },
      { name: 'p:clrMapOvr', attrs: {}, text: '', children: [{ name: 'a:masterClrMapping', attrs: {}, text: '', children: [] }] },
    ],
  };
}

function blankSlideModel(doc: PptDocument): PptSlide {
  const number = nextPartNumber(doc, 'ppt/slides/slide');
  const path = `ppt/slides/slide${number}.xml`;
  return { index: 1, shapes: [], path, xmlRoot: blankSlide() };
}

function cloneSlideRoot(slide: PptSlide): XmlNode {
  return slide.xmlRoot ? cloneNode(slide.xmlRoot) : blankSlide();
}

function cloneNode(node: XmlNode): XmlNode {
  return { name: node.name, attrs: { ...node.attrs }, text: node.text, children: node.children.map(cloneNode) };
}

function cloneShapes(source: PptSlide, clonedRoot: XmlNode): PptSlide['shapes'] {
  const originalTexts = source.xmlRoot ? descendants(source.xmlRoot, 'a:t') : [];
  const clonedTexts = descendants(clonedRoot, 'a:t');
  return source.shapes.map((shape) => {
    const copy: PptShape = {
      ...shape,
      tableRows: shape.tableRows ? shape.tableRows.map((r) => [...r]) : undefined,
      chartData: shape.chartData
        ? {
            ...shape.chartData,
            categories: [...shape.chartData.categories],
            series: shape.chartData.series.map((s) => ({ ...s, values: [...s.values] })),
          }
        : undefined,
      children: shape.children ? shape.children.map((c) => ({ ...c })) : undefined,
      diagramRoot: shape.diagramRoot ? cloneNode(shape.diagramRoot) : undefined,
    };
    if (shape.textNode) {
      const index = originalTexts.indexOf(shape.textNode);
      if (index >= 0 && clonedTexts[index]) copy.textNode = clonedTexts[index];
    }
    return copy;
  });
}

function notesXml(text: string): string {
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<p:notes xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">'
    + '<p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>'
    + '<p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt x="0" cy="0"/></a:xfrm></p:grpSpPr>'
    + '<p:sp><p:nvSpPr><p:cNvPr id="2" name="Notes Placeholder"/><p:cNvSpPr><a:spLocks noGrp="1"/></p:cNvSpPr>'
    + '<p:nvPr><p:ph type="body" idx="1"/></p:nvPr></p:nvSpPr><p:spPr/><p:txBody><a:bodyPr/><a:lstStyle/>'
    + `<a:p><a:r><a:t>${escapeXml(text)}</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:notes>`;
}

function commentsXml(comments: PptComment[], authorId: number): string {
  return '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
    + '<p:cmLst xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">'
    + comments.map((comment) => {
      const repliesXml = (comment.replies ?? [])
        .map((r) => `<p:reply id="${r.id}" author="${escapeXml(r.author)}" dt="${r.date ?? ''}">${escapeXml(r.text)}</p:reply>`)
        .join('');
      return `<p:cm authorId="${authorId}" dt="${comment.date ?? new Date().toISOString()}" idx="${comment.id}"${comment.resolved ? ' resolved="1"' : ''}>`
        + `<p:pos x="10" y="10"/><p:text>${escapeXml(comment.text)}</p:text>${repliesXml}</p:cm>`;
    }).join('')
    + '</p:cmLst>';
}

function ensureAuthor(doc: PptDocument, author: string): number {
  const entries = doc.packageEntries;
  if (!entries) return 0;
  const path = 'ppt/commentAuthors.xml';
  const existing = entries.get(path);
  const root = existing ? parseExisting(existing) : null;
  const authors = root ? findChildren(findChild(root, 'p:cmAuthorLst'), 'p:cmAuthor') : [];
  const found = authors.find((node) => attr(node, 'name') === author);
  if (found) return Number(attr(found, 'id') ?? 0);
  const id = authors.length;
  const list = root ? findChild(root, 'p:cmAuthorLst') : null;
  const node: XmlNode = {
    name: 'p:cmAuthor',
    attrs: { id: String(id), name: author, initials: (author[0] ?? 'A').toUpperCase(), lastIdx: '1', clrIdx: '0' },
    text: '', children: [],
  };
  if (list) list.children.push(node);
  else {
    entries.set(path, new TextEncoder().encode('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<p:cmAuthorLst xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">'
      + `<p:cmAuthor id="${id}" name="${escapeXml(author)}" initials="${(author[0] ?? 'A').toUpperCase()}" lastIdx="1" clrIdx="0"/>`
      + '</p:cmAuthorLst>'));
    ensureOverride(entries, '/ppt/commentAuthors.xml', AUTHORS_TYPE);
    addPresentationRelationship(doc, 'rIdCommentAuthors', `${REL_PREFIX}/commentAuthors`, 'commentAuthors.xml');
    return id;
  }
  entries.set(path, new TextEncoder().encode(serializeXml(root!)));
  return id;
}

function parseExisting(bytes: Uint8Array): XmlNode {
  return parseXml(new TextDecoder('utf-8').decode(bytes));
}

function addSlideId(doc: PptDocument, relId: string): void {
  const root = doc.presentationRoot;
  const list = root ? findChild(root, 'p:sldIdLst') : null;
  if (!list) return;
  const id = list.children.reduce((max, child) => Math.max(max, Number(attr(child, 'id') ?? 0)), 255) + 1;
  list.children.push({ name: 'p:sldId', attrs: { id: String(id), 'r:id': relId }, text: '', children: [] });
}

function removeSlideId(doc: PptDocument, relId: string): void {
  const list = doc.presentationRoot ? findChild(doc.presentationRoot, 'p:sldIdLst') : null;
  if (!list) return;
  list.children = list.children.filter((child) => attr(child, 'r:id') !== relId);
}

function reorderSlideIds(doc: PptDocument): void {
  const list = doc.presentationRoot ? findChild(doc.presentationRoot, 'p:sldIdLst') : null;
  if (!list) return;
  const order = doc.slides.map((slide) => presentationRelId(doc, slide.path)).filter(Boolean) as string[];
  list.children.sort((a, b) => order.indexOf(attr(a, 'r:id') ?? '') - order.indexOf(attr(b, 'r:id') ?? ''));
}

export function addPresentationRelationship(doc: PptDocument, id: string, type: string, target: string): void {
  let rels = doc.presentationRelsRaw ?? '';
  if (!rels) {
    rels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"></Relationships>';
  }
  if (!rels.includes(`Id="${id}"`)) {
    rels = rels.replace('</Relationships>', `<Relationship Id="${id}" Type="${type}" Target="${target}"/></Relationships>`);
  }
  doc.presentationRelsRaw = rels;
  doc.packageEntries?.set('ppt/_rels/presentation.xml.rels', new TextEncoder().encode(rels));
}

function removePresentationRelationship(doc: PptDocument, id: string): void {
  if (!doc.presentationRelsRaw) return;
  doc.presentationRelsRaw = doc.presentationRelsRaw.replace(new RegExp(`<Relationship[^>]*Id="${id}"[^>]*/>`), '');
  doc.packageEntries?.set('ppt/_rels/presentation.xml.rels', new TextEncoder().encode(doc.presentationRelsRaw));
}

export function presentationRelId(doc: PptDocument, path: string | undefined): string | null {
  if (!path) return null;
  const rels = doc.presentationRelsRaw ?? '';
  const target = relativePath('ppt/presentation.xml', path);
  const match = new RegExp(`<Relationship[^>]*Id="([^"]+)"[^>]*Target="${escapeRegExp(target)}"`).exec(rels)
    ?? new RegExp(`<Relationship[^>]*Target="${escapeRegExp(target)}"[^>]*Id="([^"]+)"`).exec(rels);
  return match ? match[1] : null;
}

function nextPresentationRelId(doc: PptDocument): string {
  const rels = doc.presentationRelsRaw ?? '';
  let index = 1;
  while (rels.includes(`Id="rIdSlide${index}"`)) index++;
  return `rIdSlide${index}`;
}

export function addRelationship(doc: PptDocument, relsPath: string, id: string, type: string, target: string): void {
  const entries = doc.packageEntries;
  if (!entries) return;
  let rels = entries.get(relsPath) ? new TextDecoder('utf-8').decode(entries.get(relsPath)) : '';
  if (!rels) {
    rels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"></Relationships>';
  }
  if (!rels.includes(`Id="${id}"`)) {
    rels = rels.replace('</Relationships>', `<Relationship Id="${id}" Type="${type}" Target="${target}"/></Relationships>`);
  }
  entries.set(relsPath, new TextEncoder().encode(rels));
}

export function ensureDefaultContentType(entries: Map<string, Uint8Array>, ext: string, contentType: string): void {
  const path = '[Content_Types].xml';
  let types = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  if (!types) {
    types = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"></Types>';
  }
  if (!new RegExp(`Extension="${escapeRegExp(ext)}"`, 'i').test(types)) {
    types = types.replace('</Types>', `<Default Extension="${ext}" ContentType="${contentType}"/></Types>`);
  }
  entries.set(path, new TextEncoder().encode(types));
}

export function ensureOverride(entries: Map<string, Uint8Array>, partName: string, type: string): void {
  const path = '[Content_Types].xml';
  let types = entries.get(path) ? new TextDecoder('utf-8').decode(entries.get(path)) : '';
  if (!types) {
    types = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
      + '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"></Types>';
  }
  if (!types.includes(`PartName="${partName}"`)) {
    types = types.replace('</Types>', `<Override PartName="${partName}" ContentType="${type}"/></Types>`);
  }
  entries.set(path, new TextEncoder().encode(types));
}

export function nextPartNumber(doc: PptDocument, prefix: string, ext = 'xml'): number {
  let index = 1;
  const entries = doc.packageEntries;
  while (entries?.has(`${prefix}${index}.${ext}`)
    || doc.slides.some((slide) => slide.path === `${prefix}${index}.${ext}`)) index++;
  return index;
}

export function slideRelsPath(path: string): string {
  const slash = path.lastIndexOf('/');
  return `${path.slice(0, slash)}/_rels/${path.slice(slash + 1)}.rels`;
}

export function relativePath(basePart: string, target: string): string {
  const base = basePart.slice(0, basePart.lastIndexOf('/')).split('/');
  const parts = target.split('/');
  let common = 0;
  while (common < base.length && common < parts.length && base[common] === parts[common]) common++;
  return `${'../'.repeat(base.length - common)}${parts.slice(common).join('/')}`;
}

function reindex(doc: PptDocument): void {
  doc.slides.forEach((slide, index) => { slide.index = index + 1; });
}

function escapeXml(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}
