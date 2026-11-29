import { escapeXml, type XmlNode } from '../binary/xml';

export const CT_RPR_ORDER = [
  'w:rStyle', 'w:rFonts', 'w:b', 'w:bCs', 'w:i', 'w:iCs', 'w:caps', 'w:smallCaps',
  'w:strike', 'w:dstrike', 'w:outline', 'w:shadow', 'w:emboss', 'w:imprint',
  'w:noProof', 'w:snapToGrid', 'w:vanish', 'w:webHidden', 'w:color', 'w:spacing',
  'w:w', 'w:kern', 'w:position', 'w:sz', 'w:szCs', 'w:highlight', 'w:u',
  'w:effect', 'w:bdr', 'w:shd', 'w:fitText', 'w:vertAlign', 'w:rtl', 'w:cs',
  'w:em', 'w:lang', 'w:eastAsianLayout', 'w:specVanish', 'w:oMath', 'w:rPrChange',
] as const;

export const CT_PPR_ORDER = [
  'w:pStyle', 'w:keepNext', 'w:keepLines', 'w:pageBreakBefore', 'w:framePr', 'w:widowControl',
  'w:numPr', 'w:suppressLineNumbers', 'w:pBdr', 'w:shd', 'w:tabs', 'w:suppressAutoHyphens',
  'w:kinsoku', 'w:wordWrap', 'w:overflowPunct', 'w:topLinePunct', 'w:autoSpaceDE',
  'w:autoSpaceDN', 'w:bidi', 'w:adjustRightInd', 'w:snapToGrid', 'w:spacing', 'w:ind',
  'w:contextualSpacing', 'w:mirrorIndents', 'w:suppressOverlap', 'w:jc', 'w:textDirection',
  'w:textAlignment', 'w:textboxTightWrap', 'w:outlineLvl', 'w:divId', 'w:cnfStyle',
  'w:rPr', 'w:sectPr', 'w:pPrChange',
] as const;

export const CT_TBLPR_ORDER = [
  'w:tblStyle', 'w:tblpPr', 'w:tblOverlap', 'w:bidiVisual', 'w:tblStyleRowBandSize',
  'w:tblStyleColBandSize', 'w:tblW', 'w:jc', 'w:tblCellSpacing', 'w:tblInd',
  'w:tblBorders', 'w:shd', 'w:tblLayout', 'w:tblCellMar', 'w:tblLook', 'w:tblCaption',
  'w:tblDescription', 'w:tblPrChange',
] as const;

export const CT_TRPR_ORDER = [
  'w:cnfStyle', 'w:divId', 'w:gridBefore', 'w:gridAfter', 'w:wBefore', 'w:wAfter',
  'w:cantSplit', 'w:trHeight', 'w:tblHeader', 'w:tblCellSpacing', 'w:jc', 'w:hidden',
  'w:ins', 'w:del', 'w:trPrChange',
] as const;

export const CT_TCPR_ORDER = [
  'w:cnfStyle', 'w:tcW', 'w:gridSpan', 'w:hMerge', 'w:vMerge', 'w:tcBorders',
  'w:shd', 'w:noWrap', 'w:tcMar', 'w:textDirection', 'w:tcFitText', 'w:vAlign',
  'w:hideMark', 'w:headers', 'w:cellIns', 'w:cellDel', 'w:cellMerge', 'w:tcPrChange',
] as const;

export const CT_SECTPR_ORDER = [
  'w:headerReference', 'w:footerReference', 'w:footnotePr', 'w:endnotePr', 'w:type',
  'w:pgSz', 'w:pgMar', 'w:paperSrc', 'w:pgBorders', 'w:lnNumType', 'w:pgNumType',
  'w:cols', 'w:formProt', 'w:vAlign', 'w:noEndnote', 'w:titlePg', 'w:textDirection',
  'w:bidi', 'w:rtlGutter', 'w:docGrid', 'w:printerSettings', 'w:sectPrChange',
] as const;

export const CT_SETTINGS_ORDER = [
  'w:writeProtection', 'w:view', 'w:zoom', 'w:removePersonalInformation',
  'w:removeDateAndTime', 'w:doNotDisplayPageBoundaries', 'w:displayBackgroundShape',
  'w:printPostScriptOverText', 'w:printFractionalCharacterWidth', 'w:printFormsData',
  'w:embedTrueTypeFonts', 'w:embedSystemFonts', 'w:saveSubsetFonts', 'w:saveFormsData',
  'w:mirrorMargins', 'w:alignBordersAndEdges', 'w:bordersDoNotSurroundHeader',
  'w:bordersDoNotSurroundFooter', 'w:gutterAtTop', 'w:hideSpellingErrors',
  'w:hideGrammaticalErrors', 'w:activeWritingStyle', 'w:proofState', 'w:formsDesign',
  'w:attachedTemplate', 'w:linkStyles', 'w:stylePaneFormatFilter', 'w:stylePaneSortMethod',
  'w:documentType', 'w:mailMerge', 'w:revisionView', 'w:trackRevisions',
  'w:doNotTrackMoves', 'w:doNotTrackFormatting', 'w:documentProtection',
  'w:autoFormatOverride', 'w:styleLockTheme', 'w:styleLockQFSet', 'w:defaultTabStop',
  'w:autoHyphenation', 'w:consecutiveHyphenLimit', 'w:hyphenationZone',
  'w:doNotHyphenateCaps', 'w:showEnvelope', 'w:summaryLength', 'w:clickAndTypeStyle',
  'w:defaultTableStyle', 'w:evenAndOddHeaders', 'w:bookFoldRevPrinting',
  'w:bookFoldPrinting', 'w:bookFoldPrintingSheets', 'w:drawingGridHorizontalSpacing',
  'w:drawingGridVerticalSpacing', 'w:displayHorizontalDrawingGridEvery',
  'w:displayVerticalDrawingGridEvery', 'w:doNotUseMarginsForDrawingGridOrigin',
  'w:drawingGridHorizontalOrigin', 'w:drawingGridVerticalOrigin', 'w:doNotShadeFormData',
  'w:punctuationKerning', 'w:characterSpacingControl', 'w:printTwoOnOne',
  'w:strictFirstAndLastChars', 'w:noLineBreaksAfter', 'w:noLineBreaksBefore',
  'w:savePreviewPicture', 'w:doNotValidateAgainstSchema', 'w:saveInvalidXml',
  'w:ignoreMixedContent', 'w:alwaysShowPlaceholderText', 'w:doNotDemarcateInvalidXml',
  'w:saveXmlDataOnly', 'w:useXSLTWhenSaving', 'w:saveThroughXslt',
  'w:showXMLTags', 'w:alwaysMergeEmptyNamespace', 'w:updateFields',
  'w:hdrShapeDefaults', 'w:footnotePr', 'w:endnotePr', 'w:compat', 'w:docVars',
  'w:rsids', 'm:mathPr', 'w:uiCompat97To2003', 'w:attachedSchema', 'w:themeFontLang',
  'w:clrSchemeMapping', 'w:doNotIncludeSubdocsInStats', 'w:doNotAutoCompressPictures',
  'w:forceUpgrade', 'w:captions', 'w:readModeInkLockDown', 'w:smartTagType',
  'sl:schemaLibrary', 'w:shapeDefaults', 'w:doNotEmbedSmartTags', 'w:decimalSymbol',
  'w:listSeparator',
] as const;

export const CT_SPPR_ORDER = [
  'a:xfrm', 'a:custGeom', 'a:prstGeom', 'a:noFill', 'a:solidFill', 'a:gradFill',
  'a:blipFill', 'a:pattFill', 'a:grpFill', 'a:ln', 'a:effectLst', 'a:effectDag',
  'a:scene3d', 'a:sp3d', 'a:extLst',
] as const;

export const CT_BLIPFILL_ORDER = [
  'a:blip', 'a:srcRect', 'a:tile', 'a:stretch',
] as const;

/** Inserts or replaces a child node in strict ECMA-376 xsd:sequence order. */
export function insertInSchemaOrder(parent: XmlNode, child: XmlNode, order: readonly string[]): void {
  const existingIdx = parent.children.indexOf(child);
  if (existingIdx >= 0) parent.children.splice(existingIdx, 1);
  const rank = order.indexOf(child.name);
  if (rank < 0) {
    parent.children.push(child);
    return;
  }
  let insertAt = parent.children.length;
  for (let i = 0; i < parent.children.length; i++) {
    const r = order.indexOf(parent.children[i].name);
    if (r > rank) {
      insertAt = i;
      break;
    }
  }
  parent.children.splice(insertAt, 0, child);
}

const RELS_NS = 'http://schemas.openxmlformats.org/package/2006/relationships';
const CT_NS = 'http://schemas.openxmlformats.org/package/2006/content-types';

/** Generates a collision-free rIdN from an XML relationships string. */
export function nextRelId(relsXml: string, prefix = 'rId'): string {
  const used = new Set<number>();
  const re = /\bId="rId(\d+)"/gi;
  let match: RegExpExecArray | null;
  while ((match = re.exec(relsXml))) used.add(Number(match[1]));
  let n = 1;
  while (used.has(n)) n++;
  return `${prefix}${n}`;
}

/** Inserts a Relationship element safely (handles both </Relationships> and self-closing <Relationships .../>). */
export function insertRelationshipXml(
  relsXml: string,
  type: string,
  target: string,
  options?: { id?: string; targetMode?: string },
): { xml: string; rId: string } {
  let xml = relsXml && relsXml.includes('<Relationships')
    ? relsXml
    : `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="${RELS_NS}"></Relationships>`;
  if (/<Relationships([^>]*)\/>/.test(xml)) {
    xml = xml.replace(/<Relationships([^>]*)\/>/, '<Relationships$1></Relationships>');
  }
  const rId = options?.id && !new RegExp(`\\bId="${options.id}"`, 'i').test(xml)
    ? options.id
    : nextRelId(xml);
  const modeAttr = options?.targetMode ? ` TargetMode="${escapeXml(options.targetMode)}"` : '';
  const tag = `<Relationship Id="${escapeXml(rId)}" Type="${escapeXml(type)}" Target="${escapeXml(target)}"${modeAttr}/>`;
  if (xml.includes('</Relationships>')) {
    xml = xml.replace('</Relationships>', `${tag}</Relationships>`);
  } else {
    xml = `${xml}${tag}</Relationships>`;
  }
  return { xml, rId };
}

/** Inserts a Default or Override into [Content_Types].xml safely (handles self-closing <Types .../>). */
export function ensureContentTypeXml(
  ctXml: string,
  kind: 'Default' | 'Override',
  key: string,
  contentType: string,
): string {
  let xml = ctXml && ctXml.includes('<Types')
    ? ctXml
    : `<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="${CT_NS}"></Types>`;
  if (/<Types([^>]*)\/>/.test(xml)) {
    xml = xml.replace(/<Types([^>]*)\/>/, '<Types$1></Types>');
  }
  const escapedKey = key.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const existingRe = kind === 'Default'
    ? new RegExp(`\\bExtension=["']${escapedKey}["']`, 'i')
    : new RegExp(`\\bPartName=["']${escapedKey}["']`, 'i');
  if (existingRe.test(xml)) return xml;
  const tag = kind === 'Default'
    ? `<Default Extension="${escapeXml(key)}" ContentType="${escapeXml(contentType)}"/>`
    : `<Override PartName="${escapeXml(key)}" ContentType="${escapeXml(contentType)}"/>`;
  return xml.replace('</Types>', `${tag}</Types>`);
}
