import { FLUENT_ICON_PATHS } from './word-fluent-icons';
import { OFFICE_ICON_PATHS, OFFICE_ICON_SVG } from './word-office-icons';
import { WORD_ACCENT_TABLE_PRESETS } from './word-tables';

export type WordRibbonTabId =
  | 'home' | 'insert' | 'table' | 'tableLayout' | 'picture' | 'shape' | 'draw' | 'design' | 'layout' | 'references' | 'mailings' | 'review'
  | 'view' | 'help';

export interface WordRibbonItem {
  /** Stable command id dispatched through `runWordCommand`. */
  id: string;
  labelKey: string;
  /** Short typographic glyph rendered above/before the label (no emoji). */
  glyph?: string;
  /** Office-style large button: glyph/label stacked. */
  large?: boolean;
  /** Icon-only small button (Office compact toolbar). */
  compact?: boolean;
  /** Custom control rendered by the template instead of a plain button. */
  control?: 'fontName' | 'fontSize' | 'fontColor' | 'highlight' | 'style' | 'spacing'
  | 'margins' | 'orientation' | 'pageSize' | 'columns' | 'lineNumbers' | 'zoom' | 'shading' | 'hyphenation' | 'borderLine'
  | 'tableGrid' | 'alignMenu' | 'spacingMenu' | 'bordersMenu' | 'stylePicker' | 'marginsMenu' | 'orientationMenu'
  | 'pageSizeMenu' | 'columnsMenu' | 'breaksMenu' | 'markupMenu' | 'commentFilterMenu' | 'zoomMenu' | 'pageColorMenu' | 'moreHome'
  | 'metricSpin' | 'lineNumbersMenu' | 'layoutMore'
  | 'tableStyleMore' | 'tableColor' | 'styleOptions' | 'cellShading' | 'tableMore'
  | 'lockAspect' | 'pictureBorder' | 'pictureCrop' | 'pictureStylesMore' | 'specialIndent' | 'multilevelList';
  /** Office command shown but unavailable in the browser implementation. */
  disabled?: boolean;
  /** Kept for Alt+Q only: Word web's ribbon does not show it (e.g. Sort in Paragraph). */
  hiddenFromRibbon?: boolean;
  /** Small button that keeps its icon next to the label (Word's Find/Replace). */
  labeled?: boolean;
  /** Ribbon row this item belongs to (1-based); items without a row share row 1. */
  row?: number;
  /** Compact 24 px row (icon beside the label) instead of Word's big 74 px button. */
  compactRow?: boolean;
  /** Gallery thumbnail treatment (picture styles). */
  kind?: string;
  /** Word shows a caret on split buttons (Paste, Find, Replace, Select). */
  caret?: boolean;
  /** Tooltip explaining why a disabled command is unavailable. */
  hintKey?: string;
}

export interface WordRibbonGroup {
  id: string;
  labelKey: string;
  /** Word's small dialog launcher at the group's bottom-right corner. */
  launcher?: 'format' | 'paragraph' | 'find' | 'clipboard' | 'styles';
  items: WordRibbonItem[];
}

export interface WordRibbonTab {
  id: WordRibbonTabId;
  labelKey: string;
  groups: WordRibbonGroup[];
}

const it = (
  id: string, labelKey: string, glyph?: string, large?: boolean,
  control?: WordRibbonItem['control'], compact?: boolean, disabled?: boolean, hintKey?: string,
  row?: number,
): WordRibbonItem => ({ id, labelKey, glyph, large, control, compact, disabled, hintKey, row });

export const WORD_RIBBON: WordRibbonTab[] = [
  {
    id: 'home',
    labelKey: 'office.ribbon.home',
    groups: [
      {
        id: 'clipboard',
        labelKey: 'office.rb.group.clipboard',
        launcher: 'clipboard',
        items: [
          // One row: the classic grid in styles.css puts Paste across three rows
          // and stacks Cut/Copy/Format Painter beside it. Separate row numbers
          // made each button a full-height row, so the group grew to 226 px and
          // Copy / Format Painter were clipped out of the ribbon.
          { id: 'paste', labelKey: 'office.rb.paste', large: true, caret: true },
          it('cut', 'office.rb.cut', undefined, false, undefined, true),
          it('copy', 'office.rb.copy', undefined, false, undefined, true),
          it('painter', 'office.word.formatPainter', undefined, false, undefined, true),
        ],
      },
      {
        id: 'font',
        labelKey: 'office.rb.group.font',
        launcher: 'format',
        items: [
          it('fontName', 'office.rb.fontName', undefined, false, 'fontName', undefined, undefined, undefined, 1),
          it('fontSize', 'office.rb.fontSize', undefined, false, 'fontSize', undefined, undefined, undefined, 1),
          it('growFont', 'office.word.growFont', undefined, false, undefined, true, undefined, undefined, 1),
          it('shrinkFont', 'office.word.shrinkFont', undefined, false, undefined, true, undefined, undefined, 1),
          it('clearFormat', 'office.word.clearFormat', undefined, false, undefined, true, undefined, undefined, 1),
          it('bold', 'office.word.bold', undefined, false, undefined, true, undefined, undefined, 2),
          it('italic', 'office.word.italic', undefined, false, undefined, true, undefined, undefined, 2),
          it('underline', 'office.word.underline', undefined, false, undefined, true, undefined, undefined, 2),
          it('strike', 'office.word.strike', undefined, false, undefined, true, undefined, undefined, 2),
          it('subscript', 'office.word.subscript', undefined, false, undefined, true, undefined, undefined, 2),
          it('superscript', 'office.word.superscript', undefined, false, undefined, true, undefined, undefined, 2),
          { id: 'changeCase', labelKey: 'office.word.changeCase', row: 2, caret: true, compact: true },
          it('highlight', 'office.word.highlight', undefined, false, 'highlight', undefined, undefined, undefined, 2),
          it('fontColor', 'office.rb.fontColor', undefined, false, 'fontColor', undefined, undefined, undefined, 2),
        ],
      },
      {
        id: 'paragraph',
        labelKey: 'office.rb.group.paragraph',
        launcher: 'paragraph',
        items: [
          { id: 'bullets', labelKey: 'office.word.list.bullet', compact: true, row: 1, caret: true },
          { id: 'numbering', labelKey: 'office.word.list.number', compact: true, row: 1, caret: true }, { id: 'multilevelList', labelKey: 'office.word.list.multilevel', compact: true, row: 1, control: 'multilevelList' }, it('checklist', 'office.rb.checklist', undefined, false, undefined, true, undefined, undefined, 1),
          it('indentDec', 'office.rb.indentDec', undefined, false, undefined, true, undefined, undefined, 1),
          it('indentInc', 'office.rb.indentInc', undefined, false, undefined, true, undefined, undefined, 1),
          it('textDirectionLtr', 'office.word.textDirection.ltr', undefined, false, undefined, true, undefined, undefined, 1),
          it('textDirectionRtl', 'office.word.textDirection.rtl', undefined, false, undefined, true, undefined, undefined, 1),
          it('showMarks', 'office.rb.showMarks', undefined, false, undefined, true, undefined, undefined, 1),
          it('alignLeft', 'office.word.align.left', undefined, false, undefined, true, undefined, undefined, 2),
          it('alignCenter', 'office.word.align.center', undefined, false, undefined, true, undefined, undefined, 2),
          it('alignRight', 'office.word.align.right', undefined, false, undefined, true, undefined, undefined, 2),
          it('alignJustify', 'office.word.align.justify', undefined, false, undefined, true, undefined, undefined, 2),
          it('spacing', 'office.word.lineSpacing', undefined, false, 'spacing', undefined, undefined, undefined, 2),
          { id: 'specialIndent', labelKey: 'office.word.specialIndent', compact: true, row: 2, control: 'specialIndent', caret: true },
          { id: 'paragraphBorders', labelKey: 'office.rb.paragraphBorders', compact: true, row: 2, caret: true },
          it('shading', 'office.rb.shading', undefined, false, 'shading', undefined, undefined, undefined, 2),
          { id: 'sortParagraphs', labelKey: 'office.rb.sort', compact: true, row: 2, hiddenFromRibbon: true },          { id: 'paragraphOptions', labelKey: 'office.rb.paragraphOptions', compact: true, row: 2, hiddenFromRibbon: true },        ],
      },
      {
        id: 'styles',
        labelKey: 'office.rb.group.styles',
        launcher: 'styles',
        items: [
          it('style', 'office.word.style', undefined, false, 'style'),
        ],
      },
      {
        id: 'editing',
        labelKey: 'office.rb.group.editing',
        launcher: 'find',
        items: [
          { id: 'find', labelKey: 'office.rb.find', labeled: true, caret: true, row: 1 },
          { id: 'replace', labelKey: 'office.rb.replace', labeled: true, row: 2 },
          { id: 'selectAll', labelKey: 'office.word.select', labeled: true, caret: true, row: 3 },
        ],
      },
    ],
  },
  {
    id: 'insert',
    labelKey: 'office.ribbon.insert',
    groups: [
      {
        id: 'pages',
        labelKey: 'office.rb.group.pages',
        items: [
          it('coverPage', 'office.rb.coverPage', undefined, true),
          it('blankPage', 'office.rb.blankPage', undefined, true),
          it('pageBreak', 'office.word.pageBreak', undefined, true),
        ],
      },
      {
        id: 'tables',
        labelKey: 'office.rb.group.tables',
        items: [it('table', 'office.word.insertTable', undefined, true)],
      },
      {
        id: 'illustrations',
        labelKey: 'office.rb.group.illustrations',
        items: [
          it('picture', 'office.word.insertImage', undefined, true),
          it('shapes', 'office.rb.shapes', undefined, true),
          it('icons', 'office.rb.icons', undefined, true),
          it('smartArt', 'office.rb.smartArt', undefined, true),
          it('chart', 'office.rb.chart', undefined, true),
          it('drawing', 'office.rb.drawing', undefined, true),
        ],
      },
      {
        id: 'media',
        labelKey: 'office.rb.group.media',
        items: [it('video', 'office.word.video', undefined, true)],
      },
      {
        id: 'links',
        labelKey: 'office.rb.group.links',
        items: [
          it('link', 'office.word.link', undefined, true),
          it('bookmark', 'office.rb.bookmark', undefined, true),
          it('crossReference', 'office.rb.crossReference', undefined, true),
          it('insertTocInsert', 'office.word.toc', undefined, true),
        ],
      },
      {
        id: 'comments',
        labelKey: 'office.rb.group.comments',
        items: [it('newComment', 'office.rb.newComment', undefined, true)],
      },
      {
        id: 'headerFooter',
        labelKey: 'office.rb.group.headerFooter',
        items: [
          it('header', 'office.rb.header', undefined, true),
          it('footer', 'office.rb.footer', undefined, true),
          it('pageNumber', 'office.rb.pageNumber', undefined, true),
        ],
      },
      {
        id: 'text',
        labelKey: 'office.rb.group.text',
        items: [
          it('textBox', 'office.rb.textBox', undefined, true),
          it('equation', 'office.word.equation', undefined, true),
          it('symbol', 'office.word.symbol', undefined, true),
          it('emoji', 'office.rb.emoji', undefined, true),
        ],
      },
    ],
  },
  {
    id: 'table',
    labelKey: 'office.ribbon.tableDesign',
    groups: [
      {
        id: 'tableStyle',
        labelKey: 'office.rb.group.tableStyle',
        items: [
          it('tableStyleGrid', 'office.word.table.styleGrid', undefined, true),
          it('tableStyleHeader', 'office.word.table.styleHeader', undefined, true),
          it('tableStyleBanded', 'office.word.table.styleBanded', undefined, true),
          it('tableStyleList', 'office.word.table.styleList', undefined, true),
          it('tableStyleShaded', 'office.word.table.styleShaded', undefined, true),
          it('tableStyleNone', 'office.word.table.styleNone', undefined, true),
          it('tableStyleGridLight', 'office.word.table.styleGridLight', undefined, true),
          it('tableStyleAccentHeader', 'office.word.table.styleAccentHeader', undefined, true),
          it('tableStyleAccentStriped', 'office.word.table.styleAccentStriped', undefined, true),
          it('tableStyleOutline', 'office.word.table.styleOutline', undefined, true),
          it('tableStyleBandedColumns', 'office.word.table.styleBandedColumns', undefined, true),
          it('tableStyleFirstCol', 'office.word.table.styleFirstCol', undefined, true),
          it('tableStyleLastRow', 'office.word.table.styleLastRow', undefined, true),
          it('tableStyleGridThick', 'office.word.table.styleGridThick', undefined, true),
          it('tableStyleWordGrid', 'office.word.table.styleWordGrid', undefined, true),
          // Word's theme-linked families, accent 1-6 (24 gallery entries).
          ...WORD_ACCENT_TABLE_PRESETS.map((entry) => it(
            `tableStyleWord${entry.preset[0].toUpperCase()}${entry.preset.slice(1)}`,
            entry.labelKey,
            undefined,
            true,
          )),
        ],
      },
      {
        id: 'tableBorders',
        labelKey: 'office.rb.group.tableBorders',
        items: [
          { id: 'tableBorderTop', labelKey: 'office.word.table.borderTop', labeled: true },
          { id: 'tableBorderBottom', labelKey: 'office.word.table.borderBottom', labeled: true },
          { id: 'tableBorderLeft', labelKey: 'office.word.table.borderLeft', labeled: true },
          { id: 'tableBorderRight', labelKey: 'office.word.table.borderRight', labeled: true },
          { id: 'tableBorderDiagDown', labelKey: 'office.word.table.borderDiagDown', labeled: true },
          { id: 'tableBorderDiagUp', labelKey: 'office.word.table.borderDiagUp', labeled: true },
          { id: 'tableBorderNone', labelKey: 'office.word.table.borderNone', labeled: true },
          it('borderLine', 'office.word.table.borderLine', undefined, false, 'borderLine'),
        ],
      },
    ],
  },
  {
    id: 'tableLayout',
    labelKey: 'office.ribbon.tableLayout',
    groups: [
      {
        id: 'tableRows',
        labelKey: 'office.rb.group.tableRows',
        items: [
          it('tableInsertRowAbove', 'office.word.table.insertRowAbove', undefined, false, undefined, true),
          it('tableInsertRowBelow', 'office.word.table.insertRowBelow', undefined, false, undefined, true),
          it('tableInsertColumnLeft', 'office.word.table.insertColumnLeft', undefined, false, undefined, true),
          it('tableInsertColumnRight', 'office.word.table.insertColumnRight', undefined, false, undefined, true),
          it('tableDeleteRow', 'office.word.table.deleteRow', undefined, false, undefined, true),
          it('tableDeleteColumn', 'office.word.table.deleteColumn', undefined, false, undefined, true),
          it('tableDelete', 'office.word.table.deleteTable', undefined, false, undefined, true),
        ],
      },
      {
        id: 'tableMerge',
        labelKey: 'office.rb.group.tableMerge',
        items: [
          it('tableMergeCells', 'office.word.table.mergeCells', undefined, false, undefined, true),
          it('tableSplitCells', 'office.word.table.splitCells', undefined, false, undefined, true),
          it('tableSplit', 'office.word.table.splitTable', undefined, false, undefined, true),
        ],
      },
      {
        id: 'tableLayout',
        labelKey: 'office.rb.group.tableLayout',
        items: [
          it('tableHeaderRow', 'office.word.table.headerRow', undefined, false, undefined, true),
          it('tableDistributeColumns', 'office.word.table.distributeColumns', undefined, false, undefined, true),
          it('tableCellTop', 'office.word.table.cellTop', undefined, false, undefined, true),
          it('tableCellCenter', 'office.word.table.cellCenter', undefined, false, undefined, true),
          it('tableCellBottom', 'office.word.table.cellBottom', undefined, false, undefined, true),
        ],
      },
      {
        id: 'tableAlign',
        labelKey: 'office.rb.group.tableAlign',
        items: [
          it('tableAlignLeft', 'office.word.table.alignLeft', undefined, false, undefined, true),
          it('tableAlignCenter', 'office.word.table.alignCenter', undefined, false, undefined, true),
          it('tableAlignRight', 'office.word.table.alignRight', undefined, false, undefined, true),
        ],
      },
      {
        id: 'tableData',
        labelKey: 'office.rb.group.tableData',
        items: [
          it('tableSort', 'office.word.table.sort', undefined, false, undefined, true),
          it('tableAutoFit', 'office.word.table.autoFit', undefined, false, undefined, true),
          it('tableProperties', 'office.word.table.properties', undefined, false, undefined, true),
        ],
      },
    ],
  },
  {
    id: 'picture',
    labelKey: 'office.ribbon.picture',
    groups: [
      {
        id: 'pictureAdjust',
        labelKey: 'office.rb.group.adjust',
        items: [
          it('altText', 'office.rb.altText', undefined, true),
          it('resetPicture', 'office.rb.resetPicture', undefined, true),
          it('deleteObject', 'office.rb.deleteObject', undefined, true),
        ],
      },
      {
        id: 'pictureStyles',
        labelKey: 'office.rb.group.pictureStyles',
        items: [
          it('objectSize', 'office.rb.objectSize', undefined, true),
          it('position', 'office.rb.position', undefined, true),
          it('wrapText', 'office.rb.wrapText', undefined, true),
        ],
      },
      {
        id: 'pictureArrange',
        labelKey: 'office.rb.group.arrange',
        items: [
          it('bringForward', 'office.rb.bringForward', undefined, true),
          it('sendBackward', 'office.rb.sendBackward', undefined, true),
          it('selectionPane', 'office.rb.selectionPane', undefined, true),
          it('alignObjects', 'office.rb.alignObjects', undefined, true),
          it('groupObjects', 'office.rb.groupObjects', undefined, true),
          it('rotateObjects', 'office.rb.rotateObjects', undefined, true),
        ],
      },
    ],
  },
  {
    id: 'shape',
    labelKey: 'office.ribbon.shape',
    groups: [
      {
        id: 'shapeStyles',
        labelKey: 'office.rb.group.shapeStyles',
        items: [
          it('shapeFill', 'office.rb.shapeFill', undefined, true),
          it('shapeOutline', 'office.rb.shapeOutline', undefined, true),
        ],
      },
      {
        id: 'shapeArrange',
        labelKey: 'office.rb.group.arrange',
        items: [
          it('objectSize', 'office.rb.objectSize', undefined, true),
          it('position', 'office.rb.position', undefined, true),
          it('wrapText', 'office.rb.wrapText', undefined, true),
          it('bringForward', 'office.rb.bringForward', undefined, true),
          it('sendBackward', 'office.rb.sendBackward', undefined, true),
          it('selectionPane', 'office.rb.selectionPane', undefined, true),
          it('alignObjects', 'office.rb.alignObjects', undefined, true),
          it('groupObjects', 'office.rb.groupObjects', undefined, true),
          it('rotateObjects', 'office.rb.rotateObjects', undefined, true),
        ],
      },
      {
        id: 'shapeAccessibility',
        labelKey: 'office.rb.group.accessibility',
        items: [it('altText', 'office.rb.altText', undefined, true), it('deleteObject', 'office.rb.deleteObject', undefined, true)],
      },
    ],
  },
  {
    id: 'draw',
    labelKey: 'office.ribbon.draw',
    groups: [
      {
        id: 'pens',
        labelKey: 'office.rb.group.pens',
        items: [
          it('drawPen', 'office.word.ink', undefined, true),
          it('drawHighlighter', 'office.word.highlighter'),
          it('drawEraser', 'office.rb.drawEraser'),
          it('eraserSmall', 'office.word.eraserSmall'),
          it('eraserMedium', 'office.word.eraserMedium'),
          it('penFavorite', 'office.word.favoritePen'),
          it('addPenFavorite', 'office.word.addFavorite'),
        ],
      },
      {
        id: 'drawSelection',
        labelKey: 'office.rb.group.drawSelect',
        items: [
          it('drawSelect', 'office.rb.drawSelect', undefined, true),
          it('lassoSelect', 'office.word.lasso'),
        ],
      },
      {
        id: 'drawTools',
        labelKey: 'office.rb.group.ink',
        items: [
          it('drawInkMode', 'office.word.mouseInk', undefined, true),
          it('fingerPainting', 'office.word.touchInk'),
          it('drawRuler', 'office.word.ruler'),
          it('drawClear', 'office.rb.drawClear'),
        ],
      },
    ],
  },
  {
    id: 'design',
    labelKey: 'office.ribbon.design',
    groups: [
      {
        id: 'documentFormatting',
        labelKey: 'office.rb.group.documentFormatting',
        items: [
          it('themes', 'office.rb.themes', undefined, true),
          it('styleSets', 'office.rb.styleSets', undefined, true),
          { id: 'designSpacing', labelKey: 'office.word.lineSpacing', control: 'spacing' },
        ],
      },
      {
        id: 'documentStyles',
        labelKey: 'office.rb.group.styles',
        items: [
          { id: 'style', labelKey: 'office.rb.group.styles', control: 'style', large: true },
        ],
      },
      {
        id: 'pageBackground',
        labelKey: 'office.rb.group.pageBackground',
        items: [
          it('pageColor', 'office.word.pageColor', undefined, true),
          it('pageBorders', 'office.rb.pageBorders', undefined, true),
          it('watermark', 'office.rb.watermark', undefined, true),
        ],
      },
    ],
  },
  {
    id: 'layout',
    labelKey: 'office.ribbon.layout',
    groups: [
      {
        id: 'pageSetup',
        labelKey: 'office.rb.group.pageSetup',
        items: [
          it('margins', 'office.rb.margins', undefined, false, 'margins'),
          it('orientation', 'office.rb.orientation', undefined, false, 'orientation'),
          it('pageSize', 'office.rb.pageSize', undefined, false, 'pageSize'),
          it('columns', 'office.rb.columns', undefined, false, 'columns'),
          it('columnsMore', 'office.rb.columnsMore'),
          it('lineNumbers', 'office.word.lineNumbers', undefined, false, 'lineNumbers'),
          it('hyphenation', 'office.word.hyphenation', undefined, false, 'hyphenation'),
        ],
      },
      {
        id: 'breaks',
        labelKey: 'office.rb.group.breaks',
        items: [
          it('breakPage', 'office.rb.breakPage'),
          it('breakColumn', 'office.rb.breakColumn'),
          it('breakSection', 'office.rb.breakSection'),
        ],
      },
      {
        id: 'paragraphLayout',
        labelKey: 'office.rb.group.paragraph',
        items: [
          it('layoutIndentDec', 'office.rb.indentDec', '←'),
          it('layoutIndentInc', 'office.rb.indentInc', '→'),
          it('layoutSpacing', 'office.word.lineSpacing', undefined, false, 'spacing'),
        ],
      },
      {
        id: 'arrange',
        labelKey: 'office.rb.group.arrange',
        items: [
          it('position', 'office.rb.position', undefined, true),
          it('wrapText', 'office.rb.wrapText', undefined, true),
          it('bringForward', 'office.rb.bringForward', undefined, true),
          it('sendBackward', 'office.rb.sendBackward', undefined, true),
          it('selectionPane', 'office.rb.selectionPane', undefined, true),
          it('alignObjects', 'office.rb.alignObjects', undefined, true),
          it('groupObjects', 'office.rb.groupObjects', undefined, true),
          it('rotateObjects', 'office.rb.rotateObjects', undefined, true),
        ],
      },
      {
        id: 'pageBackgroundLayout',
        labelKey: 'office.rb.group.pageBackground',
        items: [
          it('layoutPageColor', 'office.word.pageColor', undefined, true),
          it('layoutPageBorders', 'office.rb.pageBorders', undefined, true),
        ],
      },
    ],
  },
  {
    id: 'references',
    labelKey: 'office.ribbon.references',
    groups: [
      {
        id: 'toc',
        labelKey: 'office.rb.group.toc',
        items: [
          it('insertToc', 'office.word.toc', undefined, true),
          it('updateToc', 'office.rb.updateToc', undefined, true),
        ],
      },
      {
        id: 'notes',
        labelKey: 'office.rb.group.notes',
        items: [
          it('insertFootnote', 'office.word.footnote', undefined, true),
          it('insertEndnote', 'office.word.endnote', undefined, true),
          it('nextNote', 'office.rb.nextNote', undefined, true),
        ],
      },
      {
        id: 'citations',
        labelKey: 'office.rb.group.citations',
        items: [
          it('insertCitation', 'office.rb.insertCitation', undefined, true),
          it('bibliography', 'office.rb.bibliography', undefined, true),
        ],
      },
      {
        id: 'captions',
        labelKey: 'office.rb.group.captions',
        items: [
          it('insertCaption', 'office.rb.insertCaption', undefined, true),
          it('tableOfFigures', 'office.rb.tableOfFigures', undefined, true),
          it('bookmarkRef', 'office.rb.bookmark', undefined, true),
          it('crossRef', 'office.rb.crossReference', undefined, true),
        ],
      },
      {
        id: 'index',
        labelKey: 'office.rb.group.index',
        items: [
          it('markEntry', 'office.rb.markEntry', undefined, true),
          it('insertIndex', 'office.rb.insertIndex', undefined, true),
          it('updateIndex', 'office.rb.updateIndex', undefined, true),
        ],
      },
    ],
  },
  {
    id: 'mailings',
    labelKey: 'office.ribbon.mailings',
    groups: [
      {
        id: 'mailCreate',
        labelKey: 'office.rb.group.mailCreate',
        items: [
          it('envelopes', 'office.rb.envelopes', undefined, true),
          it('labels', 'office.rb.labels', undefined, true),
        ],
      },
      {
        id: 'mailStart',
        labelKey: 'office.rb.group.mailStart',
        items: [
          it('startMailMerge', 'office.rb.startMailMerge', undefined, true),
          it('selectRecipients', 'office.rb.selectRecipients', undefined, true),
          it('editRecipients', 'office.rb.editRecipients', undefined, true),
        ],
      },
      {
        id: 'mailFields',
        labelKey: 'office.rb.group.mailFields',
        items: [
          it('highlightMergeFields', 'office.rb.highlightMergeFields', undefined, true),
          it('addressBlock', 'office.rb.addressBlock', undefined, true),
          it('greetingLine', 'office.rb.greetingLine', undefined, true),
          it('insertMergeField', 'office.rb.insertMergeField', undefined, true),
          it('mergeRules', 'office.rb.mergeRules', undefined, true),
        ],
      },
      {
        id: 'mailPreview',
        labelKey: 'office.rb.group.mailPreview',
        items: [
          it('previewResults', 'office.rb.previewResults', undefined, true),
          it('findRecipient', 'office.rb.findRecipient', undefined, true),
          it('checkErrors', 'office.rb.checkErrors', undefined, true),
        ],
      },
      {
        id: 'mailFinish',
        labelKey: 'office.rb.group.mailFinish',
        items: [
          it('finishMerge', 'office.rb.finishMerge', undefined, true),
        ],
      },
    ],
  },
  {
    id: 'review',
    labelKey: 'office.ribbon.review',
    groups: [
      {
        id: 'proofing',
        labelKey: 'office.rb.group.proofing',
        items: [
          it('spelling', 'office.word.spellcheck', undefined, true),
          it('thesaurus', 'office.rb.thesaurus', undefined, true),
          it('wordCount', 'office.rb.wordCount', undefined, true),
          it('accessibility', 'office.word.accessibility', undefined, true),
        ],
      },
      {
        id: 'inkReview',
        labelKey: 'office.rb.group.ink',
        items: [
          it('inkStart', 'office.word.inkStart', undefined, true),
          it('inkHide', 'office.word.hideInk', undefined, true),
          it('inkDeleteAll', 'office.word.deleteAllInk', undefined, true),
        ],
      },
      {
        id: 'protect',
        labelKey: 'office.rb.group.protect',
        items: [
          it('restrictEditing', 'office.rb.restrictEditing', undefined, true),
        ],
      },
      {
        id: 'reviewComments',
        labelKey: 'office.rb.group.comments',
        items: [
          it('reviewCommentNew', 'office.rb.newComment', undefined, true),
          it('reviewCommentDelete', 'office.rb.deleteComment', undefined, true),
          it('reviewCommentPrev', 'office.rb.prevComment'),
          it('reviewCommentNext', 'office.rb.nextComment'),
          it('showComments', 'office.rb.showComments'),
          it('filterComments', 'office.rb.filterComments'),
          it('markAllRead', 'office.rb.markAllRead'),
        ],
      },
      {
        id: 'tracking',
        labelKey: 'office.rb.group.tracking',
        items: [
          it('trackChanges', 'office.track.toggle'),
          it('markup', 'office.rb.markup'),
          it('reviewPane', 'office.track.title'),
          it('acceptAll', 'office.rb.acceptAll'),
          it('acceptPrev', 'office.rb.acceptPrev'),
          it('acceptNext', 'office.rb.acceptNext'),
          it('rejectAll', 'office.rb.rejectAll'),
          it('rejectPrev', 'office.rb.rejectPrev'),
          it('rejectNext', 'office.rb.rejectNext'),
        ],
      },
    ],
  },
  {
    id: 'view',
    labelKey: 'office.ribbon.view',
    groups: [
      {
        id: 'views',
        labelKey: 'office.rb.group.views',
        items: [
          it('readMode', 'office.word.reading', undefined, true),
          it('printLayout', 'office.rb.printLayout', undefined, true),
          it('webLayout', 'office.rb.webLayout', undefined, true),
          it('immersive', 'office.word.immersive', undefined, true),
          it('darkMode', 'office.word.dark', undefined, true),
        ],
      },
      {
        id: 'pageMovement',
        labelKey: 'office.rb.group.pageMovement',
        items: [
          it('separatePages', 'office.rb.separatePages', undefined, true),
          it('switchBackground', 'office.rb.switchBackground', undefined, true),
        ],
      },
      {
        id: 'show',
        labelKey: 'office.rb.group.show',
        items: [
          it('ruler', 'office.word.ruler'),
          it('navigation', 'office.word.navigation'),
          it('viewHeaderFooter', 'office.rb.viewHeaderFooter'),
          it('viewFootnotes', 'office.rb.viewFootnotes'),
          it('viewEndnotes', 'office.rb.viewEndnotes'),
        ],
      },
      {
        id: 'zoomGroup',
        labelKey: 'office.rb.group.zoom',
        items: [
          it('zoom', 'office.status.zoom', undefined, false, 'zoom'),
          it('zoom100', 'office.rb.zoom100'),
          it('pageWidth', 'office.rb.pageWidth'),
          it('wholePage', 'office.rb.wholePage'),
        ],
      },
      {
        id: 'window',
        labelKey: 'office.rb.group.window',
        items: [
          it('newWindow', 'office.rb.newWindow', undefined, true),
          it('fullscreen', 'office.rb.fullscreen', undefined, true),
          it('macros', 'office.rb.macros', undefined, true, undefined, false, true, 'office.rb.macrosUnavailable'),
        ],
      },
    ],
  },
  {
    id: 'help',
    labelKey: 'office.ribbon.help',
    groups: [
      {
        id: 'helpGroup',
        labelKey: 'office.rb.group.help',
        items: [
          it('help', 'office.rb.help', undefined, true),
          it('shortcuts', 'office.rb.shortcuts', undefined, true),
        ],
      },
    ],
  },
];

export function wordRibbonTab(id: WordRibbonTabId): WordRibbonTab | undefined {
  return WORD_RIBBON.find((tab) => tab.id === id);
}

const sl = (
  id: string,
  labelKey: string,
  opts?: { control?: WordRibbonItem['control']; compact?: boolean; labeled?: boolean; caret?: boolean; disabled?: boolean; hintKey?: string; row?: number; compactRow?: boolean },
): WordRibbonItem => ({
  id,
  labelKey,
  compact: opts?.compact ?? !opts?.labeled,
  labeled: opts?.labeled ?? false,
  caret: opts?.caret ?? false,
  control: opts?.control,
  disabled: opts?.disabled,
  hintKey: opts?.hintKey,
  row: opts?.row,
  compactRow: opts?.compactRow,
});

/** Curated Word for the Web Single-Line (Simplified) Ribbon definition per tab. */
export const WORD_SINGLE_LINE_RIBBON: Partial<Record<WordRibbonTabId, WordRibbonGroup[]>> = {
  home: [
    {
      id: 'clipboard',
      labelKey: 'office.rb.group.undo',
      items: [
        sl('undo', 'office.word.undo', { caret: true }),
        sl('paste', 'office.rb.paste', { caret: true }),
        sl('cut', 'office.rb.cut'),
        sl('copy', 'office.rb.copy'),
        sl('painter', 'office.word.formatPainter'),
      ],
    },
    {
      id: 'font',
      labelKey: 'office.rb.group.font',
      launcher: 'format',
      items: [
        sl('fontName', 'office.rb.fontName', { control: 'fontName', compact: false }),
        sl('fontSize', 'office.rb.fontSize', { control: 'fontSize', compact: false }),
        sl('growFont', 'office.word.growFont'),
        sl('shrinkFont', 'office.word.shrinkFont'),
        sl('bold', 'office.word.bold'),
        sl('italic', 'office.word.italic'),
        sl('underline', 'office.word.underline'),
        sl('strike', 'office.word.strike'),
        sl('subscript', 'office.word.subscript'),
        sl('superscript', 'office.word.superscript'),
        sl('highlight', 'office.word.highlight', { control: 'highlight', compact: false }),
        sl('fontColor', 'office.rb.fontColor', { control: 'fontColor', compact: false }),
        sl('clearFormat', 'office.word.clearFormat'),
      ],
    },
    {
      id: 'paragraph',
      labelKey: 'office.rb.group.paragraph',
      launcher: 'paragraph',
      items: [
        sl('bullets', 'office.word.list.bullet', { caret: true }),
        sl('numbering', 'office.word.list.number', { caret: true }),
        sl('checklist', 'office.rb.checklist'),
        sl('indentDec', 'office.rb.indentDec'),
        sl('indentInc', 'office.rb.indentInc'),
        sl('alignMenu', 'office.word.alignment', { control: 'alignMenu', compact: false }),
        sl('spacingMenu', 'office.word.lineSpacing', { control: 'spacingMenu', compact: false }),
        sl('bordersMenu', 'office.rb.paragraphBorders', { control: 'bordersMenu', compact: false }),
        sl('shading', 'office.rb.shading', { control: 'shading', compact: false }),
      ],
    },
    {
      id: 'styles',
      labelKey: 'office.rb.group.styles',
      items: [
        { id: 'style', labelKey: 'office.word.style', compact: false, control: 'style' },
      ],
    },
    {
      id: 'editing',
      labelKey: 'office.rb.group.editing',
      items: [
        sl('find', 'office.rb.find', { caret: true, labeled: true }),
        sl('moreHome', 'office.rb.moreOptions', { control: 'moreHome', compact: false }),
      ],
    },
  ],
  insert: [
    {
      id: 'pages',
      labelKey: 'office.rb.group.pages',
      items: [
        sl('pageBreak', 'office.word.pageBreak', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'tables',
      labelKey: 'office.rb.group.tables',
      items: [
        sl('tableGrid', 'office.word.insertTable', { control: 'tableGrid', compact: false }),
      ],
    },
    {
      id: 'illustrations',
      labelKey: 'office.rb.group.illustrations',
      items: [
        sl('picture', 'office.word.insertImage', { compact: false, labeled: true }),
        sl('drawing', 'office.rb.drawing', { labeled: true }),
        sl('video', 'office.word.video', { labeled: true }),
      ],
    },
    {
      id: 'links',
      labelKey: 'office.rb.group.links',
      items: [
        sl('link', 'office.word.link', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'tocInsert',
      labelKey: 'office.rb.group.toc',
      items: [
        sl('insertTocInsert', 'office.word.toc', { labeled: true }),
      ],
    },
    {
      id: 'bookmarks',
      labelKey: 'office.rb.group.bookmarks',
      items: [
        sl('bookmark', 'office.rb.bookmark', { labeled: true }),
      ],
    },
    {
      id: 'comments',
      labelKey: 'office.rb.group.comments',
      items: [
        sl('newComment', 'office.rb.newComment', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'headerFooter',
      labelKey: 'office.rb.group.headerFooter',
      items: [
        sl('headerFooterMenu', 'office.rb.group.headerFooter', { caret: true, labeled: true }),
        sl('pageNumber', 'office.rb.pageNumber', { labeled: true }),
      ],
    },
    {
      id: 'symbols',
      labelKey: 'office.rb.group.symbols',
      items: [
        sl('equation', 'office.word.equation', { labeled: true }),
        sl('symbol', 'office.word.symbol', { labeled: true }),
      ],
    },
    {
      id: 'emojis',
      labelKey: 'office.rb.group.emojis',
      items: [
        sl('emoji', 'office.rb.emoji', { labeled: true }),
      ],
    },
  ],
  table: [
    {
      id: 'tableStyle',
      labelKey: 'office.rb.group.tableStyle',
      items: [
        sl('tableStyleWordGrid', 'office.word.table.styleTableGrid', { compact: false }),
        sl('tableStyleGridLight', 'office.word.table.styleGridLight', { compact: false }),
        sl('tableStyleNone', 'office.word.table.stylePlain', { compact: false }),
        sl('tableStylePlain2', 'office.word.table.stylePlain2', { compact: false }),
        sl('tableStylePlain3', 'office.word.table.stylePlain3', { compact: false }),
        sl('tableStylePlain4', 'office.word.table.stylePlain4', { compact: false }),
        sl('tableStylePlain5', 'office.word.table.stylePlain5', { compact: false }),
        sl('tableStyleMore', 'office.word.table.moreStyles', { control: 'tableStyleMore', compact: false }),
      ],
    },
    {
      id: 'tableFormat',
      labelKey: 'office.rb.group.tableColor',
      items: [
        sl('tableColor', 'office.word.table.tableColor', { control: 'tableColor', compact: false }),
      ],
    },
    {
      id: 'tableStyleOptions',
      labelKey: 'office.word.table.styleOptions',
      items: [
        sl('tableStyleHeaderRow', 'office.word.table.headerRow', { labeled: true }),
        sl('tableStyleFirstColumn', 'office.word.table.styleFirstCol', { labeled: true }),
        sl('tableStyleLastColumn', 'office.word.table.styleLastColumn', { labeled: true }),
        sl('tableStyleBandedRows', 'office.word.table.styleBanded', { labeled: true }),
        sl('tableStyleBandedColumns', 'office.word.table.styleBandedColumns', { labeled: true }),
        sl('tableStyleLastRow', 'office.word.table.styleLastRow', { labeled: true }),
      ],
    },
    {
      id: 'tableBorders',
      labelKey: 'office.rb.group.tableBorders',
      items: [
        sl('tableBordersMenu', 'office.word.table.borders', { caret: true, labeled: true }),
        sl('cellShading', 'office.word.table.cellShading', { control: 'cellShading', compact: false }),
      ],
    },
    {
      id: 'tableRows',
      labelKey: 'office.rb.group.tableRows',
      items: [
        sl('tableSelectMenu', 'office.word.table.select', { caret: true }),
        sl('tableDeleteMenu', 'office.word.table.delete', { caret: true }),
        sl('tableInsertMenu', 'office.word.table.insert', { caret: true }),
      ],
    },
    {
      id: 'tableMerge',
      labelKey: 'office.rb.group.tableMerge',
      items: [
        sl('tableMergeCells', 'office.word.table.mergeCells', { labeled: true }),
        sl('tableSplitCells', 'office.word.table.splitCells', { labeled: true }),
        sl('tableSplit', 'office.word.table.splitTable', { labeled: true }),
      ],
    },
    {
      id: 'tableMetrics',
      labelKey: 'office.rb.group.tableCellSize',
      items: [
        sl('tableRowHeight', 'office.word.table.height', { control: 'metricSpin', compact: false }),
        sl('tableColWidth', 'office.word.table.width', { control: 'metricSpin', compact: false }),
        sl('tableDistributeColumns', 'office.word.table.distribute'),
      ],
    },
    {
      id: 'tableAlign',
      labelKey: 'office.rb.group.tableAlign',
      items: [
        sl('tableAlignMenu', 'office.word.table.align', { caret: true, labeled: true }),
      ],
    },
    {
      id: 'tablePin',
      labelKey: 'office.rb.group.tableData',
      items: [
        sl('tablePinRows', 'office.word.table.pinRows', { labeled: true }),
        sl('tableUnpinRows', 'office.word.table.unpinRows', { labeled: true }),
      ],
    },
    {
      id: 'tableMore',
      labelKey: 'office.rb.moreOptions',
      items: [
        sl('tableMore', 'office.rb.moreOptions', { control: 'tableMore', compact: false }),
      ],
    },
  ],
  tableLayout: [
    {
      id: 'tableRows',
      labelKey: 'office.rb.group.tableRows',
      items: [
        sl('tableInsertRowAbove', 'office.word.table.insertRowAbove'),
        sl('tableInsertRowBelow', 'office.word.table.insertRowBelow'),
        sl('tableInsertColumnLeft', 'office.word.table.insertColumnLeft'),
        sl('tableInsertColumnRight', 'office.word.table.insertColumnRight'),
        sl('tableDeleteRow', 'office.word.table.deleteRow'),
        sl('tableDeleteColumn', 'office.word.table.deleteColumn'),
        sl('tableDelete', 'office.word.table.deleteTable'),
      ],
    },
    {
      id: 'tableMerge',
      labelKey: 'office.rb.group.tableMerge',
      items: [
        sl('tableMergeCells', 'office.word.table.mergeCells'),
        sl('tableSplitCells', 'office.word.table.splitCells'),
        sl('tableSplit', 'office.word.table.splitTable'),
      ],
    },
    {
      id: 'tableLayout',
      labelKey: 'office.rb.group.tableLayout',
      items: [
        sl('tableHeaderRow', 'office.word.table.headerRow'),
        sl('tableDistributeColumns', 'office.word.table.distributeColumns'),
        sl('tableCellTop', 'office.word.table.cellTop'),
        sl('tableCellCenter', 'office.word.table.cellCenter'),
        sl('tableCellBottom', 'office.word.table.cellBottom'),
      ],
    },
    {
      id: 'tableAlign',
      labelKey: 'office.rb.group.tableAlign',
      items: [
        sl('tableAlignLeft', 'office.word.table.alignLeft'),
        sl('tableAlignCenter', 'office.word.table.alignCenter'),
        sl('tableAlignRight', 'office.word.table.alignRight'),
      ],
    },
    {
      id: 'tableData',
      labelKey: 'office.rb.group.tableData',
      items: [
        sl('tableSort', 'office.word.table.sort'),
        sl('tableAutoFit', 'office.word.table.autoFit'),
        sl('tableProperties', 'office.word.table.properties'),
      ],
    },
  ],
  picture: [
    {
      id: 'pictureStyles',
      labelKey: 'office.rb.group.pictureStyles',
      items: [
        { id: 'simpleFrame', labelKey: 'office.word.picture.styleSimpleFrame', compact: true, kind: 'frameWhite' },
        { id: 'beveledMatte', labelKey: 'office.word.picture.styleBeveledMatte', compact: true, kind: 'bevel' },
        { id: 'metalFrame', labelKey: 'office.word.picture.styleMetalFrame', compact: true, kind: 'frameGray' },
        { id: 'dropShadow', labelKey: 'office.word.picture.styleDropShadow', compact: true, kind: 'shadow' },
        { id: 'reflectedRounded', labelKey: 'office.word.picture.styleReflectedRounded', compact: true, kind: 'reflect' },
        sl('pictureStylesMore', 'office.word.picture.stylesMore', { control: 'pictureStylesMore' }),
      ],
    },
    {
      // Word keeps Border in its own 73 px group after the style gallery.
      id: 'pictureBorder',
      labelKey: 'office.word.picture.border',
      items: [
        sl('pictureBorder', 'office.word.picture.border', { control: 'pictureBorder', labeled: true }),
      ],
    },
    {
      id: 'pictureArrange',
      labelKey: 'office.rb.group.arrange',
      items: [
        sl('wrapText', 'office.rb.wrapText', { labeled: true }),
        sl('alignObjects', 'office.rb.alignObjects', { labeled: true }),
        sl('rotateObjects', 'office.rb.rotateObjects', { labeled: true }),
      ],
    },
    {
      id: 'pictureSize',
      labelKey: 'office.rb.group.size',
      items: [
        sl('pictureCrop', 'office.word.picture.crop', { control: 'pictureCrop', compact: false }),
        sl('pictureHeight', 'office.word.table.height', { control: 'metricSpin', compact: false }),
        sl('pictureWidth', 'office.word.table.width', { control: 'metricSpin', compact: false }),
        sl('lockAspectRatio', 'office.word.picture.lockAspect', { control: 'lockAspect', compact: false }),
      ],
    },
    {
      id: 'pictureAdjust',
      labelKey: 'office.rb.group.adjust',
      items: [
        sl('formatPicture', 'office.word.picture.format', { compact: false, labeled: true }),
        sl('resetPicture', 'office.word.picture.reset', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'pictureDraw',
      labelKey: 'office.rb.group.draw',
      items: [
        sl('drawing', 'office.word.picture.draw', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'pictureAccessibility',
      labelKey: 'office.rb.group.accessibility',
      items: [
        sl('altText', 'office.word.picture.altText', { compact: false, labeled: true }),
      ],
    },
  ],
  shape: [
    {
      id: 'shapeStyles',
      labelKey: 'office.rb.group.shapeStyles',
      items: [
        sl('shapeFill', 'office.rb.shapeFill', { compact: false, labeled: true }),
        sl('shapeOutline', 'office.rb.shapeOutline', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'shapeArrange',
      labelKey: 'office.rb.group.arrange',
      items: [
        sl('objectSize', 'office.rb.objectSize'),
        sl('position', 'office.rb.position'),
        sl('wrapText', 'office.rb.wrapText'),
        sl('bringForward', 'office.rb.bringForward'),
        sl('sendBackward', 'office.rb.sendBackward'),
        sl('alignObjects', 'office.rb.alignObjects'),
        sl('rotateObjects', 'office.rb.rotateObjects'),
      ],
    },
    {
      id: 'shapeAccessibility',
      labelKey: 'office.rb.group.accessibility',
      items: [
        sl('altText', 'office.rb.altText'),
        sl('deleteObject', 'office.rb.deleteObject'),
      ],
    },
  ],
  layout: [
    {
      id: 'pageSetup',
      labelKey: 'office.rb.group.pageSetup',
      items: [
        sl('marginsMenu', 'office.rb.margins', { control: 'marginsMenu', compact: false }),
        sl('orientationMenu', 'office.rb.orientation', { control: 'orientationMenu', compact: false }),
        sl('pageSizeMenu', 'office.rb.pageSize', { control: 'pageSizeMenu', compact: false }),
        sl('columnsMenu', 'office.rb.columns', { control: 'columnsMenu', compact: false }),
        sl('breaksMenu', 'office.rb.group.breaks', { control: 'breaksMenu', compact: false }),
        sl('lineNumbersMenu', 'office.word.lineNumbers', { control: 'lineNumbersMenu', compact: false }),
      ],
    },
    {
      id: 'paragraphLayout',
      labelKey: 'office.rb.group.paragraph',
      items: [
        sl('metricIndentLeft', 'office.word.indentLeft', { control: 'metricSpin', compact: false }),
        sl('metricIndentRight', 'office.word.indentRight', { control: 'metricSpin', compact: false }),
        sl('metricSpaceBefore', 'office.word.spacingBefore', { control: 'metricSpin', compact: false }),
        sl('metricSpaceAfter', 'office.word.spacingAfter', { control: 'metricSpin', compact: false }),
      ],
    },
    {
      id: 'pageBackgroundLayout',
      labelKey: 'office.rb.group.pageBackground',
      items: [
        sl('layoutPageBorders', 'office.rb.pageBorders', { labeled: true }),
        sl('pageColorMenu', 'office.word.pageColor', { control: 'pageColorMenu', compact: false }),
      ],
    },
    {
      id: 'moreLayout',
      labelKey: 'office.rb.moreOptions',
      items: [
        sl('layoutMore', 'office.rb.moreOptions', { control: 'layoutMore', compact: false }),
      ],
    },  ],
  references: [
    {
      id: 'toc',
      labelKey: 'office.rb.group.toc',
      items: [
        sl('insertToc', 'office.word.toc', { compact: false, labeled: true, caret: true }),
      ],
    },
    {
      id: 'notes',
      labelKey: 'office.rb.group.notes',
      items: [
        sl('insertFootnote', 'office.word.footnote', { compact: false, labeled: true, row: 1 }),
        sl('insertEndnote', 'office.word.endnote', { compact: false, labeled: true, row: 2, compactRow: true }),
      ],
    },
    {
      id: 'citations',
      labelKey: 'office.rb.group.citations',
      items: [
        sl('insertCitation', 'office.rb.insertCitation', { compact: false, labeled: true }),
      ],
    },
  ],
  review: [
    {
      id: 'proofing',
      labelKey: 'office.rb.group.proofing',
      items: [
        sl('spelling', 'office.word.spellcheck', { compact: false, labeled: true }),
        sl('wordCount', 'office.rb.wordCount', { compact: false, labeled: true }),
        sl('accessibility', 'office.word.accessibility', { compact: false, labeled: true }),
        sl('markAllRead', 'office.rb.markAllRead', { labeled: true }),
      ],
    },
    {
      id: 'reviewComments',
      labelKey: 'office.rb.group.comments',
      items: [
        sl('reviewCommentNew', 'office.rb.newComment', { compact: false, labeled: true }),
        sl('reviewCommentDelete', 'office.rb.deleteComment', { labeled: true }),
        sl('reviewCommentPrev', 'office.rb.prevComment'),
        sl('reviewCommentNext', 'office.rb.nextComment'),
        sl('showComments', 'office.rb.showComments', { compact: false, labeled: true }),
      ],
    },
    {
      id: 'markupView',
      labelKey: 'office.rb.group.markupView',
      items: [
        sl('filterComments', 'office.rb.filterComments', { control: 'commentFilterMenu', compact: false }),
        sl('markup', 'office.rb.markup', { control: 'markupMenu', compact: false }),
      ],
    },
    {
      id: 'tracking',
      labelKey: 'office.rb.group.tracking',
      items: [
        sl('trackChanges', 'office.track.toggle', { compact: false, labeled: true }),
        sl('acceptAll', 'office.rb.acceptAll', { caret: true, labeled: true }),
        sl('rejectAll', 'office.rb.rejectAll', { caret: true, labeled: true }),
      ],
    },
  ],
  view: [
    {
      id: 'views',
      labelKey: 'office.rb.group.views',
      items: [
        sl('separatePages', 'office.rb.separatePages', { compact: false, labeled: true }),
        sl('readMode', 'office.word.reading', { compact: false, labeled: true }),
        sl('immersive', 'office.word.immersive', { labeled: true }),
      ],
    },
    {
      id: 'zoomGroup',
      labelKey: 'office.rb.group.zoom',
      items: [
        sl('zoom', 'office.status.zoom', { control: 'zoomMenu', compact: false }),
        sl('zoom100', 'office.rb.zoom100', { labeled: true }),
      ],
    },
    {
      id: 'show',
      labelKey: 'office.rb.group.show',
      items: [
        sl('ruler', 'office.word.ruler', { compact: false, labeled: true }),
        sl('navigation', 'office.word.navigation', { compact: false, labeled: true }),
        sl('viewHeaderFooter', 'office.rb.viewHeaderFooter', { labeled: true }),
        sl('viewFootnotes', 'office.rb.viewFootnotes', { labeled: true }),
        sl('viewEndnotes', 'office.rb.viewEndnotes', { labeled: true }),
      ],
    },
    {
      id: 'pageMovement',
      labelKey: 'office.rb.group.darkMode',
      items: [
        sl('darkMode', 'office.word.dark', { compact: false, labeled: true }),
        sl('switchBackground', 'office.rb.switchBackground', { compact: false, labeled: true }),
      ],
    },
  ],
  help: [
    {
      id: 'helpGroup',
      labelKey: 'office.rb.group.help',
      items: [
        sl('help', 'office.rb.help', { compact: false, labeled: true }),
        sl('feedback', 'office.rb.feedback', { compact: false, labeled: true }),
        sl('shortcuts', 'office.rb.shortcuts', { compact: false, labeled: true }),
      ],
    },
  ],
  draw: [
    {
      id: 'pens',
      labelKey: 'office.rb.group.pens',
      items: [
        sl('drawSelect', 'office.rb.drawSelect', { compact: false, labeled: true }),
        sl('lassoSelect', 'office.rb.lassoSelect', { labeled: true }),
        sl('drawPen', 'office.rb.drawPen', { compact: false, labeled: true, caret: true }),
        sl('drawHighlighter', 'office.rb.drawHighlighter', { labeled: true }),
        sl('drawEraser', 'office.rb.drawEraser', { labeled: true }),
        sl('eraserSmall', 'office.rb.eraserSmall', { labeled: true }),
        sl('eraserMedium', 'office.rb.eraserMedium', { labeled: true }),
        sl('penFavorite', 'office.rb.penFavorite', { labeled: true }),
        sl('addPenFavorite', 'office.rb.addPenFavorite', { labeled: true }),
      ],
    },
    {
      id: 'drawTools',
      labelKey: 'office.rb.group.ink',
      items: [
        sl('drawInkMode', 'office.rb.drawInkMode', { compact: false, labeled: true }),
        sl('fingerPainting', 'office.rb.fingerPainting', { labeled: true }),
        sl('drawRuler', 'office.rb.drawRuler', { labeled: true }),
        sl('drawClear', 'office.rb.drawClear', { labeled: true }),
      ],
    },
  ],
  design: [
    {
      id: 'documentFormatting',
      labelKey: 'office.rb.group.documentFormatting',
      items: [
        sl('themes', 'office.rb.themes', { compact: false, labeled: true }),
        sl('styleSets', 'office.rb.styleSets', { labeled: true }),
      ],
    },
    {
      id: 'pageBackground',
      labelKey: 'office.rb.group.pageBackground',
      items: [
        sl('watermark', 'office.rb.watermark', { compact: false, labeled: true }),
        sl('pageColor', 'office.rb.pageColor', { labeled: true }),
        sl('pageBorders', 'office.rb.pageBorders', { labeled: true }),
      ],
    },
  ],
  mailings: [
    {
      id: 'mailCreate',
      labelKey: 'office.rb.group.mailCreate',
      items: [
        sl('envelopes', 'office.rb.envelopes', { compact: false, labeled: true }),
        sl('labels', 'office.rb.labels', { labeled: true }),
      ],
    },
    {
      id: 'mailStart',
      labelKey: 'office.rb.group.mailStart',
      items: [
        sl('startMailMerge', 'office.rb.startMailMerge', { compact: false, labeled: true }),
        sl('selectRecipients', 'office.rb.selectRecipients', { labeled: true }),
        sl('editRecipients', 'office.rb.editRecipients', { labeled: true }),
      ],
    },
    {
      id: 'mailFields',
      labelKey: 'office.rb.group.mailFields',
      items: [
        sl('insertMergeField', 'office.rb.insertMergeField', { compact: false, labeled: true }),
        sl('highlightMergeFields', 'office.rb.highlightMergeFields', { labeled: true }),
        sl('addressBlock', 'office.rb.addressBlock', { labeled: true }),
        sl('greetingLine', 'office.rb.greetingLine', { labeled: true }),
        sl('mergeRules', 'office.rb.mergeRules', { labeled: true }),
      ],
    },
    {
      id: 'mailPreview',
      labelKey: 'office.rb.group.mailPreview',
      items: [
        sl('previewResults', 'office.rb.previewResults', { compact: false, labeled: true }),
        sl('findRecipient', 'office.rb.findRecipient', { labeled: true }),
        sl('checkErrors', 'office.rb.checkErrors', { labeled: true }),
      ],
    },
    {
      id: 'mailFinish',
      labelKey: 'office.rb.group.mailFinish',
      items: [sl('finishMerge', 'office.rb.finishMerge', { compact: false, labeled: true })],
    },
  ],
};

export function wordSingleLineGroups(id: WordRibbonTabId): WordRibbonGroup[] {
  return WORD_SINGLE_LINE_RIBBON[id] ?? WORD_RIBBON.find((tab) => tab.id === id)?.groups ?? [];
}

/**
 * Word's Classic Ribbon renders the desktop-class command sets in `WORD_RIBBON`
 * (8 groups on Insert, 5 on Layout/References/Review/View) with group captions and
 * icon-over-label buttons. The single-line ribbon keeps its own denser item sets.
 */
export function wordClassicGroups(id: WordRibbonTabId): WordRibbonGroup[] {
  // Contextual tabs (Table, Picture, Shape) keep their curated web item set: their
  // commands are single-line controls whose menus the template renders only there.
  if (CONTEXTUAL_CLASSIC_FALLBACK.has(id)) {
    return wordSingleLineGroups(id)
      .filter((group) => group.id !== 'moreLayout')
      .map((group) => ({
        ...group,
        items: group.items.map((item) => (!item.control && item.labeled ? { ...item, large: true, compact: false } : item)),
      }));
  }
  const tab = WORD_RIBBON.find((entry) => entry.id === id);
  if (!tab) return wordSingleLineGroups(id).filter((group) => group.id !== 'moreLayout');
  const groups: WordRibbonGroup[] = tab.groups
    .filter((group) => group.id !== 'moreLayout')
    .map((group) => ({
      ...group,
      items: (CLASSIC_GROUP_OVERRIDES[id]?.[group.id] ?? group.items.filter((item) => !item.hiddenFromRibbon))
        .map((item) => (item.id === 'macros' ? { ...item, disabled: true, hintKey: 'office.rb.notOnWeb' } : item)),
    }));
  // Word's classic Home ribbon opens with the Undo/Redo group; every other tab
  // starts with its own first group.
  if (id === 'home') {
    groups.unshift({
      id: 'undoClassic',
      labelKey: 'office.rb.group.undo',
      items: [
        { id: 'undo', labelKey: 'office.word.undo', compact: true },
        { id: 'redo', labelKey: 'office.word.redo', compact: true },
      ],
    });
  }
  return groups;
}

/** Contextual tabs whose classic layout reuses the curated single-line item set. */
const CONTEXTUAL_CLASSIC_FALLBACK = new Set<WordRibbonTabId>(['table', 'tableLayout', 'picture', 'shape']);

/**
 * Word's classic ribbon for a group that the desktop app lays out differently from the
 * compact web command set: Page Setup shows four labelled dropdown tiles plus its three
 * secondary menus, Paragraph shows the four spacing/indent spinners with the line
 * spacing dropdown, and Footnotes keeps the show-nav commands beside the two tiles.
 */
const CLASSIC_GROUP_OVERRIDES: Partial<Record<WordRibbonTabId, Record<string, WordRibbonItem[]>>> = {
  layout: {
    pageSetup: [
      { id: 'marginsMenu', labelKey: 'office.rb.margins', control: 'marginsMenu', large: true, caret: true },
      { id: 'orientationMenu', labelKey: 'office.rb.orientation', control: 'orientationMenu', large: true, caret: true },
      { id: 'pageSizeMenu', labelKey: 'office.rb.pageSize', control: 'pageSizeMenu', large: true, caret: true },
      { id: 'columnsMenu', labelKey: 'office.rb.columns', control: 'columnsMenu', large: true, caret: true },
      { id: 'breaksMenu', labelKey: 'office.rb.group.breaks', control: 'breaksMenu' },
      { id: 'lineNumbersMenu', labelKey: 'office.word.lineNumbers', control: 'lineNumbersMenu' },
      { id: 'hyphenation', labelKey: 'office.word.hyphenation', control: 'hyphenation' },
    ],
    paragraphLayout: [
      { id: 'metricIndentLeft', labelKey: 'office.word.indentLeft', control: 'metricSpin' },
      { id: 'metricIndentRight', labelKey: 'office.word.indentRight', control: 'metricSpin' },
      { id: 'metricSpaceBefore', labelKey: 'office.word.spacingBefore', control: 'metricSpin' },
      { id: 'metricSpaceAfter', labelKey: 'office.word.spacingAfter', control: 'metricSpin' },
      { id: 'spacing', labelKey: 'office.word.lineSpacing', control: 'spacing', caret: true },
    ],
  },
  references: {
    notes: [
      { id: 'insertFootnote', labelKey: 'office.word.footnote', large: true },
      { id: 'insertEndnote', labelKey: 'office.word.endnote', large: true },
      { id: 'nextNote', labelKey: 'office.rb.nextNote' },
      { id: 'viewFootnotes', labelKey: 'office.rb.viewFootnotes' },
      { id: 'viewEndnotes', labelKey: 'office.rb.viewEndnotes' },
    ],
  },
};

/** Icon name for ribbon commands, mapped 1:1 to Microsoft Word 365 Web Fluent UI icons. */
export const WORD_COMMAND_ICONS: Record<string, string> = {
  undo: 'arrow-undo',
  redo: 'arrow-redo',
  growFont: 'font_increase',
  shrinkFont: 'font_decrease',
  subscript: 'text_subscript',
  superscript: 'text_superscript',
  changeCase: 'text_change_case',
  fontColor: 'text_color',
  highlight: 'highlight',
  bold: 'text-bold',
  italic: 'text-italic',
  underline: 'text-underline',
  strike: 'text-strike',
  clearFormat: 'text-clear',
  bullets: 'text-bullet',
  numbering: 'numbering',
  sortParagraphs: 'sortParagraphs',
  showMarks: 'showMarks',
  find: 'find',
  replace: 'replace',
  selectAll: 'select_all_on',
  indentDec: 'text-indent-dec',
  indentInc: 'text-indent-inc',
  multilevelList: 'multilevel_list',
  textDirectionLtr: 'text_direction_ltr',
  textDirectionRtl: 'text_direction_rtl',
  specialIndent: 'special_indent',
  shading: 'color_fill',
  paste: 'clipboard',
  pasteKeep: 'clipboard',
  pastePlain: 'clipboard',
  pasteSpecial: 'clipboard',
  cut: 'scissors',
  copy: 'copy',
  painter: 'painter',
  alignLeft: 'align-left',
  alignCenter: 'align-center',
  alignRight: 'align-right',
  alignJustify: 'align-justify',
  coverPage: 'cover',
  shapes: 'shapes',
  icons: 'icons',
  smartArt: 'diagram',
  chart: 'chart',
  themes: 'themes',
  styleSets: 'styleSets',
  tableOfFigures: 'tableOfFigures',
  markEntry: 'markEntry',
  insertIndex: 'insertIndex',
  updateIndex: 'updateIndex',
  checklist: 'checklist',
  paragraphBorders: 'border_bottom',
  bordersMenu: 'border_bottom',
  paragraphOptions: 'options',
  emoji: 'emoji',
  markAllRead: 'comment_multiple_checkmark',
  showComments: 'comment_multiple',
  filterComments: 'filterComments',
  acceptPrev: 'acceptPrev',
  acceptNext: 'acceptNext',
  rejectPrev: 'rejectPrev',
  rejectNext: 'rejectNext',
  separatePages: 'separatePages',
  switchBackground: 'switchBackground',
  zoom100: 'zoom100',
  viewHeaderFooter: 'viewHeaderFooter',
  viewFootnotes: 'viewFootnotes',
  viewEndnotes: 'viewEndnotes',
  thesaurus: 'thesaurus',
  restrictEditing: 'restrictEditing',
  macros: 'macros',
  position: 'position',
  wrapText: 'wrapText',
  bringForward: 'bringForward',
  sendBackward: 'sendBackward',
  selectionPane: 'selectionPane',
  alignObjects: 'alignObjects',
  groupObjects: 'groupObjects',
  rotateObjects: 'rotateObjects',
  altText: 'accessibility',
  resetPicture: 'resetPicture',
  deleteObject: 'deleteObject',
  objectSize: 'resize',
  shapeFill: 'color_fill',
  shapeOutline: 'color_line',
  envelopes: 'envelopes',
  labels: 'labels',
  startMailMerge: 'startMailMerge',
  selectRecipients: 'selectRecipients',
  editRecipients: 'editRecipients',
  highlightMergeFields: 'highlightMergeFields',
  addressBlock: 'addressBlock',
  greetingLine: 'greetingLine',
  insertMergeField: 'insertMergeField',
  mergeRules: 'mergeRules',
  previewResults: 'previewResults',
  findRecipient: 'findRecipient',
  checkErrors: 'checkErrors',
  finishMerge: 'finishMerge',
  blankPage: 'document_add',
  pageBreak: 'document_page_break',
  table: 'table',
  tableColor: 'color_fill',
  cellShading: 'color_fill',
  styleOptions: 'options',
  tableStyleMore: 'chevron_down',
  tableMore: 'options',
  tableSelectMenu: 'cursor',
  tableDeleteMenu: 'delete',
  tableInsertMenu: 'table',
  tableRowHeight: 'table',
  tableColWidth: 'table',
  tableAlignMenu: 'align-left',
  tableBordersMenu: 'grid',
  pictureStylesMore: 'chevron_down',
  pictureBorder: 'border_outside',
  pictureCrop: 'image',
  formatPicture: 'image',
  tablePinRows: 'bookmark',
  tableUnpinRows: 'bookmark',
  tableInsertRowAbove: 'table-stack-above',
  tableInsertRowBelow: 'table-stack-below',
  tableInsertColumnLeft: 'table-stack-left',
  tableInsertColumnRight: 'table-stack-right',
  tableDeleteRow: 'table-delete-row',
  tableDeleteColumn: 'table-delete-column',
  tableDelete: 'table-dismiss',
  tableHeaderRow: 'table-repeat',
  tableStyleGrid: 'grid',
  tableStyleHeader: 'grid',
  tableStyleBanded: 'grid',
  tableStyleList: 'grid',
  tableStyleShaded: 'grid',
  tableStyleNone: 'grid',
  tableStyleGridLight: 'grid',
  tableStyleAccentHeader: 'grid',
  tableStyleAccentStriped: 'grid',
  tableStyleOutline: 'grid',
  tableStyleBandedColumns: 'grid',
  tableStyleFirstCol: 'grid',
  tableStyleLastRow: 'grid',
  tableStyleGridThick: 'grid',
  tableStyleWordGrid: 'grid',
  tableMergeCells: 'table-merge-cells',
  tableSplitCells: 'table-split-cells',
  tableSplit: 'table-split-cells',
  tableDistributeColumns: 'table-resize-column',
  tableCellTop: 'textbox-align-top',
  tableCellCenter: 'textbox-align-middle',
  tableCellBottom: 'textbox-align-bottom',
  tableAlignLeft: 'align-left',
  tableAlignCenter: 'align-center',
  tableAlignRight: 'align-right',
  picture: 'image',
  drawing: 'draw_shape',
  video: 'video',
  link: 'link',
  bookmark: 'bookmark',
  crossReference: 'document_link',
  newComment: 'comment_add',
  header: 'header',
  footer: 'footer',
  headerFooterMenu: 'document_header_footer',
  removeHeader: 'delete',
  removeFooter: 'delete',
  tableSort: 'sortParagraphs',
  tableAutoFit: 'table-resize-column',
  tableProperties: 'options',
  pageNumber: 'document_page_number',
  textBox: 'textbox',
  equation: 'sigma',
  symbol: 'omega',
  drawSelect: 'cursor',
  drawPen: 'pen',
  drawHighlighter: 'highlight',
  drawRuler: 'ruler',
  eraserSmall: 'eraser',
  eraserMedium: 'eraser',
  lassoSelect: 'lassoSelect',
  drawInkMode: 'drawInkMode',
  fingerPainting: 'fingerPainting',
  penFavorite: 'pen',
  addPenFavorite: 'add',
  inkStart: 'pen',
  inkHide: 'inkHide',
  inkDeleteAll: 'trash',
  drawEraser: 'eraser',
  drawClear: 'trash',
  pageColor: 'color_background',
  pageBorders: 'border_outside',
  layoutPageColor: 'color_background',
  layoutPageBorders: 'border_outside',
  watermark: 'watermark',
  insertToc: 'toc',
  insertTocInsert: 'toc',
  updateToc: 'refresh',
  insertFootnote: 'footnote',
  insertEndnote: 'document_endnote',
  nextNote: 'arrow_right',
  insertCitation: 'quote',
  bibliography: 'book',
  insertCaption: 'caption',
  bookmarkRef: 'bookmark',
  crossRef: 'document_link',
  spelling: 'text_grammar_checkmark',
  wordCount: 'count',
  accessibility: 'accessibility',
  reviewCommentNew: 'comment_add',
  reviewCommentDelete: 'comment_dismiss',
  trackChanges: 'track',
  reviewPane: 'pane',
  readMode: 'book',
  printLayout: 'print',
  webLayout: 'webLayout',
  immersive: 'immersive',
  darkMode: 'moon',
  ruler: 'ruler',
  navigation: 'panel_left_text',
  newWindow: 'newwindow',
  fullscreen: 'fullscreen',
  help: 'help',
  shortcuts: 'keyboard',
  feedback: 'person_feedback',
  moreHome: 'more_horizontal',
  tableGrid: 'table',
  alignMenu: 'align-left',
  spacingMenu: 'text_line_spacing',
  stylePicker: 'styleSets',
  marginsMenu: 'document_margins',
  orientationMenu: 'orientation',
  pageSizeMenu: 'document_width',
  columnsMenu: 'column_triple',
  columnsMore: 'column_triple',
  breaksMenu: 'document_split_hint',
  breakPage: 'document_page_break',
  breakColumn: 'column_double_compare',
  breakSection: 'document_split_hint',
  layoutIndentDec: 'text-indent-dec',
  layoutIndentInc: 'text-indent-inc',
  pageColorMenu: 'color_background',
  markup: 'track',
  acceptAll: 'checkmark',
  rejectAll: 'dismiss',
  reviewCommentPrev: 'comment_arrow_left',
  reviewCommentNext: 'comment_arrow_right',
  zoom: 'zoom_in',
  zoomMenu: 'zoom_in',
  pageWidth: 'document_width',
  wholePage: 'page_fit',
  tableBorderTop: 'border_top',
  tableBorderBottom: 'border_bottom',
  tableBorderLeft: 'border_left',
  tableBorderRight: 'border_right',
  tableBorderDiagDown: 'border_all',
  tableBorderDiagUp: 'border_inside',
  tableBorderNone: 'border_none',
};

import { WORD_MS_ICON_PATHS } from './word-ms-icons';
import { WORD_MS_ICON_FILLS, WORD_MS_ICON_VIEWBOX } from './word-ms-icon-fills';
import { WORD_RIBBON_ICONS } from './word-ribbon-icons';

/** Fluent UI System Icons (the icon set used by Office for the web). */
export function wordIconPaths(commandId: string): string[] {
  if (WORD_RIBBON_ICONS[commandId]) return [WORD_RIBBON_ICONS[commandId].body];
  const name = WORD_COMMAND_ICONS[commandId];
  return name ? OFFICE_ICON_PATHS[name] ?? FLUENT_ICON_PATHS[name] ?? [] : [];
}

/** Microsoft icons lifted from Word (2048x2048 viewBox) keyed by our command ids. */
const MS_ICON_ALIASES: Record<string, string> = {
  // Word's Insert Table button uses the Microsoft artwork (grid with the dark blue
  // header row), not the plain Fluent grid the plugin used to draw.
  table: 'tableGrid',
  spacingMenu: 'lineSpacing',
  bordersMenu: 'paragraphBorders',
  marginsMenu: 'margins',
  orientationMenu: 'orientation',
  pageSizeMenu: 'pageSize',
  columnsMenu: 'columns',
  columnsMore: 'columns',
  lineNumbersMenu: 'lineNumbers',
  layoutPageBorders: 'pageBorders',
  layoutPageColor: 'pageColor',
  pageColorMenu: 'pageColor',
  insertTocInsert: 'insertToc',
  viewEndnotes: 'insertEndnote',
  reviewCommentNew: 'newComment',
  trackChanges: 'markup',
};

/** Full Office SVG markup for a command, so multiple paths/fills render intact. */
export function wordIconSvg(commandId: string): string {
  // Ribbon glyphs come from the 16 px Fluent grid: Word's own 2048 (and the
  // pixel-traced 13x14) artwork turns to grey mush inside the 16 px ribbon box.
  const fluent = WORD_RIBBON_ICONS[commandId];
  if (fluent) {
    return `<svg viewBox="${fluent.box}" fill="currentColor" aria-hidden="true">${fluent.body}</svg>`;
  }
  const resolved = MS_ICON_ALIASES[commandId] ?? commandId;
  const filled = WORD_MS_ICON_FILLS[commandId] ?? WORD_MS_ICON_FILLS[resolved];
  if (filled?.length) {
    const box = WORD_MS_ICON_VIEWBOX[commandId] ?? WORD_MS_ICON_VIEWBOX[resolved] ?? '0 0 2048 2048';
    return `<svg viewBox="${box}" aria-hidden="true">${filled.map((p) => `<path d="${p.d}" fill="${p.fill}"/>`).join('')}</svg>`;
  }
  const ms = WORD_MS_ICON_PATHS[commandId] ?? WORD_MS_ICON_PATHS[resolved];
  if (ms?.length) {
    return `<svg viewBox="0 0 2048 2048" fill="currentColor" aria-hidden="true">${ms.map((d) => `<path d="${d}"/>`).join('')}</svg>`;
  }
  const name = WORD_COMMAND_ICONS[commandId];
  const body = name ? OFFICE_ICON_SVG[name] ?? null : null;
  if (!body) {
    const paths = wordIconPaths(commandId);
    return paths.length ? `<svg viewBox="0 0 20 20" aria-hidden="true">${paths.map((d) => `<path d="${d}"/>`).join('')}</svg>` : '';
  }
  return `<svg viewBox="0 0 20 20" aria-hidden="true">${body}</svg>`;
}

/** Layered two-tone Fluent SVG markup (base glyph + swatch-tinted accent layer). */
export function wordLayeredIconSvg(baseKey: string, accentKey: string): string {
  const base = OFFICE_ICON_SVG[baseKey] ?? '';
  const accent = OFFICE_ICON_SVG[accentKey] ?? '';
  if (!base && !accent) return '';
  const accentLayer = accent ? `<g class="op-icon-accent">${accent}</g>` : '';
  return `<svg viewBox="0 0 20 20" aria-hidden="true">${accentLayer}${base}</svg>`;
}

/** Word's strip shows six table styles plus the expander; the rest live in "More". */
export const TABLE_STYLE_MORE_ITEMS: WordRibbonItem[] = [
  sl('tableStylePlain5', 'office.word.table.stylePlain5', { compact: false }),
];
