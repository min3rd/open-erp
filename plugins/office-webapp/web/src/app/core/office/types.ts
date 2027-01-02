import type { XmlNode } from '../binary/xml';
import type { ChartLayout, ChartType } from './chart';
import type { WordComment } from './comments';
import type { PptAnimation, PptTransition } from './ppt-effects';
import type { WordSectionInfo } from './word-section';
import type { ExcelAnalysis } from './xlsx-analysis';
import type { WordNotes } from './word-notes';

export type { WordNote, WordNotes } from './word-notes';
import type { CitationSource } from './word-citations';
import type { WordEquation } from './word-equation';
import type { InkStroke } from './word-ink';

export type OfficeApp = 'word' | 'excel' | 'ppt' | 'pdf';

export interface WordChart {
  type: ChartType;
  title?: string;
  categories: string[];
  series: Array<{ label: string; values: number[]; color: string }>;
  width: number;
  height: number;
  layout: ChartLayout;
}

export interface WordFloat {
  x: number;
  y: number;
  wrap: 'square' | 'tight' | 'through' | 'none' | 'topAndBottom' | 'behind' | 'front';
  z: number;
  rotate: number;
  hidden?: boolean;
  anchorId?: string;
}

export interface WordGroup {
  width: number;
  height: number;
  children: WordRun[];
}

export type WordPictureStyle =
  | 'simpleFrame' | 'beveledMatte' | 'metalFrame' | 'dropShadow' | 'reflectedRounded'
  | 'softEdgeRectangle' | 'doubleFrameBlack' | 'thickMatteBlack' | 'simpleFrameBlack' | 'beveledOvalBlack'
  | 'compoundFrameBlack' | 'moderateFrameBlack' | 'centerShadowRectangle' | 'roundedDiagonalCornerWhite'
  | 'snipDiagonalCornerWhite' | 'moderateFrameWhite' | 'rotatedWhite' | 'perspectiveShadowWhite'
  | 'relaxedPerspectiveWhite' | 'softEdgeOval' | 'bevelRectangle' | 'bevelPerspective'
  | 'reflectedPerspectiveRight' | 'bevelPerspectiveLeftWhite' | 'reflectedBevelBlack' | 'reflectedBevelWhite'
  | 'metalRoundedRectangle' | 'metalOval';

export interface WordRun {
  text: string;
  rStyle?: string;
  bold?: boolean;
  italic?: boolean;
  underline?: boolean;
  underlineStyle?: 'single' | 'double' | 'dotted' | 'dashed' | 'wavy';
  strike?: boolean;
  dstrike?: boolean;
  /** w:caps: Word shows the run in capitals without changing the stored text. */
  caps?: boolean;
  smallCaps?: boolean;
  /** w:vertAlign: superscript/subscript runs. */
  vertAlign?: 'superscript' | 'subscript';
  color?: string;
  shading?: string;
  sizePt?: number;
  font?: string;
  highlight?: string;
  charSpacingPx?: number;
  hidden?: boolean;
  columnBreak?: boolean;
  imagePath?: string;
  imageWidth?: number;
  imageHeight?: number;
  /** Picture style id persisted as a:ln + a:effectLst (+ a:prstGeom) combinations. */
  pictureStyle?: WordPictureStyle;
  /** a:alphaModFix: 0 = opaque, 100 = fully transparent. */
  transparency?: number;
  /** Picture outline (a:ln) in CSS pixels. */
  pictureBorder?: { color: string; widthPx: number };
  /** a:srcRect crop in percent (0-100) from each edge. */
  pictureCrop?: { left: number; top: number; right: number; bottom: number };
  unsupportedImageFormat?: string;
  alt?: string;
  videoUrl?: string;
  link?: string;
  textBox?: { text: string; width: number; height: number; shape?: string; fill?: string; outline?: string };
  chart?: WordChart;
  equation?: { mathMl: string; label: string; display?: boolean };
  noteRef?: { kind: 'footnote' | 'endnote'; id: number; label: string };
  pageBreak?: boolean;
  mergeField?: string;
  mergeRule?: MergeRule;
  float?: WordFloat;
  group?: WordGroup;
  groupOffset?: { x: number; y: number };
  rotate?: number;
  smartArt?: WordSmartArt;
  xmlNode?: XmlNode;
}

export interface WordSmartArtNode {
  text: string;
  node?: XmlNode;
}

/** Word SmartArt: paragraph-level dgm:* parts plus the relIds graphic. */
export interface WordSmartArt {
  dataPath: string;
  layoutPath: string;
  quickStylePath?: string;
  colorsPath?: string;
  widthPx: number;
  heightPx: number;
  nodes: WordSmartArtNode[];
  dataRoot?: XmlNode;
  layoutRoot?: XmlNode;
  quickStyleRoot?: XmlNode;
  colorsRoot?: XmlNode;
}

export interface MergeRule {
  kind: 'next' | 'if';
  field?: string;
  operator?: '=' | '<>' | '>' | '<' | '>=' | '<=';
  value?: string;
  trueText?: string;
  falseText?: string;
}

export interface WordParagraph {
  style?: string;
  headingLevel?: number;
  align?: 'left' | 'center' | 'right' | 'justify';
  indent?: number;
  indentRight?: number;
  firstLineIndent?: number;
  hangingIndent?: number;
  /** w:bidi: right-to-left paragraph direction. */
  rtl?: boolean;
  lineSpacing?: number;
  lineHeightPx?: number;
  fontSizePt?: number;
  fontFamily?: string;
  spaceBeforePx?: number;
  spaceAfterPx?: number;
  pageBreakBefore?: boolean;
  listType?: 'bullet' | 'number';
  listLevel?: number;
  listNumId?: string;
  /** Numbering inherited from the paragraph style, e.g. Heading1's numId. */
  numbering?: { id: string; level: number };
  shading?: string;
  borders?: boolean;
  borderSides?: { top?: string; bottom?: string; left?: string; right?: string };
  sectionBreakAfter?: boolean;
  storedPageBreak?: boolean;
  /** Character offsets of Word's w:lastRenderedPageBreak markers. */
  storedBreakOffsets?: number[];
  keepNext?: boolean;
  keepLines?: boolean;
  widowControl?: boolean;
  contextualSpacing?: boolean;
  /** True when the document provides styles.xml so heading colors come from styles instead of fallback accent. */
  styledHeading?: boolean;
  tabs?: Array<{ posPx: number; align: 'left' | 'center' | 'right' | 'decimal'; leader?: 'none' | 'dot' | 'hyphen' | 'underscore' }>;
  runs: WordRun[];
  xmlNode?: XmlNode;
  /** Model paragraph index when this paragraph is a cell slice on a table page. */
  sourceIndex?: number;
  /** Inclusive character offset when a cell paragraph is sliced across pages. */
  charStart?: number;
  /** Exclusive character offset when a cell paragraph is sliced across pages. */
  charEnd?: number;
}

/**
 * Cell look taken from w:tcPr, the way Word resolves it: shading fill, vertical
 * alignment, per-edge borders (w:val="nil" means no line) and cell margins.
 */
export interface WordCellStyle {
  fill?: string;
  valign?: 'top' | 'center' | 'bottom';
  borderTop?: boolean;
  borderLeft?: boolean;
  borderBottom?: boolean;
  borderRight?: boolean;
  borderTopStyle?: string;
  borderLeftStyle?: string;
  borderBottomStyle?: string;
  borderRightStyle?: string;
  hasExplicitBorders?: boolean;
  borderWidthPx?: number;
  borderColor?: string;
  /** Diagonal rules drawn inside the cell (w:tl2br / w:tr2bl). */
  diagDown?: boolean;
  diagUp?: boolean;
  /** Borders painted per edge by the Table Design border painter. */
  borderPainter?: boolean;
  padLeftPx?: number;
  padRightPx?: number;
  padTopPx?: number;
  padBottomPx?: number;
}

/**
 * Word's merged-cell markup: w:gridSpan widens one cell, and a vertical merge is
 * stored as a restart cell plus a continue cell in each row it covers.
 */
export interface WordCellSpan {
  colSpan?: number;
  vMerge?: 'restart' | 'continue';
}

export interface WordTableBorders {
  top?: string;
  bottom?: string;
  left?: string;
  right?: string;
  insideH?: string;
  insideV?: string;
}

export type WordBlock =
  | { kind: 'paragraph'; paragraph: WordParagraph; sectionIndex?: number }
  | { kind: 'table'; rows: WordParagraph[][][]; nested?: WordNestedTable[]; grid?: number[]; rowHeights?: number[]; cantSplitRows?: boolean[]; headerRows?: number; cellStyles?: (WordCellStyle | undefined)[][]; cellSpans?: (WordCellSpan | undefined)[][]; splitRow?: boolean; splitRows?: boolean[]; sectionIndex?: number; align?: 'left' | 'center' | 'right'; widthPct?: number; rowMap?: number[]; fragment?: boolean; breakHints?: TableBreakHint[]; xmlNode?: XmlNode; tableWidthPx?: number; colWidthsPx?: number[]; borderless?: boolean; tableBorders?: WordTableBorders; tableLook?: WordTableLook };

/** Word's w:tblLook flags: each Table Style Option toggles its own bit. */
export interface WordTableLook {
  firstRow: boolean;
  lastRow: boolean;
  firstCol: boolean;
  lastCol: boolean;
  bandedRows: boolean;
  bandedCols: boolean;
}

export interface TableBreakHint {
  row: number;
  cell: number;
  /** Character offset in the cell text (paragraphs joined with newline). */
  offset: number;
}

export interface WordNestedTable {
  row: number;
  cell: number;
  afterParagraph: number;
  rows: WordParagraph[][][];
  grid?: number[];
  rowHeights?: number[];
  headerRows?: number;
  cellStyles?: (WordCellStyle | undefined)[][];
  cellSpans?: (WordCellSpan | undefined)[][];
  nested?: WordNestedTable[];
  tableWidthPx?: number;
  colWidthsPx?: number[];
  borderless?: boolean;
  tableBorders?: WordTableBorders;
}

export interface WordDocument {
  blocks: WordBlock[];
  wordCount: number;
  pageSize: { width: number; height: number };
  pageMargins?: { top: number; bottom: number; left: number; right: number };
  mainDocumentPath?: string;
  appPages?: number;
  warnings: string[];
  sourceFormat?: 'docx' | 'dotx' | 'doc' | 'rtf' | 'odt' | 'wordml' | 'html';
  readOnlyLegacy?: boolean;
  evenAndOddHeaders?: boolean;
  xmlRoot?: XmlNode;
  pageColor?: string;
  watermark?: string;
  protected?: boolean;
  autoHyphenation?: boolean;
  theme?: { accent: string; font: string; accents?: string[]; minorFont?: string; colors?: Record<string, string> };
  styleSet?: string;
  comments?: WordComment[];
  sections?: WordSectionInfo[];
  notes?: WordNotes;
  sources?: CitationSource[];
  citationRoot?: XmlNode;
  citationPath?: string;
  equations?: WordEquation[];
  inkStrokes?: InkStroke[];
  inkPath?: string;
  /** Per-numId level formats from numbering.xml, for style-based numbering. */
  numberingFormats?: Map<string, WordNumberingFormat>;
  packageEntries?: Map<string, Uint8Array>;
}

/** One numbering definition: which abstract list it points at and its level text. */
export interface WordNumberingLevel {
  format: string;
  text: string;
  start: number;
  indentTwips?: number;
  hangingTwips?: number;
  firstLineTwips?: number;
  font?: string;
  hasStartOverride?: boolean;
}

export interface WordNumberingFormat {
  abstractId: string;
  levels: Map<number, WordNumberingLevel>;
}

export interface ExcelCell {
  ref: string;
  row: number;
  col: number;
  value: string;
  formula?: string;
  type: 'string' | 'number' | 'boolean' | 'error' | 'empty';
  xmlNode?: XmlNode;
  styleIndex?: number;
  style?: CellStyle;
  /** External/internal link carried by the worksheet hyperlink list. */
  hyperlink?: ExcelHyperlink;
  /** F52/F47: legacy note or threaded comment anchor. */
  note?: string;
  /** F36/F44: structured-table checkbox cell. */
  checkbox?: boolean;
  /** Dynamic-array spill anchor or bounding range (e.g. A1:C3). */
  spillParent?: string;
  spillRange?: string;
}

export interface ExcelHyperlink {
  target?: string;
  location?: string;
  display?: string;
  tooltip?: string;
}

export interface CellStyle {
  bold?: boolean;
  italic?: boolean;
  underline?: boolean;
  doubleUnderline?: boolean;
  strike?: boolean;
  font?: string;
  sizePt?: number;
  color?: string;
  fill?: string;
  border?: boolean;
  borderTop?: boolean;
  borderRight?: boolean;
  borderBottom?: boolean;
  borderLeft?: boolean;
  borderDoubleBottom?: boolean;
  borderThick?: boolean;
  borderColor?: string;
  borderStyle?: 'thin' | 'medium' | 'dashed' | 'dotted' | 'double';
  align?: 'left' | 'center' | 'right';
  verticalAlign?: 'top' | 'middle' | 'bottom';
  wrapText?: boolean;
  indent?: number;
  rotation?: number;
  numberFormat?: string;
  /** Protection flags written to xf/protection; default is locked. */
  locked?: boolean;
  hidden?: boolean;
}

export interface ExcelSheetViewConfig {
  name: string;
  filter?: { column: number; value: string } | null;
  filterValue?: string;
  sortLevels?: Array<{ column: number; ascending: boolean }>;
  hiddenRows?: number[];
  hiddenCols?: number[];
  selectedCell?: string;
  viewMode?: 'normal' | 'pageLayout' | 'pageBreakPreview';
}

export type ExcelInkTool = 'pen' | 'highlighter' | 'eraser' | 'action';

export interface ExcelInkPoint {
  x: number;
  y: number;
}

export interface ExcelInkStroke {
  id: string;
  sheetIndex: number;
  tool: ExcelInkTool;
  color: string;
  width: number;
  points: ExcelInkPoint[];
}

export interface ExcelSheet {
  name: string;
  cells: Map<string, ExcelCell>;
  maxRow: number;
  maxCol: number;
  merges: string[];
  path?: string;
  xmlRoot?: XmlNode;
  freeze?: { row: number; col: number };
  comments?: Map<string, ExcelComment>;
  protected?: boolean;
  protectionOptions?: ExcelProtectionOptions;
  /** 1-based column widths in CSS px; absent = default (120). */
  colWidths?: Map<number, number>;
  /** 1-based row heights in CSS px; absent = default (20). */
  rowHeights?: Map<number, number>;
  hiddenRows?: Set<number>;
  hiddenCols?: Set<number>;
  /** F15: sheet view flags (gridlines/headings zoom/RTL). */
  view?: ExcelSheetView;
  /** F34: data-validation rules parsed from the worksheet part. */
  validations?: ExcelDataValidation[];
  hyperlinks?: Map<string, ExcelHyperlink>;
  /** F48: outline levels per 1-based row/column. */
  outline?: { rows?: Map<number, number>; cols?: Map<number, number> };
  /** F57: page setup/print options. */
  pageSetup?: ExcelPageSetup;
  /** F47: threaded comments (modern) vs legacy notes in `comments`. */
  threads?: Map<string, ExcelCommentThread>;
  namedViews?: Map<string, ExcelSheetViewConfig>;
  inkStrokes?: ExcelInkStroke[];
  tabColor?: string;
}

export interface ExcelSheetView {
  showGridLines?: boolean;
  showHeadings?: boolean;
  zoomScale?: number;
  rightToLeft?: boolean;
  tabSelected?: boolean;
  view?: 'normal' | 'pageBreakPreview' | 'pageLayout';
}

export interface ExcelDataValidation {
  sqref: string[];
  type?: string;
  operator?: string;
  allowBlank?: boolean;
  showInputMessage?: boolean;
  promptTitle?: string;
  prompt?: string;
  showErrorMessage?: boolean;
  errorTitle?: string;
  error?: string;
  errorStyle?: 'stop' | 'warning' | 'information';
  formula1?: string;
  formula2?: string;
}

export interface ExcelPageSetup {
  orientation?: 'portrait' | 'landscape';
  paperSize?: number;
  scale?: number;
  fitToWidth?: number;
  fitToHeight?: number;
  margins?: { left: number; right: number; top: number; bottom: number; header: number; footer: number };
  printArea?: string;
  printTitles?: string;
  printGridLines?: boolean;
  printHeadings?: boolean;
  printTitleRows?: string;
  printTitleCols?: string;
  rowBreaks?: number[];
  colBreaks?: number[];
  header?: string;
  footer?: string;
  centerHorizontally?: boolean;
  centerVertically?: boolean;
}

export interface ExcelProtectionOptions {
  passwordHash?: string;
  allowFormatCells?: boolean;
  allowInsertRows?: boolean;
  allowInsertCols?: boolean;
  allowDeleteRows?: boolean;
  allowDeleteCols?: boolean;
  allowSort?: boolean;
  allowAutoFilter?: boolean;
  paused?: boolean;
}

export interface ExcelCommentThread {
  ref: string;
  author: string;
  authorId?: string;
  date?: string;
  text: string;
  replies?: ExcelCommentReply[];
  resolved?: boolean;
  parentId?: string;
}

export interface ExcelCommentReply {
  author: string;
  authorId?: string;
  date?: string;
  text: string;
  id?: string;
}

export interface ExcelComment {
  ref: string;
  author: string;
  text: string;
}

export interface ExcelDocument {
  sheets: ExcelSheet[];
  warnings: string[];
  readOnlyLegacy?: boolean;
  analysis?: ExcelAnalysis;
  analysisRoot?: XmlNode;
  analysisPath?: string;
  packageEntries?: Map<string, Uint8Array>;
  workbookRoot?: XmlNode;
}

export type PptShapeType =
  | 'rect' | 'roundRect' | 'ellipse' | 'triangle' | 'diamond'
  | 'arrowRight' | 'line' | 'arrow' | 'textbox' | 'icon' | 'custom';

export type PptShapeKind =
  | 'text' | 'shape' | 'line' | 'image' | 'icon' | 'video' | 'audio'
  | 'smartart' | 'chart' | 'table' | 'group';

export type PptSmartArtLayout = 'list' | 'process' | 'cycle' | 'hierarchy' | 'relationship';

export type PptLayoutId =
  | 'TITLE' | 'TITLE_CONTENT' | 'SECTION_HEADER' | 'TWO_CONTENT'
  | 'COMPARISON' | 'TITLE_ONLY' | 'BLANK' | 'CONTENT_CAPTION' | 'PICTURE_CAPTION';

export interface PptChartData {
  type: ChartType;
  title?: string;
  categories: string[];
  series: Array<{ label: string; values: number[]; color: string }>;
  chartPath?: string;
  workbookPath?: string;
  showLegend?: boolean;
  showLabels?: boolean;
}

export interface PptInkStroke {
  id: string;
  tool: 'pen' | 'highlighter';
  color: string;
  width: number;
  points: Array<{ x: number; y: number }>;
}

export interface PptHeaderFooter {
  showDate?: boolean;
  dateText?: string;
  showFooter?: boolean;
  footerText?: string;
  showSlideNumber?: boolean;
  hideOnTitle?: boolean;
}

export interface PptTheme {
  id: string;
  name: string;
  variantId?: string;
  primary: string;
  accent: string;
  background: string;
  text: string;
  fontFamily: string;
  secondaryColors?: string[];
}

export interface PptCustomShow {
  id: number;
  name: string;
  slideIndexes: number[];
}

export interface PptMasterInfo {
  path: string;
  name: string;
  titleText?: string;
  bodyText?: string;
  background?: string;
}

export interface PptLayoutInfo {
  id: string;
  name: string;
  path?: string;
  layoutId?: PptLayoutId;
  placeholders?: Array<{ type: string; x: number; y: number; width: number; height: number }>;
}

export interface PptShape {
  id: string;
  name?: string;
  text: string;
  x: number;
  y: number;
  width: number;
  height: number;
  fontSizePt?: number;
  fontFamily?: string;
  bold?: boolean;
  italic?: boolean;
  underline?: boolean;
  color?: string;
  align?: 'left' | 'center' | 'right' | 'justify';
  bullet?: boolean;
  fill?: string;
  stroke?: string;
  strokeWidth?: number;
  opacity?: number;
  rotation?: number;
  shapeType?: PptShapeType;
  link?: string;
  alt?: string;
  hidden?: boolean;
  zIndex?: number;
  textNode?: XmlNode;
  xmlNode?: XmlNode;
  kind?: PptShapeKind;
  mediaPath?: string;
  imagePath?: string;
  svgMarkup?: string;
  iconId?: string;
  tableRows?: string[][];
  chartData?: PptChartData;
  diagramPath?: string;
  diagramRoot?: XmlNode;
  smartArtLayout?: PptSmartArtLayout;
  smartArtColor?: string;
  smartArtNodes?: Array<{ text: string; node?: XmlNode }>;
  children?: PptShape[];
}

export interface PptCommentReply {
  id: number;
  author: string;
  text: string;
  date?: string;
}

export interface PptComment {
  id: number;
  author: string;
  text: string;
  date?: string;
  replies?: PptCommentReply[];
  resolved?: boolean;
}

export interface PptSlide {
  index: number;
  shapes: PptShape[];
  path?: string;
  xmlRoot?: XmlNode;
  transition?: PptTransition;
  animations?: PptAnimation[];
  hidden?: boolean;
  notes?: string;
  notesPath?: string;
  comments?: PptComment[];
  commentsPath?: string;
  background?: string;
  backgroundGradient?: string;
  backgroundImagePath?: string;
  layoutPath?: string;
  layoutName?: string;
  layoutId?: PptLayoutId;
  masterName?: string;
  headerFooter?: PptHeaderFooter;
  inkStrokes?: PptInkStroke[];
  inkPath?: string;
}

export interface PptDocument {
  slides: PptSlide[];
  width: number;
  height: number;
  warnings: string[];
  readOnlyLegacy?: boolean;
  theme?: PptTheme;
  customShows?: PptCustomShow[];
  masters?: PptMasterInfo[];
  layouts?: PptLayoutInfo[];
  headerFooter?: PptHeaderFooter;
  packageEntries?: Map<string, Uint8Array>;
  presentationRoot?: XmlNode;
  presentationRels?: Map<string, string>;
  presentationRelsRaw?: string;
  removedParts?: Set<string>;
}

export interface PdfPageInfo {
  pageCount: number;
  width: number;
  height: number;
  /** True when the trailer declares `/Encrypt`; opening needs a decrypt engine. */
  encrypted?: boolean;
}

export interface OfficeDocument {
  app: OfficeApp;
  fileName: string;
  word?: WordDocument;
  excel?: ExcelDocument;
  ppt?: PptDocument;
  pdf?: PdfPageInfo;
  warnings: string[];
}
