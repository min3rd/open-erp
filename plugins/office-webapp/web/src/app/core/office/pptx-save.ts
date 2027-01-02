import { serializeXml } from '../binary/xml';
import { readZip, writeZip, type ZipWriteEntry } from '../binary/zip';
import { PPT_EMU_PER_PX } from './ppt-geometry';
import type { PptDocument } from './types';

const XML_DECL = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>';

export async function savePptx(doc: PptDocument, original: ArrayBuffer | null): Promise<Uint8Array> {
  const zip = original ? await readZip(original) : null;
  let entries: ZipWriteEntry[] = zip
    ? zip.order.map((name) => ({ name, data: zip.entries.get(name) ?? new Uint8Array() }))
    : buildSyntheticPptxEntries(doc);
  entries = entries.filter((entry) => !doc.removedParts?.has(entry.name));

  const upsert = (name: string, data: Uint8Array) => {
    const existing = entries.find((item) => item.name === name);
    if (existing) existing.data = data;
    else entries.push({ name, data });
  };

  for (const [name, bytes] of doc.packageEntries ?? []) {
    if (/^ppt\/notesSlides\/notesSlide\d+\.xml$/.test(name)
      || /^ppt\/comments\/comment\d+\.xml$/.test(name)
      || name === 'ppt/commentAuthors.xml'
      || /^ppt\/diagrams\/.*\.xml$/.test(name)
      || /^ppt\/charts\/.*\.xml$/.test(name)
      || /^ppt\/charts\/_rels\/.*\.rels$/.test(name)
      || /^ppt\/embeddings\/.*$/.test(name)
      || /^ppt\/media\/.*$/.test(name)
      || /^ppt\/ink\/.*\.xml$/.test(name)
      || /^ppt\/theme\/.*\.xml$/.test(name)
      || /^ppt\/slideMasters\/.*\.xml$/.test(name)
      || /^ppt\/slideLayouts\/.*\.xml$/.test(name)
      || /^ppt\/slides\/_rels\/.*\.rels$/.test(name)
      || name === 'ppt/_rels/presentation.xml.rels'
      || name === '[Content_Types].xml') {
      upsert(name, bytes);
    }
  }
  for (const slide of doc.slides) {
    if (!slide.path || !slide.xmlRoot) continue;
    upsert(slide.path, new TextEncoder().encode(XML_DECL + serializeXml(slide.xmlRoot)));
    for (const shape of slide.shapes) {
      if (!shape.diagramPath || !shape.diagramRoot) continue;
      upsert(shape.diagramPath, new TextEncoder().encode(XML_DECL + serializeXml(shape.diagramRoot)));
    }
  }
  if (doc.presentationRoot) {
    upsert('ppt/presentation.xml', new TextEncoder().encode(XML_DECL + serializeXml(doc.presentationRoot)));
  }
  if (doc.presentationRelsRaw) {
    upsert('ppt/_rels/presentation.xml.rels', new TextEncoder().encode(doc.presentationRelsRaw));
  }
  return writeZip(entries);
}

function escapeXml(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function buildSyntheticPptxEntries(doc: PptDocument): ZipWriteEntry[] {
  const enc = new TextEncoder();
  const slides = doc.slides.length ? doc.slides : [{ index: 1, shapes: [] }];
  const cx = Math.round((doc.width || 1280) * PPT_EMU_PER_PX);
  const cy = Math.round((doc.height || 720) * PPT_EMU_PER_PX);
  const slideOverrides = slides.map((_, i) =>
    `<Override PartName="/ppt/slides/slide${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>`).join('');
  const contentTypes = `${XML_DECL}<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">`
    + `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>`
    + `<Default Extension="xml" ContentType="application/xml"/>`
    + `<Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>`
    + `${slideOverrides}</Types>`;
  const pkgRels = `${XML_DECL}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">`
    + `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>`
    + `</Relationships>`;
  const presRels = `${XML_DECL}<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">`
    + slides.map((_, i) =>
      `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide${i + 1}.xml"/>`).join('')
    + `</Relationships>`;
  const presXml = `${XML_DECL}<p:presentation xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">`
    + `<p:sldIdLst>${slides.map((_, i) => `<p:sldId id="${256 + i}" r:id="rId${i + 1}"/>`).join('')}</p:sldIdLst>`
    + `<p:sldSz cx="${cx}" cy="${cy}"/></p:presentation>`;
  const out: ZipWriteEntry[] = [
    { name: '[Content_Types].xml', data: enc.encode(contentTypes) },
    { name: '_rels/.rels', data: enc.encode(pkgRels) },
    { name: 'ppt/_rels/presentation.xml.rels', data: enc.encode(presRels) },
    { name: 'ppt/presentation.xml', data: enc.encode(presXml) },
  ];
  slides.forEach((slide, idx) => {
    const shapesXml = slide.shapes.map((shape, shapeIdx) => {
      const x = Math.round((shape.x ?? 80) * PPT_EMU_PER_PX);
      const y = Math.round((shape.y ?? 80) * PPT_EMU_PER_PX);
      const w = Math.round(Math.max(40, shape.width ?? 400) * PPT_EMU_PER_PX);
      const h = Math.round(Math.max(24, shape.height ?? 120) * PPT_EMU_PER_PX);
      const paras = (shape.text ?? '').split(/\r?\n/).map((line) =>
        `<a:p><a:r><a:rPr${shape.bold ? ' b="1"' : ''}${shape.fontSizePt ? ` sz="${Math.round(shape.fontSizePt * 100)}"` : ''}/><a:t>${escapeXml(line)}</a:t></a:r></a:p>`).join('');
      return `<p:sp><p:nvSpPr><p:cNvPr id="${shapeIdx + 2}" name="${escapeXml(shape.name ?? `Shape ${shapeIdx + 1}`)}"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>`
        + `<p:spPr><a:xfrm><a:off x="${x}" y="${y}"/><a:ext cx="${w}" cy="${h}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>`
        + `<p:txBody><a:bodyPr/><a:lstStyle/>${paras || '<a:p/>'}</p:txBody></p:sp>`;
    }).join('');
    const slidePath = slide.path || `ppt/slides/slide${idx + 1}.xml`;
    slide.path = slidePath;
    out.push({
      name: slidePath,
      data: enc.encode(`${XML_DECL}<p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">`
        + `<p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/>${shapesXml}</p:spTree></p:cSld></p:sld>`),
    });
  });
  return out;
}
