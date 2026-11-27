import { descendants, findChild, type XmlNode } from '../binary/xml';
import type { WordRun } from './types';
import { setImageAlt } from './word-accessibility';
import { CT_BLIPFILL_ORDER, CT_SPPR_ORDER, insertInSchemaOrder } from './word-ooxml-util';

const EMU_PER_PX = 9525;

/** Alt text on pictures/shapes: model plus the OOXML part Word reads. */
export function setRunAlt(run: WordRun, alt: string): void {
  const value = alt.trim();
  run.alt = value || undefined;
  if (!run.xmlNode) return;
  // Word writes the alt text on both the drawing docPr and the picture cNvPr.
  for (const node of [...descendants(run.xmlNode, 'pic:cNvPr'), ...descendants(run.xmlNode, 'wp:docPr')]) {
    setImageAlt(node, value);
  }
}

/** Fill/outline colour for a `wps:wsp` shape, mirrored into DrawingML. */
export function setShapeColor(run: WordRun, kind: 'fill' | 'outline', color: string): boolean {
  if (!run.textBox) return false;
  run.textBox = { ...run.textBox, [kind]: color };
  const spPr = run.xmlNode ? descendants(run.xmlNode, 'wps:spPr')[0] : undefined;
  if (!spPr) return true;
  const hex = color.replace('#', '').toUpperCase();
  let solid: XmlNode | null = null;
  if (kind === 'fill') {
    removeChild(spPr, 'a:noFill');
    solid = findChild(spPr, 'a:solidFill');
    if (!solid) {
      solid = { name: 'a:solidFill', attrs: {}, text: '', children: [] };
      insertInSchemaOrder(spPr, solid, CT_SPPR_ORDER);
    }
  } else {
    let line = findChild(spPr, 'a:ln');
    if (!line) {
      line = { name: 'a:ln', attrs: { w: '12700' }, text: '', children: [] };
      insertInSchemaOrder(spPr, line, CT_SPPR_ORDER);
    }
    solid = findChild(line, 'a:solidFill');
    if (!solid) {
      solid = { name: 'a:solidFill', attrs: {}, text: '', children: [] };
      line.children.push(solid);
    }
  }
  let swatch = findChild(solid, 'a:srgbClr');
  if (!swatch) {
    swatch = { name: 'a:srgbClr', attrs: { val: hex }, text: '', children: [] };
    solid.children.push(swatch);
  }
  swatch.attrs['val'] = hex;
  return true;
}

/** Width/height in CSS pixels for a picture or shape, persisted as EMU extents. */
export function resizeRunObject(run: WordRun, width: number, height: number): void {
  const w = Math.max(8, Math.round(width));
  const h = Math.max(8, Math.round(height));
  if (run.textBox) {
    run.textBox = { ...run.textBox, width: w, height: h };
    if (run.xmlNode) {
      const ext = descendants(run.xmlNode, 'a:ext')[0];
      if (ext) { ext.attrs['cx'] = String(w * EMU_PER_PX); ext.attrs['cy'] = String(h * EMU_PER_PX); }
      const extent = descendants(run.xmlNode, 'wp:extent')[0];
      if (extent) { extent.attrs['cx'] = String(w * EMU_PER_PX); extent.attrs['cy'] = String(h * EMU_PER_PX); }
    }
    return;
  }
  run.imageWidth = w;
  run.imageHeight = h;
  if (run.xmlNode) {
    const extent = descendants(run.xmlNode, 'wp:extent')[0];
    if (extent) { extent.attrs['cx'] = String(w * EMU_PER_PX); extent.attrs['cy'] = String(h * EMU_PER_PX); }
    const picSpPr = descendants(run.xmlNode, 'pic:spPr')[0];
    const xfrm = picSpPr ? findChild(picSpPr, 'a:xfrm') : undefined;
    const ext = xfrm ? findChild(xfrm, 'a:ext') : undefined;
    if (ext) { ext.attrs['cx'] = String(w * EMU_PER_PX); ext.attrs['cy'] = String(h * EMU_PER_PX); }
  }
}

export type PictureStyleId = NonNullable<WordRun['pictureStyle']>;

export interface PictureStylePreset {
  id: PictureStyleId;
  labelKey: string;
  /** Thumbnail treatment in the gallery (CSS). */
  kind: 'frameWhite' | 'frameBlack' | 'frameGray' | 'double' | 'shadow' | 'soft' | 'bevel' | 'reflect' | 'round' | 'oval';
  geom: 'rect' | 'roundRect' | 'ellipse';
  border?: { color: string; widthPx: number; cmpd?: 'dbl' | 'thickThin' };
  shadow?: boolean;
  softEdgePx?: number;
  reflection?: boolean;
  bevel?: boolean;
}

/** Word web's Picture Styles gallery, in Word's order (Clear Style is `null`). */
export const PICTURE_STYLE_CATALOG: PictureStylePreset[] = [
  { id: 'simpleFrame', labelKey: 'office.word.picture.styleSimpleFrame', kind: 'frameWhite', geom: 'rect', border: { color: 'FFFFFF', widthPx: 4 }, shadow: true },
  { id: 'beveledMatte', labelKey: 'office.word.picture.styleBeveledMatte', kind: 'bevel', geom: 'rect', border: { color: 'FFFFFF', widthPx: 8 }, bevel: true },
  { id: 'metalFrame', labelKey: 'office.word.picture.styleMetalFrame', kind: 'frameGray', geom: 'rect', border: { color: 'A6A6A6', widthPx: 5 } },
  { id: 'dropShadow', labelKey: 'office.word.picture.styleDropShadow', kind: 'shadow', geom: 'rect', shadow: true },
  { id: 'reflectedRounded', labelKey: 'office.word.picture.styleReflectedRounded', kind: 'reflect', geom: 'roundRect', border: { color: 'FFFFFF', widthPx: 3 }, shadow: true, reflection: true },
  { id: 'softEdgeRectangle', labelKey: 'office.word.picture.styleSoftEdgeRectangle', kind: 'soft', geom: 'rect', softEdgePx: 12 },
  { id: 'doubleFrameBlack', labelKey: 'office.word.picture.styleDoubleFrameBlack', kind: 'double', geom: 'rect', border: { color: '000000', widthPx: 5, cmpd: 'dbl' } },
  { id: 'thickMatteBlack', labelKey: 'office.word.picture.styleThickMatteBlack', kind: 'frameBlack', geom: 'rect', border: { color: '000000', widthPx: 12 }, bevel: true },
  { id: 'simpleFrameBlack', labelKey: 'office.word.picture.styleSimpleFrameBlack', kind: 'frameBlack', geom: 'rect', border: { color: '000000', widthPx: 4 } },
  { id: 'beveledOvalBlack', labelKey: 'office.word.picture.styleBeveledOvalBlack', kind: 'bevel', geom: 'ellipse', border: { color: '000000', widthPx: 8 }, bevel: true },
  { id: 'compoundFrameBlack', labelKey: 'office.word.picture.styleCompoundFrameBlack', kind: 'double', geom: 'rect', border: { color: '000000', widthPx: 5, cmpd: 'thickThin' } },
  { id: 'moderateFrameBlack', labelKey: 'office.word.picture.styleModerateFrameBlack', kind: 'frameBlack', geom: 'rect', border: { color: '000000', widthPx: 6 } },
  { id: 'centerShadowRectangle', labelKey: 'office.word.picture.styleCenterShadowRectangle', kind: 'shadow', geom: 'rect', shadow: true },
  { id: 'roundedDiagonalCornerWhite', labelKey: 'office.word.picture.styleRoundedDiagonalCornerWhite', kind: 'round', geom: 'roundRect', border: { color: 'FFFFFF', widthPx: 3 } },
  { id: 'snipDiagonalCornerWhite', labelKey: 'office.word.picture.styleSnipDiagonalCornerWhite', kind: 'round', geom: 'roundRect', border: { color: 'FFFFFF', widthPx: 3 } },
  { id: 'moderateFrameWhite', labelKey: 'office.word.picture.styleModerateFrameWhite', kind: 'frameWhite', geom: 'rect', border: { color: 'FFFFFF', widthPx: 6 } },
  { id: 'rotatedWhite', labelKey: 'office.word.picture.styleRotatedWhite', kind: 'frameWhite', geom: 'rect', border: { color: 'FFFFFF', widthPx: 4 } },
  { id: 'perspectiveShadowWhite', labelKey: 'office.word.picture.stylePerspectiveShadowWhite', kind: 'reflect', geom: 'rect', border: { color: 'FFFFFF', widthPx: 3 }, shadow: true, reflection: true },
  { id: 'relaxedPerspectiveWhite', labelKey: 'office.word.picture.styleRelaxedPerspectiveWhite', kind: 'reflect', geom: 'rect', border: { color: 'FFFFFF', widthPx: 3 }, shadow: true, reflection: true },
  { id: 'softEdgeOval', labelKey: 'office.word.picture.styleSoftEdgeOval', kind: 'soft', geom: 'ellipse', softEdgePx: 12 },
  { id: 'bevelRectangle', labelKey: 'office.word.picture.styleBevelRectangle', kind: 'bevel', geom: 'rect', bevel: true, shadow: true },
  { id: 'bevelPerspective', labelKey: 'office.word.picture.styleBevelPerspective', kind: 'bevel', geom: 'rect', bevel: true, shadow: true, reflection: true },
  { id: 'reflectedPerspectiveRight', labelKey: 'office.word.picture.styleReflectedPerspectiveRight', kind: 'reflect', geom: 'rect', shadow: true, reflection: true },
  { id: 'bevelPerspectiveLeftWhite', labelKey: 'office.word.picture.styleBevelPerspectiveLeftWhite', kind: 'bevel', geom: 'rect', border: { color: 'FFFFFF', widthPx: 4 }, bevel: true, shadow: true },
  { id: 'reflectedBevelBlack', labelKey: 'office.word.picture.styleReflectedBevelBlack', kind: 'reflect', geom: 'rect', border: { color: '000000', widthPx: 5 }, bevel: true, shadow: true, reflection: true },
  { id: 'reflectedBevelWhite', labelKey: 'office.word.picture.styleReflectedBevelWhite', kind: 'reflect', geom: 'rect', border: { color: 'FFFFFF', widthPx: 5 }, bevel: true, shadow: true, reflection: true },
  { id: 'metalRoundedRectangle', labelKey: 'office.word.picture.styleMetalRoundedRectangle', kind: 'round', geom: 'roundRect', border: { color: 'A6A6A6', widthPx: 6 } },
  { id: 'metalOval', labelKey: 'office.word.picture.styleMetalOval', kind: 'oval', geom: 'ellipse', border: { color: 'A6A6A6', widthPx: 6 } },
];

const PRESET_BY_ID = new Map(PICTURE_STYLE_CATALOG.map((preset) => [preset.id, preset]));
const STYLE_MARKER_URI = 'urn:openerp:pictureStyle';

/** Applies one of Word's picture styles to the model and DrawingML. */
export function setPictureStyle(run: WordRun, style: PictureStyleId | null): boolean {
  if (!run.imagePath) return false;
  const spPr = run.xmlNode ? descendants(run.xmlNode, 'pic:spPr')[0] : undefined;
  run.pictureStyle = style ?? undefined;
  if (!style) {
    run.pictureBorder = undefined;
    if (spPr) {
      removeChild(spPr, 'a:ln');
      removeChild(spPr, 'a:effectLst');
      removeChild(spPr, 'a:sp3d');
      removeStyleMarker(spPr);
      setPrst(spPr, 'rect');
    }
    return true;
  }
  const preset = PRESET_BY_ID.get(style);
  if (!preset) return false;
  run.pictureBorder = preset.border
    ? { color: `#${preset.border.color}`, widthPx: preset.border.widthPx }
    : undefined;
  if (!spPr) return true;
  setPrst(spPr, preset.geom);
  if (preset.border) writePictureLine(spPr, preset.border.color, preset.border.widthPx, preset.border.cmpd);
  else removeChild(spPr, 'a:ln');
  writePictureEffects(spPr, preset);
  writeStyleMarker(spPr, style);
  return true;
}

/** Custom picture outline; `color = null` removes the outline. */
export function setPictureBorder(run: WordRun, color: string | null, widthPx = 2): boolean {
  if (!run.imagePath) return false;
  const spPr = run.xmlNode ? descendants(run.xmlNode, 'pic:spPr')[0] : undefined;
  if (!color) {
    run.pictureBorder = undefined;
    run.pictureStyle = undefined;
    if (spPr) removeChild(spPr, 'a:ln');
    return true;
  }
  const hex = color.replace('#', '').toUpperCase();
  run.pictureBorder = { color: `#${hex}`, widthPx };
  run.pictureStyle = undefined;
  if (spPr) {
    writePictureLine(spPr, hex, widthPx);
    removeStyleMarker(spPr);
  }
  return true;
}

/** a:srcRect crop, percentages measured from each edge (0-100). */
export function setPictureCrop(run: WordRun, crop: { left: number; top: number; right: number; bottom: number } | null): boolean {
  if (!run.imagePath) return false;
  const clamp = (value: number): number => Math.max(0, Math.min(49, Math.round(value)));
  const next = crop
    ? { left: clamp(crop.left), top: clamp(crop.top), right: clamp(crop.right), bottom: clamp(crop.bottom) }
    : null;
  run.pictureCrop = next && (next.left || next.top || next.right || next.bottom) ? next : undefined;
  const blipFill = run.xmlNode ? descendants(run.xmlNode, 'pic:blipFill')[0] : undefined;
  if (!blipFill) return true;
  const srcRect = findChild(blipFill, 'a:srcRect');
  if (!run.pictureCrop) {
    if (srcRect) removeChild(blipFill, 'a:srcRect');
    return true;
  }
  const node = srcRect ?? { name: 'a:srcRect', attrs: {}, text: '', children: [] };
  node.attrs['l'] = String(run.pictureCrop.left * 1000);
  node.attrs['t'] = String(run.pictureCrop.top * 1000);
  node.attrs['r'] = String(run.pictureCrop.right * 1000);
  node.attrs['b'] = String(run.pictureCrop.bottom * 1000);
  if (!srcRect) insertInSchemaOrder(blipFill, node, CT_BLIPFILL_ORDER);
  return true;
}

/** a:alphaModFix on the blip: Word's Format Picture Transparency percentage. */
export function setPictureTransparency(run: WordRun, percent: number): boolean {
  if (!run.imagePath) return false;
  const value = Math.max(0, Math.min(100, Math.round(percent)));
  run.transparency = value || undefined;
  const blip = run.xmlNode ? descendants(run.xmlNode, 'a:blip')[0] : undefined;
  if (!blip) return true;
  removeChild(blip, 'a:alphaModFix');
  if (value > 0) {
    const alphaNode: XmlNode = {
      name: 'a:alphaModFix', attrs: { amt: String((100 - value) * 1000) }, text: '', children: [],
    };
    const extIdx = blip.children.findIndex((c) => c.name === 'a:extLst');
    if (extIdx >= 0) blip.children.splice(extIdx, 0, alphaNode);
    else blip.children.push(alphaNode);
  }
  return true;
}

/** a:xfrm/@rot on the picture (degrees, 0-359), rounded like Word's Degree field. */
export function setPictureRotation(run: WordRun, degrees: number): boolean {
  if (!run.imagePath) return false;
  const value = ((Math.round(degrees) % 360) + 360) % 360;
  run.rotate = value || undefined;
  const spPr = run.xmlNode ? descendants(run.xmlNode, 'pic:spPr')[0] : undefined;
  const xfrm = spPr ? findChild(spPr, 'a:xfrm') : undefined;
  if (!xfrm) return true;
  if (value) xfrm.attrs['rot'] = String(value * 60000);
  else delete xfrm.attrs['rot'];
  return true;
}

export type PictureCropHandle = 'nw' | 'n' | 'ne' | 'w' | 'e' | 'sw' | 's' | 'se';export type PictureCropRect = NonNullable<WordRun['pictureCrop']>;

/** Word's Format Picture crop fields are pixels; a:srcRect stores percentages. */
export function cropToPixels(width: number, height: number, crop: PictureCropRect | null): { top: number; bottom: number; left: number; right: number } {
  const px = (percent: number, total: number): number => Math.round((percent / 100) * Math.max(1, total));
  return {
    top: px(crop?.top ?? 0, height),
    bottom: px(crop?.bottom ?? 0, height),
    left: px(crop?.left ?? 0, width),
    right: px(crop?.right ?? 0, width),
  };
}

/** Pixel crop amounts -> a:srcRect percentages, clamped so the image never disappears. */
export function cropFromPixels(
  width: number, height: number, px: { top: number; bottom: number; left: number; right: number },
): PictureCropRect {
  const percent = (value: number, total: number): number => Math.max(0, Math.min(49, Math.round((value / Math.max(1, total)) * 100)));
  return {
    top: percent(px.top, height),
    bottom: percent(px.bottom, height),
    left: percent(px.left, width),
    right: percent(px.right, width),
  };
}

/**
 * New a:srcRect while dragging one crop handle: dragging the west/north edge in
 * grows that side, the east/south edge out grows the opposite side. Each edge
 * clamps to 49% so the visible image never disappears.
 */
export function cropFromDrag(
  start: PictureCropRect, handle: PictureCropHandle, dxPct: number, dyPct: number,
): PictureCropRect {
  const clamp = (value: number): number => Math.max(0, Math.min(49, Math.round(value)));
  const next = { ...start };
  if (handle === 'w' || handle === 'nw' || handle === 'sw') next.left = clamp(start.left + dxPct);
  if (handle === 'e' || handle === 'ne' || handle === 'se') next.right = clamp(start.right - dxPct);
  if (handle === 'n' || handle === 'nw' || handle === 'ne') next.top = clamp(start.top + dyPct);
  if (handle === 's' || handle === 'sw' || handle === 'se') next.bottom = clamp(start.bottom - dyPct);
  return next;
}

function setPrst(spPr: XmlNode, prst: string): void {
  const geom = findChild(spPr, 'a:prstGeom')
    ?? { name: 'a:prstGeom', attrs: {}, text: '', children: [{ name: 'a:avLst', attrs: {}, text: '', children: [] }] };
  geom.attrs['prst'] = prst;
  insertInSchemaOrder(spPr, geom, CT_SPPR_ORDER);
}

function writePictureLine(spPr: XmlNode, hex: string, widthPx: number, cmpd?: 'dbl' | 'thickThin'): void {
  const line = findChild(spPr, 'a:ln') ?? { name: 'a:ln', attrs: {}, text: '', children: [] };
  line.attrs['w'] = String(Math.max(1, widthPx) * EMU_PER_PX);
  if (cmpd) line.attrs['cmpd'] = cmpd;
  else delete line.attrs['cmpd'];
  const fill = findChild(line, 'a:solidFill') ?? { name: 'a:solidFill', attrs: {}, text: '', children: [] };
  const swatch = findChild(fill, 'a:srgbClr') ?? { name: 'a:srgbClr', attrs: {}, text: '', children: [] };
  swatch.attrs['val'] = hex.replace('#', '').toUpperCase();
  if (!findChild(fill, 'a:srgbClr')) fill.children.push(swatch);
  if (!findChild(line, 'a:solidFill')) line.children.unshift(fill);
  insertInSchemaOrder(spPr, line, CT_SPPR_ORDER);
}

/** a:effectLst (shadow / soft edge / reflection) plus a:sp3d bevel for Word's 3D styles. */
function writePictureEffects(spPr: XmlNode, preset: PictureStylePreset): void {
  removeChild(spPr, 'a:effectLst');
  if (preset.shadow || preset.softEdgePx || preset.reflection) {
    const effect: XmlNode = { name: 'a:effectLst', attrs: {}, text: '', children: [] };
    if (preset.shadow) {
      effect.children.push({
        name: 'a:outerShdw', text: '', attrs: {
          blurRad: '50800', dist: '25400', dir: '5400000', rotWithShape: '0',
        },
        children: [{
          name: 'a:srgbClr', attrs: { val: '000000' }, text: '',
          children: [{ name: 'a:alpha', attrs: { val: '38000' }, text: '', children: [] }],
        }],
      });
    }
    if (preset.softEdgePx) {
      effect.children.push({
        name: 'a:softEdge', attrs: { rad: String(preset.softEdgePx * EMU_PER_PX) }, text: '', children: [],
      });
    }
    if (preset.reflection) {
      effect.children.push({
        name: 'a:reflection', attrs: {
          blurRad: '6350', stA: '52000', stPos: '0', endA: '300', endPos: '35000',
          dist: '0', dir: '5400000', sy: '-100000', algn: 'bl', rotWithShape: '0',
        }, text: '', children: [],
      });
    }
    insertInSchemaOrder(spPr, effect, CT_SPPR_ORDER);
  }
  removeChild(spPr, 'a:sp3d');
  if (preset.bevel) {
    insertInSchemaOrder(spPr, {
      name: 'a:sp3d', attrs: {}, text: '', children: [
        { name: 'a:bevelT', attrs: { w: '63500', h: '25400' }, text: '', children: [] },
      ],
    }, CT_SPPR_ORDER);
  }
}

/** Word ignores unknown a:ext entries; this keeps the exact gallery preset id. */
function writeStyleMarker(spPr: XmlNode, style: PictureStyleId): void {
  const extLst = findChild(spPr, 'a:extLst')
    ?? { name: 'a:extLst', attrs: {}, text: '', children: [] };
  extLst.children = extLst.children.filter((child) => child.name !== 'a:ext' || child.attrs['uri'] !== STYLE_MARKER_URI);
  extLst.children.push({
    name: 'a:ext', attrs: { uri: STYLE_MARKER_URI }, text: '', children: [
      { name: 'openerp:pictureStyle', attrs: { 'xmlns:openerp': 'urn:openerp:pictureStyle', val: style }, text: '', children: [] },
    ],
  });
  insertInSchemaOrder(spPr, extLst, CT_SPPR_ORDER);
}

/** Reads the openerp picture-style marker when the part carries one. */
export function readPictureStyleMarker(spPr: XmlNode | undefined): PictureStyleId | undefined {
  if (!spPr) return undefined;
  const ext = descendants(spPr, 'a:ext').find((node) => node.attrs['uri'] === STYLE_MARKER_URI);
  const val = ext ? ext.children[0]?.attrs['val'] : undefined;
  return val && PRESET_BY_ID.has(val as PictureStyleId) ? (val as PictureStyleId) : undefined;
}

function removeStyleMarker(spPr: XmlNode): void {
  const extLst = findChild(spPr, 'a:extLst');
  if (!extLst) return;
  extLst.children = extLst.children.filter((child) => !(child.name === 'a:ext' && child.attrs['uri'] === STYLE_MARKER_URI));
  if (!extLst.children.length) removeChild(spPr, 'a:extLst');
}

function removeChild(parent: XmlNode, name: string): void {
  parent.children = parent.children.filter((child) => child.name !== name);
}
