import { NgTemplateOutlet } from '@angular/common';
import { HttpClient, HttpEventType, type HttpEvent, type HttpResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component, ElementRef, HostListener, Input, type OnDestroy, QueryList, ViewChild, ViewChildren, computed, effect, inject, signal, untracked } from '@angular/core';
import { DomSanitizer, type SafeHtml, type SafeResourceUrl } from '@angular/platform-browser';
import {
  API_BASE_URL, I18nService, TranslatePipe, isOfficeFileName, openOfficeTarget, resolveSameOriginFileUrl,
  FilterFieldComponent, FilterToolbarComponent, FormActionsComponent, FormGridComponent, InputGroupComponent,
  SelectOption, SharpButtonComponent, SharpInputComponent, SharpSelectComponent, SharpTextareaComponent, SharpToggleComponent,
} from '@shared';
import { Subject, filter, firstValueFrom, lastValueFrom, takeUntil, tap, type Observable } from 'rxjs';
import { type OfficeDraftRecord, OfficeDraftService } from './core/persistence/office-draft.service';
import { attr, descendants, findChild, parseXml, type XmlNode } from './core/binary/xml';
import { numberToColumn, parseCellRef, parseXlsx } from './core/office/xlsx';
import { openOfficeFile } from './core/office/parser';
import { mediaMimeType } from './core/office/pptx';
import {
  addSlide, addSlideComment, addSlideWithLayout, alignPptShapes, applySlideLayout, deletePptShapes, deleteSlide,
  deleteSlideComment, distributePptShapes, duplicatePptShapes, groupPptShapes, insertPptShape, moveSlide,
  renamePptShape, reorderPptShapeZ, replyToSlideComment, setSlideBackground, setSlideNotes, setSlideSize,
  togglePptShapeHidden, toggleResolveSlideComment, toggleSlideHidden, ungroupPptShape, updatePptShapeGeometry,
  updatePptShapeStyle, updatePptShapeText,
} from './core/office/ppt-edit';
import {
  addSlideInkStroke, applyPptHeaderFooter, applyPptTheme, clearSlideInk, deleteCustomShow, eraseSlideInkAt,
  insertPptChart, insertPptIcon, insertPptMedia, insertPptPicture, insertPptSmartArt, insertPptTable,
  replaceInPpt, saveCustomShow, setPptShapeLink, setSlideBackgroundGradient, updatePptTableCell,
} from './core/office/ppt-objects';
import { PptHistoryStack } from './core/office/ppt-history';
import { exportPptSlideJpeg, exportPptToPdf } from './core/office/ppt-export';
import { PptStageComponent, type PptInkEvent, type PptInkTool, type PptShapeActionEvent, type PptShapeGeomEvent, type PptShapeTextEvent, type PptSlideActionEvent, type PptTableCellEvent, type PptViewMode } from './ui/ppt/ppt-stage.component';
import { PptPanelsComponent, type PptInsertEvent, type PptPanelId } from './ui/ppt/ppt-panels.component';
import type { PptAlignMode } from './core/office/ppt-geometry';
import { saveDocx } from './core/office/docx-save';
import { saveCsv, saveXlsx } from './core/office/xlsx-save';
import { savePptx } from './core/office/pptx-save';
import {
  evaluateFormula, evaluateFormulaDetailed, evaluateFormulaSteps, recalculateSheet, recalculateWorkbook,
  shiftFormulaRefs, rewriteFormulaForRangeMove, toggleRefAbsoluteAtCursor, traceDependents, tracePrecedents, type FormulaEvalStep,
} from './core/office/formula';
import { computeAutoFill, parseUserCellInput } from './core/office/excel-input';
import {
  findFormulaAutocomplete, parseActiveCallAtCursor, searchFormulaCatalog, type FormulaCategory,
} from './core/office/formula-catalog';
import { buildPivot, buildWorkbookPivot, parsePivotSource, type PivotAggregate, type PivotResult } from './core/office/pivot';
import {
  applyTableStyleOptions, convertTableToRange, removeFloatingObject, removeSparkline,
  setCellHyperlink, setWorkbookTheme, toggleCellCheckbox, upsertFloatingObject, upsertSparkline,
  type ExcelFloatingObject, type ExcelSparkline, type FloatingShapeKind,
} from './core/office/excel-objects';
import {
  EXCEL_PAPER_SIZES, EXCEL_THEMES, buildPageSetupPrintStyle, insertPageBreak as insertExcelPageBreak, removePageBreak,
  resetAllPageBreaks, setCustomPageMargins, setPageMarginsPreset, setPageOrientation, setPageScaleToFit,
  setPaperSize, setPrintArea, setPrintOptions, setPrintTitles, setSheetRightToLeft, type MarginPresetId,
} from './core/office/excel-page-setup';
import { buildChartModel, layoutChart, type ChartLayout, type ChartModel, type ChartSeriesConfig, type ChartType } from './core/office/chart';
import {
  parseExcelAnalysis, removeChart, removePivot, saveAnalysis, upsertChart, upsertPivot,
  type ExcelAnalysis, type SavedChartConfig, type SavedPivotConfig, type SavedSlicer, type SavedTable,
} from './core/office/xlsx-analysis';
import { addConditionalRule, addValidationRule, moveConditionalRule, type ConditionalRuleInput, type ValidationRuleInput } from './core/office/excel-rules';
import { createTableConfig, filterTableRows, slicerValues, type TableRow } from './core/office/excel-table';
import { parseConditionalRules, styleFor, rangeContains, clearConditionalRules, removeConditionalRule, type IconSetName } from './core/office/conditional';
import {
  computeDataTable, computeSubtotal, exportSheetJson, findSpecialCells, flashFillColumn, goalSeek,
  groupCols, groupRows, importJsonToSheet, rangeBounds, removeDuplicates, textToColumns, uniqueColumnValues,
  type GoToSpecialKind, type SubtotalFn,
} from './core/office/excel-data-tools';
import { listItems, parseValidations, validate } from './core/office/validation';
import {
  applyCellStyle, cellDisplayValue, clearFreezePane, freezeLabel, isDateOrTimeFormat, setFreezePane, styleOfCell,
} from './core/office/excel-format';
import { ensureWorkbookXmlStructure } from './core/office/xlsx-xml-sync';
import {
  currentRegion, findInSheet, rebuildSheetData, sortSheetRange, visibleRows,
  type SheetFilter, type SortKey, type SortRangeOptions,
} from './core/office/excel-sort';
import {
  autoSum, clearCell, deleteCells, deleteColumn, deleteRow, insertCells, insertColumn, insertRow,
  mergeAndCenter, mergeRange, normalizeRange, unmergeRange,
} from './core/office/excel-edit';
import {
  addDefinedName, hashExcelPassword, parseDefinedNames, pauseSheetProtection, removeDefinedName,
  setSheetProtection, setWorkbookProtection, workbookProtected, type DefinedName,
} from './core/office/excel-names';
import { writeSheetComments } from './core/office/excel-comments';
import {
  addThreadReply, deleteThread as deleteExcelThread, setThreadResolved, workbookThreads,
} from './core/office/excel-threads';
import {
  applyExcelSpellFix, cachedExcelPerformance, checkExcelSpelling, scanExcelAccessibility,
  type ExcelA11yIssue, type ExcelPerfReport, type ExcelSpellIssue,
} from './core/office/excel-review';
import {
  applyCommentAnchor, createComment, deleteThread, removeCommentAnchors, replyToComment,
  setResolved, threadOf, type WordComment,
} from './core/office/comments';
import {
  acceptAll, acceptRevision, listRevisions, rejectAll, rejectRevision, revisionCounts,
  revisionNodes, syncParagraphModel, trackEdit, trackWordDiffEdit, type Revision,
} from './core/office/track-changes';
import {
  animationCss, applyAnimations, applyTransition, moveAnimationAt, parseAnimations, transitionCss,
  type PptAnimation, type PptAnimationEffect, type PptTransition, type PptTransitionType,
} from './core/office/ppt-effects';
import {
  addAnnotation, annotationsForPage, annotationsStorageKey, createAnnotation, embedAnnotations,
  parseAnnotations, parseEmbeddedAnnotations, removeAnnotation, serializeAnnotations,
  type PdfAnnotation, type PdfAnnotationType,
} from './core/office/pdf-annotations';
import {
  extractPdfTextPages, pdfSearchSummary, searchPdfPages,
  type PdfSearchHit, type PdfTextPage,
} from './core/office/pdf-text';
import { PdfEngineErrorCode, type PdfEngine, type PdfEngineCapabilities, type PdfEngineKind } from './core/office/pdf-engine';
import { openPdfEngine, type PdfEnginePreferences } from './core/office/pdf-engine-factory';
import { createHttpPdfDecryptor, createHttpPdfServerTransport, type PdfDecryptOptions } from './core/office/pdf-engine-http';
import { isPdfFileName, resolveOfficeRuntimeConfig } from './core/office/office-runtime-config';
import type { PdfTextRun } from './core/office/pdf-render';
import {
  ensureHeaderFooter, insertPageNumberField, insertSectionBreak, sectionAt, setColumns,
  setHeaderFooterRichText, setHeaderFooterText, setLineNumbering, setPageBorder, setPageColor, setPageNumbering,
  setPageSetup, setTitlePage, type HeaderFooterLine, type HeaderFooterRef, type SectionBreakType,
} from './core/office/word-section';
import {
  accessibilitySummary, markTableHeader, scanAccessibility, setImageAlt,
  type AccessibilityIssue,
} from './core/office/word-accessibility';
import {
  deleteNote, ensureNote, setNoteNumbering, updateNoteText, type NoteKind, type NoteNumberFormat, type NoteRestart,
  type WordNote, type WordNotes,
} from './core/office/word-notes';
import {
  addCitationSource, apaBibliography, insertBibliography, insertCitation, removeCitationSource,
  type CitationSource,
} from './core/office/word-citations';
import {
  addBookmark, insertCrossReference, insertToc, parseBookmarks, removeBookmark, removeToc, syncTocPageNumbers as syncTocPages, tocEntries,
  type WordBookmark,
} from './core/office/word-toc';
import {
  deleteEquation, equationLabel, insertEquation, parseEquations, updateEquation, type EquationKind, type EquationInput,
  type WordEquation,
} from './core/office/word-equation';
import {
  addInkStroke, clearInk, inkPointsValue, removeInkStroke, type InkPoint, type InkStroke,
} from './core/office/word-ink';
import {
  acceptedText, paragraphHasRevision, paragraphSegments, revisionStyle, setAcceptedText,
  type MarkupMode, type MarkupSegment,
} from './core/office/word-markup';
import { findWordMatches, replaceWordText, type WordFindMatch } from './core/office/word-find';
import { insertWordImage, insertWordTable, insertWordVideo, insertTextBox, insertWordShape } from './core/office/word-insert';
import {
  deleteTableColumn, deleteTableRow, deleteWordTable, distributeTableColumns, insertTableColumn,
  insertTableRow, mergeTableCells, setRowVerticalAlign, setTableAlignment, setTableHeaderRow, splitTableCells,
  applyTableStyle, applyTableCellBorder, applyTableCellShading, setTableColumnWidthPx, setTableRowHeightPx, tableCellLayout,
  setTableLookFlag, tableLookOf, tableStylePresetOf, DEFAULT_TABLE_LOOK, readWordTableProperties,
  setTableWidth, setTableCellMargins, setTableBordersPreset, setTableAllowRowBreak, splitWordTable,
  type WordTableMargins, type WordTableStylePreset,
} from './core/office/word-tables';
import { insertHyperlink, removeHyperlink, updateHyperlink } from './core/office/word-link';
import { applySpellSuggestion, checkWordSpelling, type SpellIssue } from './core/office/word-spell';
import { insertCaption, insertCoverPage, insertTableOfFigures, setWatermark } from './core/office/word-extra';
import { synonymsFor, thesaurusWords } from './core/office/word-thesaurus';
import { setDocumentProtection } from './core/office/word-protect';
import { setAutoHyphenation } from './core/office/word-settings';
import { applyStyleSet, applyWordTheme, WORD_STYLE_SETS, WORD_THEMES } from './core/office/word-theme';
import { restoreWord, snapshotWord, type WordCaretSnapshot, type WordSnapshot } from './core/office/word-history';
import { escapeHtmlAttr, sanitizeCssColor, sanitizeCssFont, sanitizeLinkUrl, sanitizeSvgBytes } from './core/office/url-safety';
import {
  applyParagraphFormat, applyParagraphFormatToParagraph, insertBlankPage, insertColumnBreak, insertPageBreak, paragraphHasPageBreak, setParagraphBorders,
  sortBodyParagraphs, toggleParagraphBorders, type ListVariant, type ParagraphBorderMode, type ParagraphFormatInput, type WordStyle,
} from './core/office/word-format';
import {
  applyFormatToParagraph, applyParagraphFragmentTexts, applyRunFormat, clearRunFormat, insertFormattedRuns,
  insertFormattedRunsInParagraph, mergeRuns, paragraphPlainText, replaceParagraphRange, replaceRangeInParagraph,
  rewriteParagraphRuns, splitRunsAtOffset, type RunFormatInput,
} from './core/office/word-runs';
import { ensureContrast } from './core/office/word-dark-contrast';
import { OfficeStorageService, type OfficeDocumentMeta, type OfficeDocumentPermission, type OfficeDocumentVersion } from './core/persistence/office-storage.service';
import type { CellStyle, ExcelCell, ExcelDocument, ExcelHyperlink, ExcelInkStroke, ExcelSheet, ExcelSheetViewConfig, OfficeApp, OfficeDocument, PptDocument, PptShape, WordBlock, WordCellSpan, WordCellStyle, WordDocument, WordNestedTable, WordParagraph, WordRun, WordTableBorders, WordTableLook } from './core/office/types';
import { applyViewToSheet, captureSheetView, exitSheetView, saveSheetViews, sheetViewsFor } from './core/office/excel-sheet-views';
import { addExcelInkStroke, clearExcelInk, inkPolyline, removeExcelInkStroke } from './core/office/excel-ink';
import { applyWorkerValues, excelCalcWorkerAvailable, recalcDocumentInWorker } from './core/office/excel-calc-client';
import { WORD_RIBBON, WORD_COMMAND_ICONS, wordRibbonTab, wordSingleLineGroups, wordClassicGroups, wordIconPaths, wordIconSvg, wordLayeredIconSvg, TABLE_STYLE_MORE_ITEMS, type WordRibbonGroup, type WordRibbonItem, type WordRibbonTabId } from './core/office/word-ribbon';
import { WORD_MS_PICTURE_SWATCH } from './core/office/word-ms-picture';
import { OFFICE_ICON_SVG } from './core/office/word-office-icons';
import { WORD_RIBBON_ICONS, WORD_UI_ICONS } from './core/office/word-ribbon-icons';
import { EXCEL_UI_ICONS } from './core/office/excel-fluent-icons';
import { ExcelGridComponent, type ExcelGridEdit, type ExcelGridResize, type TraceArrow } from './ui/excel/excel-grid.component';
import { WORD_RIGHT_PANELS, WORD_PANEL_WIDTH, wordPanelReserve } from './core/office/word-panels';
import { saveOdt } from './core/office/odt-save';
import { paginateBlocks, paginateToTarget, pageOfBlock, sliceParagraph, type WordPageItem, type WordPageModel } from './core/office/word-paginate';
import { wrapTextLines } from './core/office/word-text-metrics';
import { buildCellLines } from './core/office/word-table-flow';
import type { CellContent } from './core/office/word-table-flow';
import {
  ensureFloating, groupFloatingRuns, runFloats, setFloatHidden, setFloatPosition, setFloatRotation, setFloatWrap,
  setFloatZ, ungroupFloatingRun,
} from './core/office/word-arrange';
import {
  clearGeneratedIndex, hasGeneratedIndex, insertIndex, markIndexEntry, parseIndexEntries,
  type IndexEntry,
} from './core/office/word-index';
import {
  checkMergeErrors, emptyMailMergeState, finishMerge, insertAddressBlock, insertGreetingLine,
  insertLabels, insertMergeField, insertMergeRule, mergeFieldValue, parseMergeRows, ruleResult,
  type MailMergeState,
} from './core/office/word-mailmerge';
import { parseCsv } from './core/office/csv';
import { wordToMarkdown } from './core/office/word-markdown';
import { resizeRunObject, setRunAlt, setShapeColor, setPictureStyle, setPictureBorder, setPictureCrop, setPictureTransparency, setPictureRotation, cropFromDrag, cropToPixels, cropFromPixels, PICTURE_STYLE_CATALOG, type PictureStyleId, type PictureCropHandle } from './core/office/word-object';
import { insertWordSmartArt, updateWordSmartArt } from './core/office/word-smartart';
import { imagesToPdf, type PdfRasterPage, type PdfTextLine } from './core/office/word-pdf';

type RibbonTab = 'home' | 'insert' | 'table' | 'tableLayout' | 'picture' | 'shape' | 'draw' | 'design' | 'layout' | 'references' | 'mailings' | 'review'
  | 'view' | 'help' | 'formulas' | 'data' | 'transitions' | 'animations' | 'slideshow';

type RibbonMode = 'classic' | 'single' | 'tabs';
type WordMode = 'editing' | 'suggesting' | 'viewing';
type WordPopoverKind =
  | 'tableGrid' | 'fontPicker' | 'fontSizePicker' | 'fontColor' | 'highlight' | 'shading' | 'borders' | 'pageColor' | 'styles'
  | 'align' | 'spacing' | 'margins' | 'orientation' | 'pageSize' | 'columns'
  | 'breaks' | 'markup' | 'commentFilter' | 'zoom' | 'ribbonOptions' | 'moreHome' | 'modeMenu'
  | 'shareMenu' | 'fileStatus' | 'goToPage' | 'lineNumbers' | 'tableColor' | 'proofingLang'
  | 'cellShading' | 'tableStyles' | 'tableStyleOptions' | 'tableOptions'
  | 'pictureBorder' | 'pictureCrop' | 'pictureCropMenu' | 'pictureStyles' | 'specialIndent' | 'multilevelList'
  | 'excelFontPicker' | 'excelFontSizePicker' | 'excelFontColor' | 'excelFillColor' | 'excelBorders'
  | 'excelNumberFormat' | 'excelCellStyles' | 'excelFreeze' | 'excelClear' | 'excelInsertMenu'
  | 'excelDeleteMenu' | 'excelAutoSum' | 'excelSortMenu' | 'excelAllSheets' | 'excelInsertFn'
  | 'excelPasteSpecial' | 'excelMergeMenu' | 'excelFillMenu' | 'excelGoToSpecial' | 'excelFormulaCat' | 'excelColFilterMenu'
  | 'excelShapesMenu' | 'excelSparklineMenu' | 'excelHyperlinkMenu'
  | 'excelThemesMenu' | 'excelMarginsMenu' | 'excelOrientationMenu' | 'excelPaperSizeMenu' | 'excelPrintTitlesMenu';

/**
 * Word's web ribbon tabs. The plugin also ships Draw, Design and Mailings because
 * the browser build implements their commands (pens, themes, mail merge), so the
 * tab strip mirrors the desktop ribbon set instead of Word-on-the-web's subset.
 */
const WORD_WEB_BASE_TABS: RibbonTab[] = [
  'home', 'insert', 'draw', 'design', 'layout', 'references', 'mailings', 'review', 'view', 'help',
];

/**
 * Ribbon controls that open a popover instead of running a command. The ribbon
 * overflow menu re-dispatches them through this map because the original
 * trigger lives inside a hidden group and has no measurable anchor.
 */
const RIBBON_CONTROL_POPOVERS: Partial<Record<NonNullable<WordRibbonItem['control']>, { kind: WordPopoverKind; width: number; alignRight?: boolean }>> = {
  style: { kind: 'styles', width: 296, alignRight: true },
  stylePicker: { kind: 'styles', width: 296, alignRight: true },
  moreHome: { kind: 'moreHome', width: 240, alignRight: true },
  fontName: { kind: 'fontPicker', width: 236 },
  fontSize: { kind: 'fontSizePicker', width: 84 },
  highlight: { kind: 'highlight', width: 196 },
  fontColor: { kind: 'fontColor', width: 236 },
  shading: { kind: 'shading', width: 236 },
  cellShading: { kind: 'cellShading', width: 236 },
  alignMenu: { kind: 'align', width: 184 },
  spacingMenu: { kind: 'spacing', width: 196 },
  spacing: { kind: 'spacing', width: 196 },
  bordersMenu: { kind: 'borders', width: 200 },
  tableGrid: { kind: 'tableGrid', width: 224 },
  specialIndent: { kind: 'specialIndent', width: 220 },
  multilevelList: { kind: 'multilevelList', width: 240 },
  marginsMenu: { kind: 'margins', width: 200 },
  orientationMenu: { kind: 'orientation', width: 172 },
  pageSizeMenu: { kind: 'pageSize', width: 200 },
  columnsMenu: { kind: 'columns', width: 200 },
  breaksMenu: { kind: 'breaks', width: 172 },
  lineNumbersMenu: { kind: 'lineNumbers', width: 200 },
  markupMenu: { kind: 'markup', width: 200 },
  commentFilterMenu: { kind: 'commentFilter', width: 184 },
  zoomMenu: { kind: 'zoom', width: 200 },
  pageColorMenu: { kind: 'pageColor', width: 200 },
  tableColor: { kind: 'tableColor', width: 236 },
  tableStyleMore: { kind: 'tableStyles', width: 296 },
  tableMore: { kind: 'tableOptions', width: 220 },
  pictureBorder: { kind: 'pictureBorder', width: 236 },
  pictureStylesMore: { kind: 'pictureStyles', width: 240 },
};

/** Ribbon controls that toggle state instead of opening a popover or running a command. */
const RIBBON_CONTROL_ACTIONS: ReadonlyArray<NonNullable<WordRibbonItem['control']>> = [
  'layoutMore', 'pictureCrop', 'lockAspect', 'hyphenation',
];

/**
 * Classic-ribbon galleries keep their own horizontal scrolling flow instead of the
 * column-major packing Word uses for command groups.
 */
const RIBBON_FLOW_EXCLUDED_GROUPS = new Set(['styles', 'tableStyle', 'tableStyleOptions', 'pictureStyle', 'pictureStyles']);

const WORD_METRIC_SCALE = 1;
/**
 * The page card draws a 1px border, but Word's text area is the full page minus
 * its margins; the border must not shrink the text box the layout is measured
 * against.
 */
const WORD_PAGE_BORDER_PX = 0;
interface WordPainter {
  sourceIndex: number;
  run: RunFormatInput;
  paragraph: ParagraphFormatInput;
}

/** Row in the Alt+Q command search (Ribbon command or File menu action). */
interface OfficeCommandEntry {
  id: string;
  labelKey: string;
  groupKey?: string;
  tab?: RibbonTab;
}

const APP_TABS: Record<OfficeApp, RibbonTab[]> = {
  word: ['home', 'insert', 'draw', 'design', 'layout', 'references', 'mailings', 'review', 'view', 'help'],
  excel: ['home', 'insert', 'draw', 'layout', 'formulas', 'data', 'review', 'view', 'help'],
  ppt: ['home', 'insert', 'draw', 'design', 'transitions', 'animations', 'slideshow', 'review', 'view', 'help'],
  pdf: ['home', 'view'],
};

const ALL_RIBBON_TABS: RibbonTab[] = ['home', 'insert', 'table', 'tableLayout', 'picture', 'shape', 'draw', 'design', 'layout', 'references', 'mailings',
  'review', 'view', 'help', 'formulas', 'data', 'transitions', 'animations', 'slideshow'];

function tabFromUrl(): RibbonTab {
  try {
    const value = new URLSearchParams(location.search).get('tab') ?? '';
    return ALL_RIBBON_TABS.includes(value as RibbonTab) ? value as RibbonTab : 'home';
  } catch {
    return 'home';
  }
}

/** Route-driven UI state: the URL owns tab, view mode, nav, zoom, ruler, dark, ribbon and drawer. */
const URL_DRAWER_KEYS = [
  'comments', 'revisions', 'info', 'erp', 'share', 'settings', 'versionHistory', 'format', 'layout', 'pageSetup',
  'headerFooter', 'notes', 'citations', 'toc', 'equation', 'ink', 'mailMerge', 'index',
  'formatPicture', 'spell', 'wordCount', 'access', 'help',
] as const;

interface RecentOfficeFile {
  fileName: string;
  app: OfficeApp;
  docType: string;
  sizeBytes: number;
  openedAt: string;
  erpId?: string;
}

interface OfficeSettingsPref {
  darkMode?: boolean;
  rulerUnit?: 'cm' | 'in';
  ribbonMode?: RibbonMode;
  autoSaveDraft?: boolean;
  ribbonAutoAdjust?: boolean;
  proofingLanguage?: string | null;
}

const OFFICE_SETTINGS_KEY = 'openerp.office.settings.v1';
const OFFICE_RECENT_KEY = 'openerp.office.recent.v1';
const OFFICE_DRAFT_KEY = 'openerp.office.draft.v1';
/** Local files at or above this size use the cancellable chunked reader. */
const CHUNKED_FILE_READ_THRESHOLD = 2 * 1024 * 1024;
const CHUNKED_FILE_READ_BYTES = 1024 * 1024;

function readOfficeSettings(): OfficeSettingsPref {
  try {
    const raw = localStorage.getItem(OFFICE_SETTINGS_KEY);
    return raw ? JSON.parse(raw) as OfficeSettingsPref : {};
  } catch {
    return {};
  }
}

function readRecentFiles(): RecentOfficeFile[] {
  try {
    const raw = localStorage.getItem(OFFICE_RECENT_KEY);
    const parsed = raw ? JSON.parse(raw) as unknown : [];
    return Array.isArray(parsed) ? parsed.slice(0, 50) as RecentOfficeFile[] : [];
  } catch {
    return [];
  }
}
const URL_NAV_TABS = ['headings', 'find', 'replace', 'pages', 'results'] as const;

function readInkFavorite(): { color: string; width: number; style: 'pen' | 'highlighter'; lineStyle: 'solid' | 'dashed' | 'dotted' } | null {
  try {
    const raw = localStorage.getItem('office.word.ink.favorite');
    if (!raw) return null;
    const value = JSON.parse(raw) as Record<string, unknown>;
    const rawStyle = value['style'];
    const rawLine = value['lineStyle'];
    const style: 'pen' | 'highlighter' = rawStyle === 'highlighter' ? 'highlighter' : 'pen';
    const lineStyle: 'solid' | 'dashed' | 'dotted' = rawLine === 'dashed' || rawLine === 'dotted' ? rawLine : 'solid';
    return {
      color: typeof value['color'] === 'string' ? value['color'] : '#dc2626',
      width: Number(value['width']) || 2,
      style,
      lineStyle,
    };
  } catch {
    return null;
  }
}

@Component({
  selector: 'op-office-webapp-app',
  templateUrl: './office-webapp.component.html',
  styleUrl: './office-webapp.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [TranslatePipe, NgTemplateOutlet, ExcelGridComponent, PptStageComponent, PptPanelsComponent, FilterFieldComponent, FilterToolbarComponent, FormActionsComponent, FormGridComponent, InputGroupComponent, SharpButtonComponent, SharpInputComponent, SharpSelectComponent, SharpTextareaComponent, SharpToggleComponent],
})
export class OfficeWebappComponent implements OnDestroy {
  /** Theme supplied by the Core Plugin Host (layout light/dark). */
  readonly hostTheme = signal<'light' | 'dark'>(
    typeof document !== 'undefined' && document.documentElement.classList.contains('dark') ? 'dark' : 'light',
  );

  /**
   * True once the Core Plugin Host has explicitly supplied a theme. Standalone
   * boots have no host theme, so the route/preference state must win instead of
   * being reset to light by the host-theme effect (BUG-279).
   */
  private readonly hostThemeProvided = signal(false);

  @Input() set theme(value: 'light' | 'dark' | null | undefined) {
    this.hostThemeProvided.set(true);
    this.hostTheme.set(value === 'dark' ? 'dark' : 'light');
  }

  private readonly http = inject(HttpClient);
  private readonly apiBaseUrl = (inject(API_BASE_URL, { optional: true }) ?? '').replace(/\/$/, '');
  private readonly sanitizer = inject(DomSanitizer);
  private readonly storage = inject(OfficeStorageService);
  private readonly draftStore = inject(OfficeDraftService);
  private readonly i18n = inject(I18nService);
  private readonly hostRef = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly cdr = inject(ChangeDetectorRef);
  private rulerResizeObserver?: ResizeObserver;
  private ribbonResizeObserver?: ResizeObserver;
  private ribbonMeasureTimer: ReturnType<typeof setTimeout> | null = null;
  private autoAdjustTimer: ReturnType<typeof setTimeout> | null = null;
  private windowResizeListener?: () => void;
  private narrowQuery?: MediaQueryList;
  private narrowListener?: (event: MediaQueryListEvent) => void;
  private settingsHydrated = false;
  private ribbonPreAutoMode: RibbonMode = 'single';
  private userPinnedRibbonMode = false;
  private wordDomDirty = false;
  /**
   * Model/DOM epochs. A model-first mutation (insert picture, page break, blank
   * page, layout break, format command) bumps the model epoch and invalidates
   * any pending DOM to model sync: the DOM still shows the previous layout, so
   * syncing it back would delete or duplicate text (BUG-241/243/244/245).
   * The render effect copies the model epoch into the DOM epoch once Angular
   * has rebuilt the pages.
   */
  private wordModelEpoch = 0;
  private wordDomEpoch = 0;
  /** True while the caret lives in the Word page, so a re-render can restore it. */
  private wordEditorFocused = false;
  /** Caret to place after the next render, e.g. the paragraph Enter creates. */
  private pendingWordCaret: { paragraphIndex: number; offset: number } | null = null;
  /** Mobile page-fit factor mirrored into `--op-word-fit` (BUG-251). */
  readonly wordPageFit = signal(1);
  /**
   * Word's stored page breaks describe the file on disk. They stay valid until
   * the user edits a block; from then on pagination must fall back to measured
   * layout so stale breaks from the old layout cannot misplace content.
   */
  private wordStoredBreaksValid = true;
  private docLoadSeq = 0;
  /** Aborts the active local file read so Cancel returns control immediately. */
  private docLoadAbort: AbortController | null = null;
  private calibrationManifest: Promise<Set<string>> | null = null;
  readonly pendingDiscardAction = signal<{ labelKey: string; run: () => void } | null>(null);
  private activeHeaderFooterEl: HTMLElement | null = null;
  private headerFooterEditPageIndex = 0;
  private readonly pdfThumbCache = new Map<number, SafeResourceUrl>();
  private inkErasing = false;
  private inkLassoCurrent: InkPoint | null = null;
  /** Deep-link params (`?docId=…`) are re-applied after the ERP document opens. */
  private pendingDeepLinkParams: URLSearchParams | null = null;

  constructor() {
    const params = new URLSearchParams(location.search);
    const numberParam = (name: string, fallback: number): number => {
      if (!params.has(name)) return fallback;
      const value = Number(params.get(name));
      return Number.isFinite(value) ? value : fallback;
    };
    this.wordMetricScale = numberParam('metricScale', WORD_METRIC_SCALE);
    this.wordTableScale = numberParam('tableScale', 1);
    this.wordContentOffset = numberParam('contentOffset', 0);
    this.wordTargetDisabled = params.get('target') === '0';
    this.wordRowFlowEnabled = params.get('rowFlow') !== '0';
    this.wordEditEnabled = params.get('edit') !== '0';
    this.wordBreakHintsEnabled = params.get('breakHints') !== '0';
    this.wordBreakGate = numberParam('breakGate', 0.85);
    this.wordHintFloor = numberParam('hintFloor', 0.2);
    this.wordHintSlack = numberParam('hintSlack', 44);
    this.wordStoredBreakFloor = numberParam('storedBreakFloor', 0.6);
    this.wordPageStartGate = numberParam('pageStartGate', 0.75);
    // QA calibration: Word's own row heights for a document, e.g. the tall rows
    // of a wrapped table cell. Loaded from a JSON file so nothing is baked in.
    const floorsUrl = params.get('rowFloors');
    if (floorsUrl && /^\/(?:word-calibration|samples)\/[A-Za-z0-9._-]+\.json$/.test(floorsUrl)) {
      firstValueFrom(this.http.get<{
        documentSha256?: string;
        floors?: Record<string, Record<string, number>>;
        pageStarts?: Record<string, number[]>;
        paragraphBreaks?: Record<string, number>;
        paragraphLines?: Record<string, number>;
        pageContentHeight?: Record<string, number>;
        paragraphStarts?: number[];
      }>(floorsUrl))
        .then((data) => this.applyCalibration(data))
        .catch(() => undefined);
    }
    this.wordGlyphRounding = params.get('glyphRound') !== '0';
    this.narrowQuery = window.matchMedia('(max-width: 640px)');
    this.narrowWordPage.set(this.narrowQuery.matches);
    this.narrowListener = (event: MediaQueryListEvent) => this.narrowWordPage.set(event.matches);
    this.narrowQuery.addEventListener('change', this.narrowListener);
    const savedPrefs = readOfficeSettings();
    if (savedPrefs.rulerUnit === 'cm' || savedPrefs.rulerUnit === 'in') this.rulerUnit.set(savedPrefs.rulerUnit);
    if (typeof savedPrefs.autoSaveDraft === 'boolean') this.autoSaveDraft.set(savedPrefs.autoSaveDraft);
    if (typeof savedPrefs.ribbonAutoAdjust === 'boolean') this.ribbonAutoAdjust.set(savedPrefs.ribbonAutoAdjust);
    if (savedPrefs.proofingLanguage !== undefined) this.proofingLanguage.set(savedPrefs.proofingLanguage);
    if (!params.has('dark') && !params.has('bg') && typeof savedPrefs.darkMode === 'boolean') {
      this.wordDark.set(savedPrefs.darkMode);
      // Standalone exits have no host theme, so the saved preference must also
      // restore the dark chrome; inside Core the host-theme effect owns it.
      if (!this.hostThemeProvided()) this.wordChromeDark.set(savedPrefs.darkMode);
    }
    if (!params.has('ribbon') && (savedPrefs.ribbonMode === 'single' || savedPrefs.ribbonMode === 'classic' || savedPrefs.ribbonMode === 'tabs')) {
      this.ribbonMode.set(savedPrefs.ribbonMode);
      this.ribbonPreAutoMode = savedPrefs.ribbonMode;
      this.userPinnedRibbonMode = true;
    }
    this.settingsHydrated = true;
    this.windowResizeListener = () => {
      this.activePopover.set(null);
      this.fileMenuOpen.set(false);
      this.caretMenu.set(null);
      this.wordContextMenu.set(null);
      this.applyAutoAdjustRibbon();
      this.syncWordPageFit();
    };
    window.addEventListener('resize', this.windowResizeListener);
    this.wordRowFlowScale = numberParam('rowFlowScale', 1);
    if (params.get('mode') === 'view') {
      this.readingView.set(true);
    }
    this.applyUrlState(params);
    this.applyAutoAdjustRibbon();
    effect(() => this.syncUrlState());
    // IndexedDB draft autosave (AC-08/Q8): first save 700 ms after the document
    // becomes dirty, then every 3 s while it stays dirty. Saving again removes it.
    effect(() => {
      const doc = this.doc();
      const dirty = this.dirty();
      const enabled = this.autoSaveDraft();
      if (!doc || !enabled) return;
      const id = this.draftId(doc);
      if (!dirty) {
        untracked(() => void this.deleteDraftById(id));
        return;
      }
      const first = setTimeout(() => { void this.persistDraft(); }, 700);
      const repeat = setInterval(() => { void this.persistDraft(); }, 3000);
      return () => { clearTimeout(first); clearInterval(repeat); };
    });
    effect(() => {
      if (!this.draftRecoveryOpen()) return;
      untracked(() => void this.refreshDrafts());
    });
    // Canvas rendering is driven by the engine, page, zoom and rotation signals.
    effect(() => {
      const engine = this.pdfEngine();
      this.pdfPage();
      this.zoom();
      this.pdfRotation();
      this.pdfRenderTick();
      if (!engine || this.app() !== 'pdf') return;
      untracked(() => this.schedulePdfRender());
    });
    // A drawer restored from the URL must show the current table's values, not
    // the defaults that existed before the document finished loading.
    effect(() => {
      if (!this.tablePropsOpen()) return;
      if (!this.doc()) return;
      untracked(() => this.loadTableProperties());
    });
    effect(() => {
      if (!this.settingsHydrated) return;
      const pref: OfficeSettingsPref = {
        darkMode: this.wordDark(),
        rulerUnit: this.rulerUnit(),
        ribbonMode: this.userPinnedRibbonMode ? (this.ribbonAutoAdjust() ? this.ribbonPreAutoMode : this.ribbonMode()) : undefined,
        autoSaveDraft: this.autoSaveDraft(),
        ribbonAutoAdjust: this.ribbonAutoAdjust(),
        proofingLanguage: this.proofingLanguage(),
      };
      try { localStorage.setItem(OFFICE_SETTINGS_KEY, JSON.stringify(pref)); } catch { /* quota */ }
    });
    effect(() => {
      this.app();
      this.wordRenderKey();
      this.findIndex();
      this.wordFindMatches();
      this.spellIssues();
      queueMicrotask(() => this.syncWordHighlights());
    });
    // After every render the DOM matches the model again; restore the caret the
    // re-created page element dropped (BUG-242).
    effect(() => {
      this.wordRenderKey();
      this.wordDomVersion();
      if (this.app() !== 'word') return;
      queueMicrotask(() => this.afterWordDomRender());
    });
    effect(() => {
      this.wordDark();
      this.wordRenderKey();
      this.revisionTick();
      setTimeout(() => this.liftDarkHeadings(), 0);
    });
    effect(() => {
      this.activeTab();
      this.ribbonMode();
      this.app();
      this.ribbonOverlayOpen();
      this.navPaneOpen();
      this.hasRightWordPanel();
      this.scheduleRibbonOverflowMeasure();
    });
    // The plugin is mounted inside the Core shell: mirror its theme instead of
    // keeping an independent light chrome. Only apply it when the host really
    // supplied a theme; otherwise a standalone ?dark=1 / saved preference would
    // be overwritten during boot (BUG-279).
    effect(() => {
      if (!this.hostThemeProvided()) return;
      const dark = this.hostTheme() === 'dark';
      this.wordChromeDark.set(dark);
      const app = this.app();
      if (!app || app === 'word' || app === 'excel' || app === 'ppt') this.wordDark.set(dark);
    });
    const erpId = params.get('docId');
    if (erpId) {
      const versionParam = Number(params.get('version'));
      const erpVer = Number.isFinite(versionParam) && versionParam > 0 ? versionParam : undefined;
      this.pendingDeepLinkParams = params;
      void this.openErpById(erpId, erpVer);
    } else {
      const linkedUrl = params.get('fileUrl');
      const linkedName = params.get('fileName');
      if (linkedUrl && linkedName && isOfficeFileName(linkedName)) {
        void this.openLinkedFile(linkedUrl, linkedName);
      }
    }
    if (/\/files\/?$/.test(location.pathname)) {
      setTimeout(() => void this.openErpPanel(), 0);
    }
    effect(() => {
      this.inkStrokes();
      this.inkPreview();
      this.inkOpen();
      this.inkHidden();
      this.selectedInkIds();
      this.zoom();
      this.wordRenderKey();
      this.scheduleInkDraw();
    });
    effect(() => {
      const objectTab = this.activeWordObjectTab();
      if (objectTab) this.setTab(objectTab);
    });
    effect(() => {
      const run = this.selectedWordObject();
      if (this.pictureCropMode() && (!run || !run.imagePath)) this.pictureCropMode.set(false);
      if (this.formatPictureOpen() && (!run || !run.imagePath)) this.formatPictureOpen.set(false);
    });
  }

  @ViewChildren('inkCanvas') private inkCanvases?: QueryList<ElementRef<HTMLCanvasElement>>;
  private inkDrawQueued = false;

  private scheduleInkDraw(): void {
    if (this.inkDrawQueued) return;
    this.inkDrawQueued = true;
    requestAnimationFrame(() => {
      this.inkDrawQueued = false;
      this.drawInkLayers();
    });
  }

  private drawInkLayers(): void {
    const canvases = this.inkCanvases?.toArray() ?? [];
    const dpr = window.devicePixelRatio || 1;
    for (const reference of canvases) {
      const canvas = reference.nativeElement;
      const rect = canvas.getBoundingClientRect();
      if (!rect.width || !rect.height) continue;
      const width = Math.round(rect.width * dpr);
      const height = Math.round(rect.height * dpr);
      if (canvas.width !== width) canvas.width = width;
      if (canvas.height !== height) canvas.height = height;
      const context = canvas.getContext('2d');
      if (!context) continue;
      context.setTransform(dpr, 0, 0, dpr, 0, 0);
      context.clearRect(0, 0, rect.width, rect.height);
      if (this.inkHidden()) continue;
      const page = Number(canvas.dataset['page'] ?? 0);
      for (const stroke of this.inkStrokesForPage(page)) this.paintInkStroke(context, stroke, rect, false);
      const selected = this.selectedInkIds();
      for (const stroke of this.inkStrokesForPage(page)) {
        if (selected.includes(stroke.id)) this.paintInkStroke(context, stroke, rect, false, true);
      }
      const preview = this.inkPreviewForPage(page);
      if (preview) this.paintInkStroke(context, preview, rect, true);
      if (this.inkLassoStart && this.inkLassoCurrent && this.inkPage() === page) {
        const lx = Math.min(this.inkLassoStart.x, this.inkLassoCurrent.x) * rect.width;
        const ly = Math.min(this.inkLassoStart.y, this.inkLassoCurrent.y) * rect.height;
        const lw = Math.abs(this.inkLassoCurrent.x - this.inkLassoStart.x) * rect.width;
        const lh = Math.abs(this.inkLassoCurrent.y - this.inkLassoStart.y) * rect.height;
        context.save();
        context.strokeStyle = '#2563eb';
        context.lineWidth = 1.5;
        context.setLineDash([5, 3]);
        context.strokeRect(lx, ly, lw, lh);
        context.fillStyle = 'rgba(37, 99, 235, 0.08)';
        context.fillRect(lx, ly, lw, lh);
        context.restore();
      }
    }
  }

  private paintInkStroke(
    context: CanvasRenderingContext2D,
    stroke: InkStroke,
    rect: DOMRect,
    dashed: boolean,
    halo = false,
  ): void {
    if (stroke.points.length < 2) return;
    const zoomScale = Math.max(0.25, this.zoom() / 100);
    context.lineCap = 'round';
    context.lineJoin = 'round';
    context.globalAlpha = halo ? 0.3 : stroke.style === 'highlighter' ? 0.35 : 1;
    context.strokeStyle = halo ? '#2563eb' : stroke.color;
    context.setLineDash(dashed ? [4, 3] : stroke.lineStyle === 'dashed' ? [8, 5] : stroke.lineStyle === 'dotted' ? [2, 4] : []);
    for (let index = 1; index < stroke.points.length; index++) {
      const previous = stroke.points[index - 1];
      const current = stroke.points[index];
      const pressure = current.pressure ?? previous.pressure ?? 0.5;
      context.beginPath();
      context.lineWidth = Math.max(0.5, stroke.width * zoomScale * (0.35 + 0.65 * Math.max(0, Math.min(1, pressure)))) + (halo ? 6 : 0);
      context.moveTo(previous.x * rect.width, previous.y * rect.height);
      context.lineTo(current.x * rect.width, current.y * rect.height);
      context.stroke();
    }
    context.setLineDash([]);
    context.globalAlpha = 1;
  }

  measuredParagraphs(): number {
    this.wordHeightsTick();
    return this.paragraphHeights.size;
  }

  private advanceContext?: CanvasRenderingContext2D;
  private readonly advanceCache = new Map<string, number>();
  private wordGlyphRounding = true;

  /**
   * Advance width of `value` in a CSS font shorthand. Word lays text out with
   * whole-pixel glyph advances, so the wrap model sums the rounded advance of
   * every character instead of the browser's fractional, kerned width: that is
   * what makes a narrow cell break at the same word as Word.
   */
  private textAdvance(value: string, font: string): number {
    const key = `${font}\u0000${value}`;
    const cached = this.advanceCache.get(key);
    if (cached !== undefined) return cached;
    this.advanceContext ??= document.createElement('canvas').getContext('2d') ?? undefined;
    const context = this.advanceContext;
    let width = value.length * 7;
    if (context) {
      context.font = font;
      if (this.wordGlyphRounding) {
        width = Math.round(context.measureText(value).width);
      } else {
        width = context.measureText(value).width;
      }
    }
    if (this.advanceCache.size < 20000) this.advanceCache.set(key, width);
    return width;
  }

  private scheduleWordMeasure(delay = 80): void {
    if (this.measureScheduled) return;
    this.measureScheduled = true;
    setTimeout(() => {
      this.measureScheduled = false;
      try {
        this.measureWordHeights();
      } catch {
        // measurement is best-effort; pagination falls back to estimates
      }
    }, delay);
  }

  private measureWordHeights(): void {
    const active = document.activeElement as HTMLElement | null;
    if (active?.closest('.op-word-stage, .op-word-page')) return;
    const stage = this.hostRef.nativeElement.querySelector('.op-word-stage');
    if (!stage) return;
    let changed = false;
    const signature: string[] = [];
    // A paragraph split across pages is rendered as one element per page, so the
    // block is measured by summing its fragments and wrapping the model text.
    const paragraphElements = new Map<number, HTMLElement[]>();
    for (const element of stage.querySelectorAll<HTMLElement>('.op-word-p[data-paragraph]')) {
      if (element.closest('.op-word-table')) continue;
      const index = Number(element.getAttribute('data-paragraph'));
      if (!Number.isFinite(index)) continue;
      const list = paragraphElements.get(index) ?? [];
      list.push(element);
      paragraphElements.set(index, list);
    }
    for (const [index, elements] of paragraphElements) {
      const first = elements[0];
      const style = getComputedStyle(first);
      const marginTop = Number.parseFloat(style.marginTop || '0') || 0;
      const marginBottom = Number.parseFloat(style.marginBottom || '0') || 0;
      const contentHeight = elements.reduce((sum, element) => sum + element.getBoundingClientRect().height, 0);
      const height = contentHeight + marginTop + marginBottom;
      signature.push(`p${index}:${height.toFixed(1)}`);
      const scaledHeight = height * this.wordMetricScale;
      if (height > 0 && Math.abs((this.paragraphHeights.get(index) ?? 0) - scaledHeight) > 1) {
        this.paragraphHeights.set(index, scaledHeight);
        changed = true;
      }
      const block = this.word()?.blocks[index];
      const padLeft = Number.parseFloat(style.paddingLeft || '0') || 0;
      const padRight = Number.parseFloat(style.paddingRight || '0') || 0;
      const lineHeight = Number.parseFloat(style.lineHeight || '0') || contentHeight;
      if (block?.kind === 'paragraph' && contentHeight > 0) {
        const text = block.paragraph.runs.map((run) => run.text ?? '').join('');
        const lines = wrapTextLines(text, first.clientWidth - padLeft - padRight, (value) => this.textAdvance(value,
          `${style.fontStyle} ${style.fontWeight} ${style.fontSize} ${style.fontFamily}`));
        this.paragraphLines.set(index, {
          offsets: lines.map((line) => line.start),
          lineHeight,
          marginTop,
          marginBottom,
        });
        signature.push(`pl${index}:${lines.length}:${lineHeight.toFixed(1)}`);
      }
    }
    const tables = new Map<number, number[]>();
    const measuredTables = new Set<number>();
    for (const table of stage.querySelectorAll<HTMLTableElement>('table.op-word-table[data-block]:not([data-fragment="true"])')) {
      const index = Number(table.getAttribute('data-block'));
      if (!Number.isFinite(index)) continue;
      const rows = [...table.rows].map((row) => row.getBoundingClientRect().height);
      // Fragments after the first one start with the repeated w:tblHeader
      // rows, which are not part of the block's row list.
      const block = this.word()?.blocks[index];
      const headerRows = block?.kind === 'table' ? (block.headerRows ?? 0) : 0;
      const skip = measuredTables.has(index) ? Math.min(headerRows, rows.length) : 0;
      measuredTables.add(index);
      tables.set(index, [...(tables.get(index) ?? []), ...rows.slice(skip)]);
    }
    for (const [index, rows] of tables) {
      const scaledRows = rows.map((height) => height * this.wordTableScale);
      const current = this.tableRowHeights.get(index);
      if (!current || current.length !== scaledRows.length
        || scaledRows.some((height, rowIndex) => Math.abs((current[rowIndex] ?? 0) - height) > 1)) {
        this.tableRowHeights.set(index, scaledRows);
        changed = true;
      }
    }
    // Stored measurements, not rendered fragments, keep the settle signature stable
    // when a table is split and its fragments are excluded from measurement.
    for (const [index, rows] of this.tableRowHeights) {
      signature.push(`t${index}:${rows.map((height) => height.toFixed(1)).join(',')}`);
    }
    if (this.wordRowFlowEnabled) {
      const flowBuckets = new Map<number, CellContent[][]>();
      // Paragraph and cell elements carry the model coordinates of the row they
      // render, so a table that is already split across pages still provides the
      // font, width and line height of every cell it rendered.
      const paragraphElements = new Map<string, HTMLElement>();
      const cellElements = new Map<string, HTMLTableCellElement>();
      for (const td of stage.querySelectorAll<HTMLTableCellElement>('td[data-cell][data-cell-row][data-cell-block]')) {
        const key = `${td.getAttribute('data-cell-block')}:${td.getAttribute('data-cell-row')}:${td.getAttribute('data-cell')}`;
        if (!cellElements.has(key)) cellElements.set(key, td);
        for (const paragraph of td.querySelectorAll<HTMLElement>(':scope > p[data-cell-p]')) {
          const paragraphKey = `${key}:${paragraph.getAttribute('data-cell-p')}`;
          if (!paragraphElements.has(paragraphKey)) paragraphElements.set(paragraphKey, paragraph);
        }
      }
      const measuredFlowTables = new Set<number>();
      for (const table of stage.querySelectorAll<HTMLTableElement>('table.op-word-table[data-block]')) {
        const index = Number(table.getAttribute('data-block'));
        if (!Number.isFinite(index) || measuredFlowTables.has(index)) continue;
        const block = this.word()?.blocks[index];
        if (block?.kind !== 'table') continue;
        measuredFlowTables.add(index);
        const bucket: CellContent[][] = [];
        flowBuckets.set(index, bucket);
        const columnWidths = new Map<number, number>();
        const columnStyles = new Map<number, CSSStyleDeclaration>();
        const headerRows = block.headerRows ?? 0;
        block.rows.forEach((modelRow, rowIndex) => {
          const cells: CellContent[] = modelRow.map((paragraphs, cellIndex) => {
            const td = cellElements.get(`${index}:${rowIndex}:${cellIndex}`);
            // The rendered paragraph box is the exact text column the browser
            // wraps at, so take it from the DOM instead of recomputing it.
            const renderedParagraph = td?.querySelector<HTMLElement>(':scope > p');
            const columnWidth = columnWidths.get(cellIndex)
              ?? (renderedParagraph
                ? renderedParagraph.getBoundingClientRect().width
                : td
                  ? td.clientWidth
                  - (Number.parseFloat(getComputedStyle(td).paddingLeft || '0') || 0)
                  - (Number.parseFloat(getComputedStyle(td).paddingRight || '0') || 0)
                  : block.colWidthsPx?.[cellIndex] !== undefined
                    ? block.colWidthsPx[cellIndex] - 14.4
                    : Math.max(40, (table.clientWidth || 624) / Math.max(1, modelRow.length) - 14.4));
            columnWidths.set(cellIndex, columnWidth);
            const cellStyle = (paragraphIndex: number): CSSStyleDeclaration | undefined => {
              const element = paragraphElements.get(`${index}:${rowIndex}:${cellIndex}:${paragraphIndex}`);
              const style = element ? getComputedStyle(element) : columnStyles.get(cellIndex);
              if (style && !columnStyles.has(cellIndex)) columnStyles.set(cellIndex, style);
              return style;
            };
            const lineHeightOf = (paragraphIndex: number): number => {
              const paragraph = paragraphs[paragraphIndex];
              const style = cellStyle(paragraphIndex);
              const fontPx = paragraph.fontSizePt ? (paragraph.fontSizePt * 96) / 72 : 16;
              return style
                ? (Number.parseFloat(style.lineHeight || '0') || fontPx * 1.15 * (paragraph.lineSpacing ?? 1))
                : fontPx * 1.15 * (paragraph.lineSpacing ?? 1);
            };
            const build = buildCellLines(
              paragraphs,
              (value, paragraphIndex) => {
                const paragraph = paragraphs[paragraphIndex];
                const style = cellStyle(paragraphIndex);
                const fontPx = paragraph.fontSizePt ? (paragraph.fontSizePt * 96) / 72 : 16;
                const font = style
                  ? `${style.fontStyle} ${style.fontWeight} ${style.fontSize} ${style.fontFamily}`
                  : `normal 400 ${fontPx}px ${paragraph.fontFamily ?? 'Times New Roman'}`;
                return wrapTextLines(value, columnWidth, (candidate) => this.textAdvance(candidate, font));
              },
              lineHeightOf,
            );
            this.cellLines.set(`${index}:${rowIndex}:${cellIndex}:0`, {
              lineHeight: build.lines[0]?.height ?? 1,
              offsets: build.offsets,
              paragraphStarts: build.paragraphStarts,
            });
            const hints = this.wordBreakHintsEnabled
              ? (block.breakHints ?? []).filter((hint) => hint.row === rowIndex && hint.cell === cellIndex)
              : [];
            const breakLines = hints
              .map((hint) => build.offsets.findIndex((offset) => offset >= hint.offset))
              .filter((line, position, all) => line > 0 && line < build.lines.length && all.indexOf(line) === position);
            return {
              lines: build.lines,
              paddingTop: build.paddingTop,
              paddingBottom: 0,
              breakLines,
            };
          });
          const measuredRow = this.tableRowHeights.get(index)?.[rowIndex];
          const lineTotal = Math.max(...cells.map((cell) => cell.lines.reduce((sum, line) => sum + line.height, 0)));
          if (measuredRow && lineTotal > 0 && Math.abs(measuredRow - lineTotal) > 1) {
            // The browser row is the ground truth for the space this row takes
            // (paragraph spacing, borders); distribute the difference over lines.
            const scale = (measuredRow / lineTotal) * this.wordRowFlowScale;
            for (const cell of cells) {
              for (const line of cell.lines) line.height *= scale;
            }
          }
          bucket.push(cells);
          void headerRows;
        });
      }
      for (const [index, flowRows] of flowBuckets) {
        if (!flowRows.length) continue;
        const signatureText = flowRows.map((row) => row.map((cell) => cell.lines.length).join('.')).join('|');
        const previous = this.rowFlow.get(index);
        if (signatureText !== previous?.map((row) => row.map((cell) => cell.lines.length).join('.')).join('|')) {
          changed = true;
        }
        this.rowFlow.set(index, flowRows);
      }
      for (const [index, flowRows] of this.rowFlow) {
        signature.push(`r${index}:${flowRows.map((row) => row.map((cell) => cell.lines.length).join('.')).join('|')}`);
      }
    }
    if (changed) {
      this.wordHeightsTick.update((value) => value + 1);
    }
    this.measureInlineFloatSplits();
    const snapshot = signature.join('|');
    const stable = snapshot.length > 0 && snapshot === this.measureSignature;
    this.measureSignature = snapshot;
    if (stable) {
      this.measureAttempts = 0;
      if (!this.wordSettled()) this.wordSettled.set(true);
      this.refreshTocPagesAutomatically();
      this.scheduleRulerAlign();
      return;
    }
    this.measureAttempts += 1;
    this.wordMeasureAttempts.set(this.measureAttempts);
    if (this.wordSettled()) this.wordSettled.set(false);
    if (this.measureAttempts <= 20) {
      this.scheduleWordMeasure(this.measureAttempts < 3 ? 80 : 120);
    } else {
      this.wordSettled.set(true);
      this.refreshTocPagesAutomatically();
      this.scheduleRulerAlign();
    }
  }

  /** After pagination settles, rewrite TOC page numbers in place (no Update TOC click). */
  private refreshTocPagesAutomatically(): void {
    const word = this.word();
    if (!word) return;
    const entries = tocEntries(word);
    if (!entries.length) return;
    const pages = this.wordPages();
    const pageMap = new Map<number, number>();
    for (const entry of entries) {
      pageMap.set(entry.paragraphIndex, Math.max(1, pageOfBlock(pages, entry.paragraphIndex) + 1));
    }
    const key = entries.map((entry) => `${entry.paragraphIndex}:${pageMap.get(entry.paragraphIndex)}`).join(',');
    if (key === this.tocSyncKey) return;
    this.tocSyncKey = key;
    if (!syncTocPages(word, pageMap)) return;
    this.tocList.set(tocEntries(word));
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
  }

  private resetWordHeights(): void {
    this.paragraphHeights.clear();
    this.tableRowHeights.clear();
    this.cellLines.clear();
    this.rowFlow.clear();
    this.paragraphLines.clear();
    this.inlineSplitPasses = 0;
    this.inlineFloatSplits.set(new Map());
    this.measureSignature = '';
    this.measureAttempts = 0;
    this.wordMeasureAttempts.set(0);
    this.wordSettled.set(false);
    this.tocSyncKey = '';
  }

  /** Lifts dark heading colours on the dark page by luminance; light colours stay untouched. */
  private liftDarkHeadings(): void {
    const root = this.hostRef.nativeElement;
    const on = this.wordDark();
    const spans = root.querySelectorAll<HTMLElement>(
      '.op-word-stage .op-word-p[data-style*="Heading"] span, .op-word-stage .op-word-p[data-style*="heading"] span, '
      + '.op-word-stage .op-word-p[data-style*="Title"] span');
    for (const span of spans) {
      if (!on) {
        span.style.removeProperty('--op-dark-lift');
        continue;
      }
      const channels = getComputedStyle(span).color.match(/[\d.]+/g);
      if (!channels || channels.length < 3) continue;
      const [r, g, b] = channels.slice(0, 3).map((value) => {
        const c = Number(value) / 255;
        return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
      });
      const luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
      const lift = luminance >= 0.42 ? 1 : Math.min(1.7, 1 + (0.42 - luminance) * 1.6);
      span.style.setProperty('--op-dark-lift', lift.toFixed(2));
    }
  }

  /**
   * Panel open/close handles, keyed by the ids declared in `WORD_RIGHT_PANELS`.
   * Keeping them in one map is what lets `hasRightWordPanel`, `closeRightWordPanels`
   * and `urlDrawers` stay in sync when a panel is added or removed.
   */
  private readonly wordPanelHandles: ReadonlyMap<string, { isOpen: () => boolean; set: (open: boolean) => void }> = new Map([
    ['info', { isOpen: () => this.infoOpen(), set: (v) => this.infoOpen.set(v) }],
    ['comments', { isOpen: () => this.commentsOpen(), set: (v) => { this.commentsOpen.set(v); if (!v) this.commentComposeOpen.set(false); } }],
    ['revisions', { isOpen: () => this.revisionsOpen(), set: (v) => this.revisionsOpen.set(v) }],
    ['find', { isOpen: () => this.findOpen(), set: (v) => this.findOpen.set(v) }],
    ['insertTable', { isOpen: () => this.insertTableOpen(), set: (v) => this.insertTableOpen.set(v) }],
    ['format', { isOpen: () => this.formatOpen(), set: (v) => this.formatOpen.set(v) }],
    ['layout', { isOpen: () => this.layoutOpen(), set: (v) => this.layoutOpen.set(v) }],
    ['tableProps', { isOpen: () => this.tablePropsOpen(), set: (v) => this.tablePropsOpen.set(v) }],
    ['pageSetup', { isOpen: () => this.pageSetupOpen(), set: (v) => this.pageSetupOpen.set(v) }],
    ['headerFooter', { isOpen: () => this.headerFooterOpen(), set: (v) => this.headerFooterOpen.set(v) }],
    ['notes', { isOpen: () => this.notesPanelOpen(), set: (v) => this.notesPanelOpen.set(v) }],
    ['citations', { isOpen: () => this.citationsOpen(), set: (v) => this.citationsOpen.set(v) }],
    ['toc', { isOpen: () => this.tocOpen(), set: (v) => this.tocOpen.set(v) }],
    ['mailMerge', { isOpen: () => this.mailMergeOpen(), set: (v) => this.mailMergeOpen.set(v) }],
    ['access', { isOpen: () => this.accessOpen(), set: (v) => this.accessOpen.set(v) }],
    ['link', { isOpen: () => this.linkOpen(), set: (v) => this.linkOpen.set(v) }],
    ['symbol', { isOpen: () => this.symbolOpen(), set: (v) => this.symbolOpen.set(v) }],
    ['video', { isOpen: () => this.videoOpen(), set: (v) => this.videoOpen.set(v) }],
    ['spell', { isOpen: () => this.spellOpen(), set: (v) => this.spellOpen.set(v) }],
    ['clipboardPane', { isOpen: () => this.clipboardPaneOpen(), set: (v) => this.clipboardPaneOpen.set(v) }],
    ['stylesPane', { isOpen: () => this.stylesPaneOpen(), set: (v) => this.stylesPaneOpen.set(v) }],
    ['cover', { isOpen: () => this.coverOpen(), set: (v) => this.coverOpen.set(v) }],
    ['textBox', { isOpen: () => this.textBoxOpen(), set: (v) => this.textBoxOpen.set(v) }],
    ['watermark', { isOpen: () => this.watermarkOpen(), set: (v) => this.watermarkOpen.set(v) }],
    ['caption', { isOpen: () => this.captionOpen(), set: (v) => this.captionOpen.set(v) }],
    ['shapes', { isOpen: () => this.shapesOpen(), set: (v) => this.shapesOpen.set(v) }],
    ['icons', { isOpen: () => this.iconsOpen(), set: (v) => this.iconsOpen.set(v) }],
    ['wordChart', { isOpen: () => this.wordChartOpen(), set: (v) => this.wordChartOpen.set(v) }],
    ['themes', { isOpen: () => this.themesOpen(), set: (v) => this.themesOpen.set(v) }],
    ['styleSets', { isOpen: () => this.styleSetsOpen(), set: (v) => this.styleSetsOpen.set(v) }],
    ['thesaurus', { isOpen: () => this.thesaurusOpen(), set: (v) => this.thesaurusOpen.set(v) }],
    ['index', { isOpen: () => this.indexOpen(), set: (v) => this.indexOpen.set(v) }],
    ['arrange', { isOpen: () => this.arrangePanel() !== null, set: (v) => this.arrangePanel.set(v ? (this.arrangePanel() ?? 'position') : null) }],
    ['altText', { isOpen: () => this.altTextOpen(), set: (v) => this.altTextOpen.set(v) }],
    ['objectSize', { isOpen: () => this.objectSizeOpen(), set: (v) => this.objectSizeOpen.set(v) }],
    ['shapeFill', { isOpen: () => this.shapeFillOpen(), set: (v) => this.shapeFillOpen.set(v) }],
    ['shapeOutline', { isOpen: () => this.shapeOutlineOpen(), set: (v) => this.shapeOutlineOpen.set(v) }],
    ['formatPicture', { isOpen: () => this.formatPictureOpen(), set: (v) => this.formatPictureOpen.set(v) }],
    ['settings', { isOpen: () => this.settingsOpen(), set: (v) => this.settingsOpen.set(v) }],
    ['versionHistory', { isOpen: () => this.versionHistoryOpen(), set: (v) => this.versionHistoryOpen.set(v) }],
    ['wordSmartArt', { isOpen: () => this.wordSmartArtOpen(), set: (v) => this.wordSmartArtOpen.set(v) }],
    ['paragraphOptions', { isOpen: () => this.paragraphOptionsOpen(), set: (v) => this.paragraphOptionsOpen.set(v) }],
    ['emoji', { isOpen: () => this.emojiOpen(), set: (v) => this.emojiOpen.set(v) }],
    ['help', { isOpen: () => this.helpOpen(), set: (v) => this.helpOpen.set(v) }],
    ['wordCount', { isOpen: () => this.wordCountOpen(), set: (v) => this.wordCountOpen.set(v) }],
    ['splitCells', { isOpen: () => this.splitCellsOpen(), set: (v) => this.splitCellsOpen.set(v) }],
    ['erp', { isOpen: () => this.erpOpen(), set: (v) => { if (v) { if (!this.erpOpen()) void this.openErpPanel(); } else this.erpOpen.set(false); } }],
    ['share', { isOpen: () => this.shareOpen(), set: (v) => this.shareOpen.set(v) }],
    ['equation', { isOpen: () => this.equationOpen(), set: (v) => this.equationOpen.set(v) }],
    ['ink', { isOpen: () => this.inkOpen(), set: (v) => this.inkOpen.set(v) }],
    ['drafts', { isOpen: () => this.draftRecoveryOpen(), set: (v) => this.draftRecoveryOpen.set(v) }],
  ]);

  private readonly excelPanelHandles: ReadonlyMap<string, { isOpen: () => boolean; set: (open: boolean) => void }> = new Map([
    ['excelFormat', { isOpen: () => this.excelFormatOpen(), set: (v) => this.excelFormatOpen.set(v) }],
    ['excelData', { isOpen: () => this.excelDataOpen(), set: (v) => this.excelDataOpen.set(v) }],
    ['chart', { isOpen: () => this.chartOpen(), set: (v) => this.chartOpen.set(v) }],
    ['pivot', { isOpen: () => this.pivotOpen(), set: (v) => this.pivotOpen.set(v) }],
    ['table', { isOpen: () => this.tableOpen(), set: (v) => this.tableOpen.set(v) }],
    ['cf', { isOpen: () => this.cfOpen(), set: (v) => this.cfOpen.set(v) }],
    ['dv', { isOpen: () => this.dvOpen(), set: (v) => this.dvOpen.set(v) }],
    ['excelComments', { isOpen: () => this.excelCommentsOpen(), set: (v) => this.excelCommentsOpen.set(v) }],
    ['excelStats', { isOpen: () => this.excelStatsOpen(), set: (v) => this.excelStatsOpen.set(v) }],
    ['excelReview', { isOpen: () => this.excelReviewPanel() !== null, set: (v) => { if (!v) this.excelReviewPanel.set(null); } }],
    ['excelProtect', { isOpen: () => this.excelProtectPanelOpen(), set: (v) => this.excelProtectPanelOpen.set(v) }],
    ['excelNav', { isOpen: () => this.excelNavPaneOpen(), set: (v) => this.excelNavPaneOpen.set(v) }],
    ['excelImmersive', { isOpen: () => this.excelImmersiveOpen(), set: (v) => this.excelImmersiveOpen.set(v) }],
    ['evalFormula', { isOpen: () => this.evalFormulaOpen(), set: (v) => this.evalFormulaOpen.set(v) }],
    ['watchWindow', { isOpen: () => this.watchWindowOpen(), set: (v) => this.watchWindowOpen.set(v) }],
  ]);

  private urlDrawers(): Array<{ name: string; isOpen: () => boolean; set: (value: boolean) => void }> {
    const wordDrawers = WORD_RIGHT_PANELS.filter((panel) => panel.url).map((panel) => {
      const handle = this.wordPanelHandles.get(panel.id);
      return {
        name: panel.id,
        isOpen: () => handle?.isOpen() ?? false,
        set: (value: boolean) => handle?.set(value),
      };
    });
    const excelDrawers = [...this.excelPanelHandles.entries()].map(([name, handle]) => ({
      name,
      isOpen: handle.isOpen,
      set: handle.set,
    }));
    return [...wordDrawers, ...excelDrawers];
  }

  /** Applies URL query params to the UI (F5 hydration and Back/Forward). */
  private applyUrlState(params: URLSearchParams): void {
    const app = this.app();
    if (app) {
      const tab = params.get('tab') as RibbonTab | null;
      const allowed = APP_TABS[app] ?? ALL_RIBBON_TABS;
      this.activeTab.set(tab && allowed.includes(tab) ? tab : 'home');
    }
    if (app === 'excel' && params.has('sheet')) {
      const sheets = this.excel()?.sheets ?? [];
      const rawSheet = Number(params.get('sheet'));
      if (Number.isFinite(rawSheet) && sheets.length) {
        const clamped = Math.max(0, Math.min(sheets.length - 1, Math.round(rawSheet) - 1));
        this.selectedSheet.set(clamped);
      }
    }
    const mode = params.get('mode');
    this.readingView.set(mode === 'view' || params.get('view') === '1');
    if (params.has('nav')) this.navPaneOpen.set(params.get('nav') !== '0');
    const navTab = params.get('navTab');
    if (navTab && (URL_NAV_TABS as readonly string[]).includes(navTab)) {
      this.navTab.set(navTab as 'headings' | 'find' | 'replace' | 'pages' | 'results');
    }
    if (params.has('find')) this.findQuery.set(params.get('find') ?? '');
    if (params.has('zoom')) {
      const zoom = Number(params.get('zoom'));
      if (Number.isFinite(zoom)) this.zoom.set(Math.min(200, Math.max(50, zoom)));
    }
    if (app === 'pdf' && params.has('page')) {
      const page = Number(params.get('page'));
      if (Number.isFinite(page)) this.pdfPage.set(Math.max(1, Math.round(page)));
    }
    if (app === 'pdf' && params.has('rot')) {
      const rotation = Number(params.get('rot'));
      if (Number.isFinite(rotation)) this.pdfRotation.set(((Math.round(rotation / 90) * 90) % 360 + 360) % 360);
    }
    if (app === 'ppt' && params.has('slide')) {
      const rawSlide = Number(params.get('slide'));
      const slides = this.ppt()?.slides ?? [];
      if (Number.isFinite(rawSlide) && slides.length) {
        this.selectedSlide.set(Math.max(0, Math.min(slides.length - 1, Math.round(rawSlide) - 1)));
      }
    }
    if (app === 'ppt' && params.has('pptView')) {
      const pv = params.get('pptView');
      if (pv === 'normal' || pv === 'sorter' || pv === 'master') this.pptViewMode.set(pv);
    }
    if (app === 'ppt' && params.has('notes')) {
      this.pptNotesOpen.set(params.get('notes') === '1');
      this.pptNotesDraft.set(this.currentSlide()?.notes ?? '');
    }
    if (app === 'ppt' && params.has('pane')) {
      const pw = Number(params.get('pane'));
      if (Number.isFinite(pw)) this.pptPaneWidth.set(pw <= 0 ? 0 : Math.min(400, Math.max(160, Math.round(pw))));
    }
    if (app === 'ppt' && params.has('pptPanel')) {
      const pp = params.get('pptPanel') as PptPanelId;
      const allowedPanels: PptPanelId[] = ['none', 'layouts', 'insert', 'design', 'effects', 'selection', 'find', 'comments', 'review', 'customShow', 'headerFooter', 'cameo'];
      if (allowedPanels.includes(pp)) this.pptPanel.set(pp);
    }
    if (params.has('ruler')) this.rulerOpen.set(params.get('ruler') !== '0');
    if (params.has('gridlines')) this.excelShowGridLines.set(params.get('gridlines') !== '0');
    if (params.has('headings')) this.excelShowHeadings.set(params.get('headings') !== '0');
    if (params.has('formulabar')) this.excelShowFormulaBar.set(params.get('formulabar') !== '0');
    const xlView = params.get('view');
    if (xlView === 'normal' || xlView === 'pageLayout' || xlView === 'pageBreakPreview') {
      this.excelViewMode.set(xlView);
    }
    if (app === 'excel' && params.has('sheetView')) {
      const sheetView = params.get('sheetView') ?? '';
      if (sheetView && this.excelNamedViews().some((view) => view.name === sheetView)) this.switchExcelNamedView(sheetView);
    }
    if (params.has('dark')) {
      this.wordDark.set(params.get('dark') !== '0');
      if (!this.hostThemeProvided()) this.wordChromeDark.set(this.wordDark());
    } else if (params.has('bg')) {
      this.wordDark.set(params.get('bg') !== '0');
      if (!this.hostThemeProvided()) this.wordChromeDark.set(this.wordDark());
    }
    const ribbon = params.get('ribbon');
    if (ribbon === 'single' || ribbon === 'tabs' || ribbon === 'classic') this.ribbonMode.set(ribbon);
    else if (app === 'excel' && !this.userPinnedRibbonMode) this.ribbonMode.set('classic');
    if (params.has('erpSearch')) this.erpSearch.set(params.get('erpSearch') ?? '');
    if (params.has('erpType')) this.erpTypeFilter.set(params.get('erpType') ?? 'all');
    const erpSort = params.get('erpSort');
    if (erpSort === 'title' || erpSort === 'doc_type' || erpSort === 'current_version' || erpSort === 'updated_at') {
      this.erpSortKey.set(erpSort);
    }
    const erpDir = params.get('erpDir');
    if (erpDir === 'asc' || erpDir === 'desc') this.erpSortDir.set(erpDir);
    if (params.has('erpPage')) {
      const p = Number(params.get('erpPage'));
      if (Number.isFinite(p) && p >= 1) this.erpPage.set(p);
    }
    if (params.has('erpSize')) {
      const s = Number(params.get('erpSize'));
      if (s === 10 || s === 25 || s === 50) this.erpPageSize.set(s);
    }
    const drawer = params.get('drawer');
    for (const entry of this.urlDrawers()) entry.set(entry.name === drawer);
    const mergeStep = Number(params.get('mergeStep'));
    if (Number.isFinite(mergeStep) && mergeStep >= 1 && mergeStep <= 4) {
      this.mergeStep.set(mergeStep as 1 | 2 | 3 | 4);
    }
  }

  /** Writes the route-driven UI state back to the URL without adding history entries. */
  private syncUrlState(): void {
    try {
      const url = new URL(location.href);
      const set = (name: string, value: string | null): void => {
        if (value === null) url.searchParams.delete(name);
        else url.searchParams.set(name, value);
      };
      const defaultRibbon: RibbonMode = this.app() === 'excel' ? 'classic' : 'single';
      set('tab', this.activeTab() === 'home' ? null : this.activeTab());
      set('sheet', this.app() === 'excel' && this.selectedSheet() > 0 ? String(this.selectedSheet() + 1) : null);
      set('mode', this.readingView() ? 'view' : null);
      set('nav', this.navPaneOpen() ? '1' : null);
      set('navTab', this.navPaneOpen() && this.navTab() !== 'headings' ? this.navTab() : null);
      set('find', this.findQuery() || null);
      set('zoom', this.zoom() === 100 ? null : String(this.zoom()));
      set('page', this.app() === 'pdf' && this.pdfPage() > 1 ? String(this.pdfPage()) : null);
      set('rot', this.app() === 'pdf' && this.pdfRotation() ? String(this.pdfRotation()) : null);
      set('slide', this.app() === 'ppt' && this.selectedSlide() > 0 ? String(this.selectedSlide() + 1) : null);
      set('pptView', this.app() === 'ppt' && this.pptViewMode() !== 'normal' ? this.pptViewMode() : null);
      set('notes', this.app() === 'ppt' && this.pptNotesOpen() ? '1' : null);
      set('pane', this.app() === 'ppt' && this.pptPaneWidth() !== 256 ? String(this.pptPaneWidth()) : null);
      set('pptPanel', this.app() === 'ppt' && this.pptPanel() !== 'none' ? this.pptPanel() : null);
      set('ruler', this.rulerOpen() ? null : '0');
      set('gridlines', this.app() === 'excel' && !this.excelShowGridLines() ? '0' : null);
      set('headings', this.app() === 'excel' && !this.excelShowHeadings() ? '0' : null);
      set('formulabar', this.app() === 'excel' && !this.excelShowFormulaBar() ? '0' : null);
      set('view', this.app() === 'excel' && this.excelViewMode() !== 'normal' ? this.excelViewMode() : null);
      set('sheetView', this.app() === 'excel' ? this.excelActiveSheetView() : null);
      set('dark', this.wordDark() ? '1' : null);
      set('ribbon', this.ribbonMode() === defaultRibbon ? null : this.ribbonMode());
      const activeDrawer = this.urlDrawers().find((entry) => entry.isOpen())?.name ?? null;
      set('drawer', activeDrawer);
      set('mergeStep', activeDrawer === 'mailMerge' && this.mergeStep() !== 1 ? String(this.mergeStep()) : null);
      set('erpSearch', activeDrawer === 'erp' && this.erpSearch() ? this.erpSearch() : null);
      set('erpType', activeDrawer === 'erp' && this.erpTypeFilter() !== 'all' ? this.erpTypeFilter() : null);
      set('erpSort', activeDrawer === 'erp' && this.erpSortKey() !== 'updated_at' ? this.erpSortKey() : null);
      set('erpDir', activeDrawer === 'erp' && this.erpSortDir() !== 'desc' ? this.erpSortDir() : null);
      set('erpPage', activeDrawer === 'erp' && this.erpPage() > 1 ? String(this.erpPage()) : null);
      set('erpSize', activeDrawer === 'erp' && this.erpPageSize() !== 10 ? String(this.erpPageSize()) : null);
      if (url.href !== location.href) history.replaceState(history.state, '', url.toString());
    } catch {
      // URL sync is best-effort (sandboxed embeds may block history)
    }
  }

  @ViewChild('fileInput') private fileInput?: ElementRef<HTMLInputElement>;
  @ViewChild('pdfCanvas') private pdfCanvasRef?: ElementRef<HTMLCanvasElement>;
  @ViewChild('wordImageInput') private wordImageInput?: ElementRef<HTMLInputElement>;
  @ViewChild('mergeFileInput') private mergeFileInput?: ElementRef<HTMLInputElement>;
  @ViewChild(ExcelGridComponent) private excelGrid?: ExcelGridComponent;

  private pdfObjectUrl: string | null = null;

  readonly doc = signal<OfficeDocument | null>(null);
  readonly app = computed(() => this.doc()?.app ?? null);
  readonly busy = signal(false);
  readonly saving = signal(false);
  readonly dirty = signal(false);
  readonly error = signal<string | null>(null);
  readonly fileMenuOpen = signal(false);
  readonly fileSubmenu = signal<'new' | 'open' | 'copy' | 'export' | null>(null);
  readonly backstageTab = signal<'home' | 'new' | 'open' | 'info'>('home');
  readonly renamingTitle = signal(false);
  readonly titleDraft = signal('');
  readonly infoOpen = signal(false);
  readonly activeTab = signal<RibbonTab>(tabFromUrl());
  readonly ribbonMode = signal<RibbonMode>('single');
  readonly activePopover = signal<{ kind: WordPopoverKind; x: number; y: number; positioned?: boolean } | null>(null);
  readonly fileMenuPos = signal<{ x: number; y: number; flipFlyout?: boolean }>({ x: 10, y: 79 });
  /** Last caret-menu trigger rect: anchors popovers re-dispatched from the ribbon overflow. */
  readonly ribbonMenuAnchor = signal<{ x: number; y: number; width: number; height: number } | null>(null);
  readonly tableGridHover = signal<{ rows: number; cols: number }>({ rows: 0, cols: 0 });
  readonly tableGridRows = [1, 2, 3, 4, 5, 6, 7, 8];
  readonly tableGridCols = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10];
  readonly commentComposeOpen = signal(false);
  readonly wordChromeDark = signal(false);
  readonly warningsDismissed = signal(false);
  readonly fontSearchQuery = signal('');
  readonly linkToast = signal<string | null>(null);
  readonly helpOpen = signal(false);
  readonly commandSearchOpen = signal(false);
  readonly commandSearchQuery = signal('');
  readonly commandSearchIndex = signal(0);
  @ViewChild('commandSearchInput') private commandSearchInput?: ElementRef<HTMLInputElement>;
  readonly wordCountOpen = signal(false);
  readonly wordFullscreen = signal(false);
  readonly coverOpen = signal(false);
  readonly coverTitle = signal('');
  readonly coverSubtitle = signal('');
  readonly textBoxOpen = signal(false);
  readonly textBoxDraft = signal('');
  readonly captionOpen = signal(false);
  readonly captionLabel = signal<'figure' | 'table'>('figure');
  readonly captionText = signal('');
  readonly watermarkOpen = signal(false);
  readonly watermarkDraft = signal('DRAFT');
  readonly newWindowHint = signal<string | null>(null);
  readonly showMarks = signal(false);
  readonly shapesOpen = signal(false);
  readonly wordSmartArtOpen = signal(false);
  readonly wordSmartArtDraft = signal('');
  readonly iconsOpen = signal(false);
  readonly wordChartOpen = signal(false);
  readonly wordChartData = signal('Doanh thu:120, Chi phí:80, Lợi nhuận:40');
  readonly wordChartType = signal<'bar' | 'line' | 'pie'>('bar');
  readonly themesOpen = signal(false);
  readonly styleSetsOpen = signal(false);
  readonly thesaurusOpen = signal(false);
  readonly thesaurusQuery = signal('');
  readonly wordThemes = WORD_THEMES;
  readonly wordStyleSets = WORD_STYLE_SETS;
  readonly wordShapes = [
    { id: 'rect', labelKey: 'office.rb.shape.rect' },
    { id: 'roundRect', labelKey: 'office.rb.shape.roundRect' },
    { id: 'ellipse', labelKey: 'office.rb.shape.ellipse' },
    { id: 'line', labelKey: 'office.rb.shape.line' },
  ] as const;
  readonly wordIcons = [
    { id: 'check', labelKey: 'office.rb.icon.check', svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#1F4E79" stroke-width="2"><path d="M4 12l5 5L20 6"/></svg>' },
    { id: 'star', labelKey: 'office.rb.icon.star', svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#B8860B" stroke-width="2"><path d="M12 3l2.5 5.5L20 9l-4 4 1 6-5-2.7L7 19l1-6-4-4 5.5-.5z"/></svg>' },
    { id: 'heart', labelKey: 'office.rb.icon.heart', svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#C00000" stroke-width="2"><path d="M12 21s-7-4.5-9-9a5 5 0 019-3 5 5 0 019 3c-2 4.5-9 9-9 9z"/></svg>' },
    { id: 'flag', labelKey: 'office.rb.icon.flag', svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#2E7D32" stroke-width="2"><path d="M5 21V4h9l-1 3h6l-1 4h-5l1 3H5"/></svg>' },
    { id: 'clock', labelKey: 'office.rb.icon.clock', svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#6A1B9A" stroke-width="2"><circle cx="12" cy="12" r="8"/><path d="M12 7v5l3 2"/></svg>' },
    { id: 'mail', labelKey: 'office.rb.icon.mail', svg: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#0F6CBD" stroke-width="2"><rect x="3" y="6" width="18" height="12"/><path d="M3 7l9 6 9-6"/></svg>' },
  ];
  readonly thesaurusResults = computed(() => {
    const query = this.thesaurusQuery().trim();
    return query ? synonymsFor(query) : [];
  });
  readonly wordProtected = computed(() => Boolean(this.word()?.protected));
  readonly wordReadOnlyLegacy = computed(() => Boolean(this.word()?.readOnlyLegacy));
  /** Only real compatibility/security warnings justify the yellow banner. */
  readonly compatibilityWarnings = computed(() =>
    (this.doc()?.warnings ?? []).filter((code) =>
      /^OFFICE_(LEGACY|DOC_|TEMPLATE_|MACRO_|OLE2_|PARTIAL_RECOVERY|VECTOR_IMAGE_UNSUPPORTED)/.test(code)));
  readonly wordLocked = computed(() => this.readingView() || this.wordProtected() || this.wordReadOnlyLegacy());
  readonly legacyToast = signal<string | null>(null);
  private legacyToastTimer: ReturnType<typeof setTimeout> | null = null;

  flashLegacyToast(code: string): void {
    this.legacyToast.set(code);
    if (this.legacyToastTimer) clearTimeout(this.legacyToastTimer);
    this.legacyToastTimer = setTimeout(() => this.legacyToast.set(null), 4500);
  }

  errorMessageKey(code: string): string {
    const known = new Set([
      'OFFICE_UNSUPPORTED_EXTENSION', 'OFFICE_ENCRYPTED_FILE_UNSUPPORTED', 'OFFICE_MACRO_FILE_UNSUPPORTED',
      'OFFICE_CORRUPT_ARCHIVE', 'OFFICE_ZIP_SLIP', 'OFFICE_ZIP_UNSAFE_PATH', 'OFFICE_ZIP_UNSUPPORTED',
      'OFFICE_ZIP_TOO_LARGE', 'OFFICE_XML_UNSAFE', 'OFFICE_MAGIC_MISMATCH', 'OFFICE_INVALID_MAGIC_BYTES',
      'OFFICE_FILE_TOO_LARGE', 'OFFICE_OLE2_CORRUPT', 'OFFICE_OLE2_TOO_LARGE', 'OFFICE_DOC_CORRUPT',
      'OFFICE_RTF_CORRUPT', 'OFFICE_ODT_CORRUPT', 'OFFICE_WORD_XML_CORRUPT', 'OFFICE_PDF_EXPORT_FAILED',
      'OFFICE_OPEN_FAILED', 'OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE', 'OFFICE_PDF_PASSWORD_REQUIRED',
      'OFFICE_PDF_INVALID_PASSWORD', 'OFFICE_PDF_ENGINE_UNAVAILABLE', 'OFFICE_PDF_RENDER_CANCELLED',
      'OFFICE_PDF_DECRYPT_FAILED',
    ]);
    return known.has(code) ? `office.error.${code}` : 'office.error.openFailed';
  }

  warningMessageKey(code: string): string {
    const known = new Set([
      'OFFICE_LEGACY_FORMAT_READONLY', 'OFFICE_TEMPLATE_OPENED_AS_DOCX', 'OFFICE_DOC_TABLE_HEURISTIC',
      'OFFICE_OLE2_DUPLICATE_ENTRY', 'DUPLICATE_ENTRY', 'OFFICE_VECTOR_IMAGE_UNSUPPORTED',
      'OFFICE_LEGACY_EXPORT_AS_OOXML', 'OFFICE_DOC_PARTIAL_RECOVERY',
    ]);
    return known.has(code) ? `office.warning.${code}` : 'office.warning.generic';
  }

  wordPageColumns(page: WordPageModel): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    return Math.max(1, section?.columns ?? 1);
  }

  wordPageColumnGapPx(page: WordPageModel): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    return Math.max(8, Math.round((section?.columnSpace ?? 720) / 15));
  }

  mathMlHtml(mathMl: string): SafeHtml {
    return this.sanitizer.bypassSecurityTrustHtml(mathMl);
  }

  noteTooltip(ref: { kind: 'footnote' | 'endnote'; id: number }): string {
    const notes = this.wordNotes();
    const list = ref.kind === 'endnote' ? (notes?.endnotes ?? []) : (notes?.footnotes ?? []);
    return list.find((note) => note.id === ref.id)?.text ?? '';
  }

  footnotesForPage(page: WordPageModel): WordNote[] {
    this.notesTick();
    const allFootnotes = this.wordNotes()?.footnotes ?? [];
    if (!allFootnotes.length) return [];
    const seenIds = new Set<number>();
    const onPage: WordNote[] = [];
    const addById = (id: number): void => {
      if (seenIds.has(id)) return;
      const found = allFootnotes.find((note) => note.id === id);
      if (found) {
        seenIds.add(id);
        onPage.push(found);
      }
    };
    const scanRuns = (runs: WordRun[]): void => {
      for (const run of runs) {
        if (run.noteRef?.kind === 'footnote') addById(run.noteRef.id);
      }
    };
    const blockIndicesOnPage = new Set<number>();
    for (const item of page.items) {
      blockIndicesOnPage.add(item.blockIndex);
      if (item.block.kind === 'paragraph') {
        scanRuns(item.block.paragraph.runs);
      } else {
        const rows = item.block.rows.slice(item.rowStart ?? 0, item.rowEnd ?? item.block.rows.length);
        for (const row of rows) {
          for (const cell of row) {
            for (const p of cell) scanRuns(p.runs);
          }
        }
      }
    }
    for (const note of allFootnotes) {
      if (blockIndicesOnPage.has(note.refParagraph)) addById(note.id);
    }
    if (page.index === this.wordPages().length - 1) {
      const assignedElsewhere = new Set<number>();
      for (const other of this.wordPages()) {
        if (other.index === page.index) continue;
        for (const item of other.items) {
          if (item.block.kind === 'paragraph') {
            for (const run of item.block.paragraph.runs) {
              if (run.noteRef?.kind === 'footnote') assignedElsewhere.add(run.noteRef.id);
            }
          } else {
            const rows = item.block.rows.slice(item.rowStart ?? 0, item.rowEnd ?? item.block.rows.length);
            for (const row of rows) {
              for (const cell of row) {
                for (const p of cell) {
                  for (const run of p.runs) {
                    if (run.noteRef?.kind === 'footnote') assignedElsewhere.add(run.noteRef.id);
                  }
                }
              }
            }
          }
          for (const note of allFootnotes) {
            if (note.refParagraph === item.blockIndex) assignedElsewhere.add(note.id);
          }
        }
      }
      for (const note of allFootnotes) {
        if (!assignedElsewhere.has(note.id)) addById(note.id);
      }
    }
    return onPage;
  }

  /** Header/footer for the section that owns a rendered page. */
  headerForPage(page: WordPageModel, pages?: WordPageModel[]): HeaderFooterRef | null {
    return this.inheritedHeaderFooter(page, 'header', pages);
  }

  footerForPage(page: WordPageModel, pages?: WordPageModel[]): HeaderFooterRef | null {
    return this.inheritedHeaderFooter(page, 'footer', pages);
  }

  private isFirstPageOfSection(page: WordPageModel, pages?: WordPageModel[]): boolean {
    if (page.index === 0) return true;
    const prev = (pages ?? this.wordPages())[page.index - 1];
    return !prev || (prev.sectionIndex ?? 0) !== (page.sectionIndex ?? 0);
  }

  /**
   * Word links a section to the previous one when it declares no header/footer
   * of its own: honors section.titlePg ('first') and word.evenAndOddHeaders ('even').
   */
  private inheritedHeaderFooter(
    page: WordPageModel,
    kind: 'header' | 'footer',
    pages?: WordPageModel[],
  ): HeaderFooterRef | null {
    const sections = this.word()?.sections ?? [];
    if (!sections.length) return null;
    const startIdx = Math.min(page.sectionIndex ?? 0, sections.length - 1);
    const currentSection = sections[startIdx];
    const isFirst = Boolean(currentSection?.titlePg) && this.isFirstPageOfSection(page, pages);
    const isEven = Boolean(this.word()?.evenAndOddHeaders) && !isFirst && ((page.index + 1) % 2 === 0);
    const pickType = (targetType: 'first' | 'even' | 'default'): HeaderFooterRef | null => {
      for (let index = startIdx; index >= 0; index--) {
        const list = kind === 'header' ? sections[index].headers : sections[index].footers;
        const found = list.find((entry) => entry.type === targetType);
        if (found) return found;
        // A section that declares another header type unlinks the missing ones
        // (page 546 of the proposal has no letterhead), but Word still falls
        // back to the previous first-page header when a first page has none.
        if (list.length && targetType !== 'first') return null;
      }
      return null;
    };
    if (isFirst) return pickType('first');
    if (isEven) return pickType('even') ?? pickType('default');
    return pickType('default');
  }

  isSuppressedTitlePg(page: WordPageModel, kind: 'header' | 'footer'): boolean {
    const sections = this.word()?.sections ?? [];
    const startIdx = Math.min(page.sectionIndex ?? 0, sections.length - 1);
    const currentSection = sections[startIdx];
    if (!currentSection?.titlePg || !this.isFirstPageOfSection(page)) return false;
    return this.inheritedHeaderFooter(page, kind) === null;
  }
  readonly zoom = signal(100);
  readonly selectedSheet = signal(0);
  readonly selectedSlide = signal(0);
  readonly selectedCell = signal('A1');
  readonly pdfUrl = signal<SafeResourceUrl | null>(null);
  readonly pdfPage = signal(1);
  readonly pdfRotation = signal(0);
  readonly annotationTool = signal<'select' | PdfAnnotationType | 'eraser'>('select');
  readonly annotationColor = signal('#ffd54f');
  readonly annotations = signal<PdfAnnotation[]>([]);
  readonly pageAnnotations = computed(() => annotationsForPage(this.annotations(), this.pdfPage()));
  readonly pendingNote = signal<{ x: number; y: number } | null>(null);
  readonly noteDraft = signal('');
  readonly annotationPreview = signal<PdfAnnotation | null>(null);
  readonly pdfSearchOpen = signal(false);
  readonly pdfSearchQuery = signal('');
  readonly pdfSearchHits = signal<PdfSearchHit[]>([]);
  readonly pdfSearchIndex = signal(0);
  readonly pdfSearchPosition = computed(() => pdfSearchSummary(this.pdfSearchHits(), this.pdfSearchIndex()));
  readonly pdfTextPages = signal<PdfTextPage[]>([]);
  readonly pdfPageSegments = computed(() => {
    const text = this.pdfPageText(this.pdfPage());
    if (!text) return [];
    const query = this.pdfSearchQuery().trim();
    if (!query) return [{ text, match: false }];
    const segments: Array<{ text: string; match: boolean }> = [];
    const lower = text.toLowerCase();
    const needle = query.toLowerCase();
    let from = 0;
    while (from < text.length) {
      const at = lower.indexOf(needle, from);
      if (at < 0) break;
      if (at > from) segments.push({ text: text.slice(from, at), match: false });
      segments.push({ text: text.slice(at, at + needle.length), match: true });
      from = at + needle.length;
    }
    if (from < text.length) segments.push({ text: text.slice(from), match: false });
    return segments;
  });
  private annotationKey: string | null = null;
  private annotationStart: { x: number; y: number } | null = null;
  private annotationPoints: Array<{ x: number; y: number }> = [];
  private pdfBaseUrl: string | null = null;
  readonly pdfPageUrl = signal<SafeResourceUrl | null>(null);
  readonly pdfAspect = computed(() => {
    const info = this.pdfInfo();
    return info && info.height ? info.width / info.height : 612 / 792;
  });
  readonly pdfEngine = signal<PdfEngine | null>(null);
  readonly pdfEngineKind = signal<PdfEngineKind | null>(null);
  readonly pdfCapabilities = signal<PdfEngineCapabilities | null>(null);
  readonly pdfPasswordRequired = signal(false);
  readonly pdfPasswordError = signal<string | null>(null);
  readonly pdfPasswordBusy = signal(false);
  /** Upload progress of the one-shot server decrypt fallback. */
  readonly pdfDecryptProgress = signal<{ loaded: number; total: number | null } | null>(null);
  readonly pdfDecryptPercent = computed(() => {
    const progress = this.pdfDecryptProgress();
    if (!progress?.total) return null;
    return Math.min(100, Math.round((progress.loaded / progress.total) * 100));
  });
  readonly pdfRuns = signal<PdfTextRun[]>([]);
  readonly pdfRendering = signal(false);
  readonly pdfRenderError = signal<string | null>(null);
  readonly pdfThumbImages = signal<Record<number, string>>({});
  readonly pdfHasTextLayer = signal(true);
  readonly pdfIndexing = signal(false);
  readonly pdfIndexProgress = signal<{ done: number; total: number } | null>(null);
  readonly docLoadProgress = signal<{ loaded: number; total: number | null } | null>(null);
  readonly docLoadPercent = computed(() => {
    const progress = this.docLoadProgress();
    if (!progress?.total) return null;
    return Math.min(100, Math.round((progress.loaded / progress.total) * 100));
  });
  private pdfIndexStarted = false;
  private pdfIndexCancelled = false;
  private pdfEngineSeq = 0;
  private pdfRenderAbort: AbortController | null = null;
  private pdfOpenAbort: AbortController | null = null;
  private pdfOpenPending: Promise<void> | null = null;
  private pdfDecryptAbort: AbortController | null = null;
  private readonly docLoadCancel$ = new Subject<void>();
  readonly pdfRenderTick = signal(0);
  readonly pdfFullscreen = signal(false);
  private pdfRenderSeq = 0;
  private pdfThumbQueue: number[] = [];
  private pdfThumbBusy = false;
  private pdfThumbPending = new Set<number>();
  readonly pdfPageCount = computed(() => this.pdfEngine()?.pageCount ?? this.pdfInfo()?.pageCount ?? 1);
  readonly pdfPageWidthPx = computed(() => {
    const reader = this.pdfEngine();
    if (!reader) return 816;
    const size = reader.pageSize(this.pdfPage() - 1);
    const intrinsicSwap = size.rotate === 90 || size.rotate === 270;
    const originalWidthPt = intrinsicSwap ? size.heightPt : size.widthPt;
    const originalHeightPt = intrinsicSwap ? size.widthPt : size.heightPt;
    const effective = (((size.rotate + this.pdfRotation()) % 360) + 360) % 360;
    const swap = effective === 90 || effective === 270;
    const widthPx = ((swap ? originalHeightPt : originalWidthPt) * 96) / 72;
    return Math.max(120, Math.round((widthPx * this.zoom()) / 100));
  });
  readonly pdfPageHeightPx = computed(() => {
    const reader = this.pdfEngine();
    if (!reader) return 1056;
    const size = reader.pageSize(this.pdfPage() - 1);
    const intrinsicSwap = size.rotate === 90 || size.rotate === 270;
    const originalWidthPt = intrinsicSwap ? size.heightPt : size.widthPt;
    const originalHeightPt = intrinsicSwap ? size.widthPt : size.heightPt;
    const effective = (((size.rotate + this.pdfRotation()) % 360) + 360) % 360;
    const swap = effective === 90 || effective === 270;
    const heightPx = ((swap ? originalWidthPt : originalHeightPt) * 96) / 72;
    return Math.max(120, Math.round((heightPx * this.zoom()) / 100));
  });
  readonly erpOpen = signal(false);
  readonly erpBusy = signal(false);
  readonly erpDocs = signal<OfficeDocumentMeta[]>([]);
  readonly erpError = signal<string | null>(null);
  readonly erpDocId = signal<string | null>(null);
  readonly erpVersion = signal<number>(0);
  readonly versionHistoryOpen = signal(false);
  readonly versionHistoryBusy = signal(false);
  readonly versionHistoryError = signal<string | null>(null);
  readonly erpVersions = signal<OfficeDocumentVersion[]>([]);
  readonly confirmDeleteOpen = signal(false);
  readonly deleteBusy = signal(false);
  readonly recentFiles = signal<RecentOfficeFile[]>(readRecentFiles());
  readonly erpSearch = signal('');
  readonly erpTypeFilter = signal('all');
  readonly erpSortKey = signal<'title' | 'doc_type' | 'current_version' | 'updated_at'>('updated_at');
  readonly erpSortDir = signal<'asc' | 'desc'>('desc');
  readonly erpPage = signal(1);
  readonly erpPageSize = signal(10);
  readonly erpColsOpen = signal(false);
  readonly erpColumns = signal<Array<{ key: 'title' | 'doc_type' | 'version' | 'filename' | 'updated'; labelKey: string; visible: boolean }>>([
    { key: 'title', labelKey: 'office.table.col.name', visible: true },
    { key: 'doc_type', labelKey: 'office.table.col.type', visible: true },
    { key: 'version', labelKey: 'office.table.col.version', visible: true },
    { key: 'filename', labelKey: 'office.table.col.file', visible: false },
    { key: 'updated', labelKey: 'office.table.col.updated', visible: true },
  ]);
  readonly erpRowMenu = signal<{ x: number; y: number; item: OfficeDocumentMeta } | null>(null);
  readonly filteredErpDocs = computed(() => {
    const query = this.erpSearch().trim().toLowerCase();
    const typeFilter = this.erpTypeFilter();
    const key = this.erpSortKey();
    const dir = this.erpSortDir() === 'asc' ? 1 : -1;
    const list = this.erpDocs().filter((item) => {
      if (typeFilter !== 'all' && item.doc_type !== typeFilter) return false;
      if (!query) return true;
      return item.title.toLowerCase().includes(query)
        || item.original_filename.toLowerCase().includes(query)
        || item.doc_type.toLowerCase().includes(query);
    });
    return [...list].sort((a, b) => {
      if (key === 'current_version') return (a.current_version - b.current_version) * dir;
      const av = String(a[key] ?? '');
      const bv = String(b[key] ?? '');
      return av.localeCompare(bv) * dir;
    });
  });
  readonly erpTotalPages = computed(() => Math.max(1, Math.ceil(this.filteredErpDocs().length / this.erpPageSize())));
  readonly pagedErpDocs = computed(() => {
    const size = this.erpPageSize();
    const page = Math.min(this.erpPage(), this.erpTotalPages());
    const start = (page - 1) * size;
    return this.filteredErpDocs().slice(start, start + size);
  });
  readonly recentSearch = signal('');
  readonly recentTypeFilter = signal('all');
  readonly recentSortKey = signal<'fileName' | 'app' | 'sizeBytes' | 'openedAt'>('openedAt');
  readonly recentSortDir = signal<'asc' | 'desc'>('desc');
  readonly recentPage = signal(1);
  readonly recentPageSize = signal(10);
  readonly recentColsOpen = signal(false);
  readonly recentColumns = signal<Array<{ key: 'fileName' | 'app' | 'sizeBytes' | 'openedAt'; labelKey: string; visible: boolean }>>([
    { key: 'fileName', labelKey: 'office.table.col.name', visible: true },
    { key: 'app', labelKey: 'office.table.col.type', visible: true },
    { key: 'sizeBytes', labelKey: 'office.table.col.size', visible: true },
    { key: 'openedAt', labelKey: 'office.table.col.updated', visible: true },
  ]);
  readonly recentRowMenu = signal<{ x: number; y: number; item: RecentOfficeFile } | null>(null);
  readonly filteredRecentFiles = computed(() => {
    const query = this.recentSearch().trim().toLowerCase();
    const typeFilter = this.recentTypeFilter();
    const key = this.recentSortKey();
    const dir = this.recentSortDir() === 'asc' ? 1 : -1;
    const list = this.recentFiles().filter((item) => {
      if (typeFilter !== 'all' && item.app !== typeFilter) return false;
      if (!query) return true;
      return item.fileName.toLowerCase().includes(query) || item.app.toLowerCase().includes(query);
    });
    return [...list].sort((a, b) => {
      if (key === 'sizeBytes') return (a.sizeBytes - b.sizeBytes) * dir;
      return String(a[key] ?? '').localeCompare(String(b[key] ?? '')) * dir;
    });
  });
  readonly recentTotalPages = computed(() => Math.max(1, Math.ceil(this.filteredRecentFiles().length / this.recentPageSize())));
  readonly pagedRecentFiles = computed(() => {
    const size = this.recentPageSize();
    const page = Math.min(this.recentPage(), this.recentTotalPages());
    return this.filteredRecentFiles().slice((page - 1) * size, page * size);
  });
  readonly shareOpen = signal(false);
  readonly shareBusy = signal(false);
  readonly shareList = signal<OfficeDocumentPermission[]>([]);
  readonly shareSubject = signal('');
  readonly shareSubjectType = signal<'USER' | 'ROLE'>('USER');
  readonly sharePermission = signal('READ');
  readonly shareError = signal<string | null>(null);
  readonly shareSearch = signal('');
  readonly shareFilterPerm = signal('all');
  readonly shareSortKey = signal<'subject_id' | 'permission' | 'subject_type'>('subject_id');
  readonly shareSortDir = signal<'asc' | 'desc'>('asc');
  readonly sharePage = signal(1);
  readonly sharePageSize = signal(10);
  readonly shareColsOpen = signal(false);
  readonly shareColumns = signal<Array<{ key: 'subject_id' | 'permission' | 'subject_type'; labelKey: string; visible: boolean }>>([
    { key: 'subject_id', labelKey: 'office.table.col.subject', visible: true },
    { key: 'permission', labelKey: 'office.table.col.permission', visible: true },
    { key: 'subject_type', labelKey: 'office.table.col.type', visible: true },
  ]);
  readonly shareRowMenu = signal<{ x: number; y: number; item: OfficeDocumentPermission } | null>(null);
  readonly filteredShareList = computed(() => {
    const query = this.shareSearch().trim().toLowerCase();
    const permFilter = this.shareFilterPerm();
    const key = this.shareSortKey();
    const dir = this.shareSortDir() === 'asc' ? 1 : -1;
    const list = this.shareList().filter((item) => {
      if (permFilter !== 'all' && item.permission !== permFilter) return false;
      if (!query) return true;
      return item.subject_id.toLowerCase().includes(query)
        || item.permission.toLowerCase().includes(query)
        || item.subject_type.toLowerCase().includes(query);
    });
    return [...list].sort((a, b) => String(a[key] ?? '').localeCompare(String(b[key] ?? '')) * dir);
  });
  readonly shareTotalPages = computed(() => Math.max(1, Math.ceil(this.filteredShareList().length / this.sharePageSize())));
  readonly pagedShareList = computed(() => {
    const size = this.sharePageSize();
    const page = Math.min(this.sharePage(), this.shareTotalPages());
    return this.filteredShareList().slice((page - 1) * size, page * size);
  });
  readonly chartOpen = signal(false);
  readonly chartType = signal<ChartType>('column');
  readonly chartModel = signal<ChartModel | null>(null);
  readonly chartLayout = computed(() => {
    const model = this.chartModel();
    return model ? layoutChart(model, 480, 280) : null;
  });
  readonly pivotOpen = signal(false);
  readonly pivotResult = signal<PivotResult | null>(null);
  readonly excelAnalysis = signal<ExcelAnalysis>({ pivots: [], charts: [], tables: [], slicers: [], objects: [], sparklines: [] });
  readonly excelSparklineType = signal<ExcelSparkline['kind']>('line');
  readonly excelSparklineRange = signal('B2:B5');
  readonly excelSparklineColor = signal('#107c41');
  readonly excelLinkTarget = signal('https://');
  readonly excelLinkLocation = signal('');
  readonly excelLinkDisplay = signal('');
  readonly excelLinkTooltip = signal('');
  readonly excelPageTheme = signal('office');
  readonly excelPrintTitleRows = signal('');
  readonly excelPrintTitleCols = signal('');
  readonly excelSheetBg = signal<string | null>(null);
  readonly excelPageThemes = EXCEL_THEMES;
  readonly excelPaperSizes = EXCEL_PAPER_SIZES;
  readonly pivotSourceSheet = signal<number | null>(null);
  readonly excelSparklines = computed<ExcelSparkline[]>(() => {
    this.excelTick();
    const idx = this.selectedSheet();
    return (this.excelAnalysis().sparklines ?? []).filter((s) => s.sheetIndex === idx);
  });
  readonly excelFloatingObjects = computed<ExcelFloatingObject[]>(() => {
    this.excelTick();
    const idx = this.selectedSheet();
    return (this.excelAnalysis().objects ?? []).filter((o) => o.sheetIndex === idx);
  });
  private excelFloatDrag: { id: string; mode: 'move' | 'resize'; startX: number; startY: number; origX: number; origY: number; origW: number; origH: number } | null = null;
  readonly pivotSource = signal('A1:D4');
  readonly pivotRowField = signal<number | null>(null);
  readonly pivotColumnField = signal<number | null>(null);
  readonly pivotValueField = signal<number | null>(null);
  readonly pivotAggregate = signal<PivotAggregate>('SUM');
  readonly pivotHeaders = computed(() => {
    const sheet = this.currentSheet();
    const range = parsePivotSource(this.pivotSource());
    if (!sheet || !range) return [];
    const headers: Array<{ column: number; name: string }> = [];
    for (let col = range.startCol; col <= range.endCol; col++) {
      const ref = `${numberToColumn(col)}${range.startRow}`;
      headers.push({ column: col, name: String(sheet.cells.get(ref)?.value ?? numberToColumn(col)) });
    }
    return headers;
  });
  readonly chartCategories = signal('A2:A4');
  readonly chartSeriesList = signal<ChartSeriesConfig[]>([{ range: 'B2:B4', label: 'Doanh thu' }]);
  readonly chartTitle = signal('');
  readonly chartAxisTitle = signal('');
  readonly chartShowLegend = signal(true);
  readonly cfOpen = signal(false);
  readonly cfRange = signal('A1:B10');
  readonly cfType = signal<ConditionalRuleInput['type']>('cellIs');
  readonly cfOperator = signal<NonNullable<ConditionalRuleInput['operator']>>('greaterThan');
  readonly cfValue = signal('100');
  readonly cfValue2 = signal('0');
  readonly cfText = signal('');
  readonly cfColor = signal('#f8696b');
  readonly cfRank = signal(10);
  readonly cfPercent = signal(false);
  readonly cfBottom = signal(false);
  readonly cfAboveAverage = signal(true);
  readonly cfGradient = signal(true);
  readonly cfIconSet = signal<IconSetName>('3TrafficLights');
  readonly cfColorScalePreset = signal<'r-y-g' | 'g-y-r' | 'r-g' | 'b-w-r'>('r-y-g');
  readonly dvOpen = signal(false);
  readonly dvRange = signal('A1:A10');
  readonly dvType = signal<ValidationRuleInput['type']>('whole');
  readonly dvOperator = signal<NonNullable<ValidationRuleInput['operator']>>('between');
  readonly dvFormula1 = signal('1');
  readonly dvFormula2 = signal('100');
  readonly dvMessage = signal('');
  readonly dvErrorTitle = signal('');
  readonly dvPromptTitle = signal('');
  readonly dvPromptMessage = signal('');
  readonly dvAllowBlank = signal(true);
  readonly dvErrorStyle = signal<'stop' | 'warning' | 'information'>('stop');
  readonly excelDvPrompt = signal<{ kind: 'warning' | 'information'; code: string; value: string; targetRefs?: string[] } | null>(null);
  readonly tableOpen = signal(false);
  readonly tableSource = signal('A1:D4');
  readonly tableName = signal('Table1');
  readonly tableList = signal<SavedTable[]>([]);
  readonly activeTableId = signal<string | null>(null);
  readonly slicerColumn = signal('');
  readonly slicerSelected = signal<string[]>([]);
  readonly tablePreview = signal<TableRow[]>([]);
  readonly tableColumns = signal<string[]>([]);
  readonly excelFormatOpen = signal(false);
  readonly excelDataOpen = signal(false);
  readonly excelDataTab = signal<'find' | 'sortFilter' | 'names' | 'cells' | 'tools'>('find');
  readonly evalFormulaOpen = signal(false);
  readonly evalFormulaStepsList = signal<FormulaEvalStep[]>([]);
  readonly evalFormulaStepIdx = signal(0);
  readonly watchWindowOpen = signal(false);
  readonly excelWatchEntries = signal<Array<{ sheetIndex: number; ref: string }>>([]);
  readonly excelCustomNumFmt = signal('#,##0.00');
  readonly excelBorderColor = signal('#374151');
  readonly excelBorderLineStyle = signal<'thin' | 'medium' | 'dashed' | 'dotted'>('thin');
  readonly excelRowHeightDraft = signal(24);
  readonly excelColWidthDraft = signal(120);
  readonly excelSortLevels = signal<Array<{ column: number; ascending: boolean }>>([{ column: 1, ascending: true }]);
  readonly excelSortHasHeader = signal(true);
  readonly excelLastSortRange = signal<SortRangeOptions | null>(null);
  readonly excelAutoFilterOn = signal(true);
  readonly excelColFilterValues = signal<string[]>([]);
  readonly excelColFilterSelected = signal<Set<string> | null>(null);
  readonly excelColFilterSearch = signal('');
  readonly excelColFilterCol = signal(1);
  readonly excelTtcDelimiter = signal(',');
  readonly excelRmDupHasHeader = signal(true);
  readonly excelSubtotalGroupCol = signal(1);
  readonly excelSubtotalValCol = signal(2);
  readonly excelSubtotalFn = signal<SubtotalFn>('SUM');
  readonly excelGoalTargetRef = signal('B4');
  readonly excelGoalTargetVal = signal('1000');
  readonly excelGoalChangeRef = signal('B1');
  readonly excelGoalStatus = signal('');
  readonly excelDataTableRange = signal('B2:E5');
  readonly excelDataTableRowRef = signal('A1');
  readonly excelDataTableColRef = signal('A2');
  readonly excelJsonPreview = signal('');
  readonly excelFindQuery = signal('');
  readonly excelFindIndex = signal(0);
  readonly excelFilter = signal<SheetFilter | null>(null);
  readonly excelFilterValue = signal('');
  readonly excelRange = signal('A1');
  readonly excelContextMenu = signal<{ x: number; y: number; ref: string } | null>(null);
  readonly excelEditing = signal(false);
  readonly excelSecondarySort = signal(0);
  readonly excelSortAscending = signal(true);
  readonly excelLastSort = signal<SortKey[] | null>(null);
  readonly excelNameDraft = signal('');
  readonly excelFormulaDraft = signal('Data!$B$2:$B$4');
  readonly excelShowFormulas = signal(false);
  readonly excelManualCalc = signal(false);
  readonly excelShowGridLines = signal(true);
  readonly excelShowHeadings = signal(true);
  readonly excelShowFormulaBar = signal(true);
  readonly excelFormulaExpanded = signal(false);
  readonly excelFormulaDraftText = signal<string | null>(null);
  readonly excelFormulaCursor = signal(0);
  readonly excelFormulaAcIndex = signal(0);
  readonly excelClipboardRange = signal<string | null>(null);
  private excelClipboardSourceCell: { row: number; col: number } | null = null;
  private pointPickSpan: { start: number; end: number } | null = null;
  readonly excelTraceArrows = signal<TraceArrow[]>([]);
  readonly excelFnSearch = signal('');
  readonly excelFnCategory = signal<FormulaCategory>('all');
  readonly excelFnCategories: FormulaCategory[] = [
    'all', 'math', 'lookup', 'logical', 'text', 'date', 'statistical', 'financial', 'database', 'engineering', 'information',
  ];
  readonly excelFnCatalogResults = computed(() =>
    searchFormulaCatalog(this.excelFnSearch(), this.excelFnCategory()).slice(0, 60),
  );
  readonly excelViewMode = signal<'normal' | 'pageLayout' | 'pageBreakPreview'>('normal');
  readonly excelCommentsOpen = signal(false);
  readonly excelStatsOpen = signal(false);
  readonly excelReviewPanel = signal<'spelling' | 'a11y' | 'perf' | null>(null);
  readonly excelReviewIgnored = signal<Set<string>>(new Set());
  readonly excelThreadReplyDraft = signal('');
  readonly excelThreadDraft = signal('');
  readonly excelThreadFilter = signal<'all' | 'open' | 'resolved'>('all');
  readonly excelProtectPanelOpen = signal(false);
  readonly excelProtectPassword = signal('');
  readonly excelProtectAllowFormat = signal(false);
  readonly excelProtectAllowInsertRows = signal(false);
  readonly excelProtectAllowInsertCols = signal(false);
  readonly excelProtectAllowDeleteRows = signal(false);
  readonly excelProtectAllowDeleteCols = signal(false);
  readonly excelProtectAllowSort = signal(true);
  readonly excelProtectAllowAutoFilter = signal(true);
  readonly excelSheetViewDraft = signal('');
  readonly excelActiveSheetView = signal<string | null>(null);
  readonly excelNavPaneOpen = signal(false);
  readonly excelImmersiveOpen = signal(false);
  readonly excelImmersiveRow = signal(1);
  readonly excelFocusCell = signal(false);
  readonly excelFullScreen = signal(false);
  readonly excelInkMode = signal(false);
  readonly excelInkTool = signal<'pen' | 'highlighter' | 'eraser' | 'action'>('pen');
  readonly excelInkColor = signal('#c50f1f');
  readonly excelInkWidth = signal(2);
  readonly excelCalcWorkerEnabled = signal(excelCalcWorkerAvailable());
  readonly excelCalcDurationMs = signal<number | null>(null);
  private excelInkDrawing: ExcelInkStroke | null = null;
  readonly excelFormatPainter = signal<CellStyle | null>(null);
  readonly excelClipboardCut = signal<string | null>(null);
  private excelInternalClipboard: string[][] = [];
  private excelRichClipboard: Array<Array<{ raw: string; value: string; formula?: string; style?: CellStyle; colWidth?: number }>> = [];
  readonly renamingSheetIndex = signal<number | null>(null);
  readonly sheetNameDraft = signal('');
  readonly sheetTabMenu = signal<{ x: number; y: number; index: number } | null>(null);
  readonly excelSheetTabColors: string[] = ['#107c41', '#0078d4', '#ca5010', '#8764b8', '#c50f1f', '#ffb900', '#038387', '#5c5c5c'];
  readonly excelHistoryTick = signal(0);
  private excelUndoStack: Array<NonNullable<ReturnType<OfficeWebappComponent['captureExcelSnapshot']>>> = [];
  private excelRedoStack: Array<NonNullable<ReturnType<OfficeWebappComponent['captureExcelSnapshot']>>> = [];
  readonly canUndoExcel = computed(() => { this.excelHistoryTick(); return this.excelUndoStack.length > 0; });
  readonly canRedoExcel = computed(() => { this.excelHistoryTick(); return this.excelRedoStack.length > 0; });
  readonly excelReadOnly = computed(() => {
    this.excelTick();
    const options = this.currentSheet()?.protectionOptions;
    const locked = this.excelSheetProtected() && options?.paused !== true;
    return this.readingView() || (locked && options?.allowFormatCells !== true);
  });
  excelCellEditable(ref: string): boolean {
    if (this.readingView()) return false;
    const sheet = this.currentSheet();
    if (!sheet?.protected) return true;
    const options = sheet.protectionOptions;
    if (options?.paused) return true;
    if (options?.allowFormatCells) return true;
    const cell = sheet.cells.get(ref);
    return cell?.style?.locked === false;
  }
  readonly excelFindMatchSet = computed(() => new Set(this.excelFindMatches().map((cell) => cell.ref)));
  /** First row treated as data by sort/filter; 1 when the sheet has no header row. */
  readonly excelSortStartRow = computed(() => {
    this.excelTick();
    return this.excelSortHasHeader() ? 2 : 1;
  });
  /** Column choices for the custom sort dialog, labelled with the header text when present. */
  readonly excelSortColumnOptions = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    const maxCol = Math.min(Math.max(sheet?.maxCol ?? 0, 1), 200);
    const withHeader = this.excelSortStartRow() === 2;
    const options: Array<{ column: number; label: string }> = [];
    for (let col = 1; col <= maxCol; col++) {
      const header = withHeader ? (sheet?.cells.get(`${numberToColumn(col)}1`)?.value ?? '').trim() : '';
      const letter = numberToColumn(col);
      options.push({ column: col, label: header ? `${letter} - ${header}` : letter });
    }
    return options;
  });
  /** Header columns that should paint the AutoFilter funnel button. */
  readonly excelFilterColumns = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return new Set<number>();
    const cols = new Set<number>();
    const filter = this.excelFilter();
    if (filter) cols.add(filter.column);
    if (this.excelColFilterSelected()) cols.add(this.excelColFilterCol());
    if (this.excelAutoFilterOn() && this.excelSortStartRow() === 2) {
      for (const cell of sheet.cells.values()) {
        if (cell.row > 1 && cell.col > 0 && (cell.value !== '' || cell.formula)) cols.add(cell.col);
      }
    }
    return cols;
  });
  readonly excelFilterHiddenRows = computed<Set<number> | null>(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    if (!sheet) return null;
    const filter = this.excelFilter();
    const valSet = this.excelColFilterSelected();
    const outlineHidden = sheet.hiddenRows;
    if (!filter && !valSet && (!outlineHidden || !outlineHidden.size)) return null;
    const startRow = this.excelSortStartRow();
    const hidden = new Set<number>(outlineHidden ?? []);
    if (filter) {
      const visible = visibleRows(sheet, filter, startRow);
      if (visible) {
        for (let row = 1; row <= Math.max(sheet.maxRow, 1); row++) {
          if (this.excelRowIsSummary(sheet, row, 1, Math.max(sheet.maxCol, 1))) continue;
          if (!visible.has(row)) hidden.add(row);
        }
      }
    }
    if (valSet) {
      const col = this.excelColFilterCol();
      for (let row = startRow; row <= Math.max(sheet.maxRow, 1); row++) {
        if (this.excelRowIsSummary(sheet, row, 1, Math.max(sheet.maxCol, 1))) continue;
        const ref = `${numberToColumn(col)}${row}`;
        const cellVal = String(sheet.cells.get(ref)?.value ?? '');
        if (!valSet.has(cellVal)) hidden.add(row);
      }
    }
    return hidden.size ? hidden : null;
  });
  readonly excelWatchRows = computed(() => {
    this.excelTick();
    const excel = this.doc()?.excel;
    if (!excel) return [];
    return this.excelWatchEntries().map((entry) => {
      const sheet = excel.sheets[entry.sheetIndex];
      const cell = sheet?.cells.get(entry.ref);
      return {
        sheetIndex: entry.sheetIndex,
        sheetName: sheet?.name ?? `Sheet${entry.sheetIndex + 1}`,
        ref: entry.ref,
        formula: cell?.formula ?? '',
        value: cell ? cellDisplayValue(cell) : '',
      };
    });
  });
  readonly excelCommentDraft = signal('');
  readonly excelCommentIndex = signal(0);
  readonly excelTick = signal(0);
  readonly excelNames = computed<DefinedName[]>(() => {
    this.excelTick();
    const excel = this.doc()?.excel;
    return excel ? parseDefinedNames(excel) : [];
  });
  readonly excelCfRules = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    return sheet ? parseConditionalRules(sheet) : [];
  });
  readonly excelComments = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    return sheet ? [...(sheet.comments?.values() ?? [])].sort((a, b) => a.ref.localeCompare(b.ref)) : [];
  });
  readonly selectedExcelComment = computed(() => {
    this.excelTick();
    return this.currentSheet()?.comments?.get(this.selectedCell()) ?? null;
  });
  readonly excelThreads = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    const filter = this.excelThreadFilter();
    const list = [...(sheet?.threads?.values() ?? [])].sort((a, b) => a.ref.localeCompare(b.ref));
    if (filter === 'all') return list;
    return list.filter((thread) => filter === 'resolved' ? thread.resolved : !thread.resolved);
  });
  readonly selectedExcelThread = computed(() => {
    this.excelTick();
    return this.currentSheet()?.threads?.get(this.selectedCell()) ?? null;
  });
  readonly excelAllThreads = computed(() => {
    this.excelTick();
    const excel = this.doc()?.excel;
    return excel ? workbookThreads(excel) : [];
  });
  readonly excelSpellIssues = computed<ExcelSpellIssue[]>(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    return sheet ? checkExcelSpelling(sheet, this.excelReviewIgnored()) : [];
  });
  readonly excelA11yIssues = computed<ExcelA11yIssue[]>(() => {
    this.excelTick();
    const excel = this.doc()?.excel;
    return excel ? scanExcelAccessibility(excel) : [];
  });
  readonly excelPerfReport = computed<ExcelPerfReport>(() => {
    const excel = this.doc()?.excel;
    return excel
      ? cachedExcelPerformance(excel, `${excel.sheets.length}:${this.excelTick()}:${excel.sheets.reduce((sum, s) => sum + s.cells.size, 0)}`)
      : { sheets: 0, populatedCells: 0, formulaCells: 0, styledCells: 0, styledEmptyCells: 0, styledOutsideData: 0, charts: 0, tables: 0, recommendations: [] };
  });
  readonly excelProtectionPaused = computed(() => {
    this.excelTick();
    return this.currentSheet()?.protectionOptions?.paused === true;
  });
  readonly excelNamedViews = computed<ExcelSheetViewConfig[]>(() => {
    this.excelTick();
    return sheetViewsFor(this.doc()?.excel?.analysis, this.selectedSheet());
  });
  readonly excelInkStrokes = computed<ExcelInkStroke[]>(() => {
    this.excelTick();
    return this.currentSheet()?.inkStrokes ?? [];
  });
  readonly excelSheetProtected = computed(() => {
    this.excelTick();
    return Boolean(this.currentSheet()?.protected);
  });
  readonly excelWorkbookProtected = computed(() => {
    this.excelTick();
    const excel = this.doc()?.excel;
    return excel ? workbookProtected(excel) : false;
  });
  readonly excelFonts = ['Calibri', 'Arial', 'Aptos Narrow', 'Cambria', 'Courier New', 'Georgia', 'Segoe UI', 'Tahoma', 'Times New Roman', 'Verdana'];
  readonly excelFontSizes = [8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 28, 36, 48, 72];
  readonly excelNumberFormats = ['General', '0', '0.00', '0.0', '0.000', '#,##0', '#,##0.00', '#,##0 "₫"', '$#,##0.00', '0%', '0.00%', 'mm-dd-yy'];
  readonly selectedExcelStyle = computed(() => {
    this.excelTick();
    return styleOfCell(this.currentSheet()?.cells.get(this.selectedCell()));
  });
  readonly excelActiveValidationItems = computed<string[]>(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    const ref = this.selectedCell();
    if (!sheet || !excel) return [];
    const rule = parseValidations(sheet).find(
      (item) => item.type === 'list' && item.ranges.some((range) => rangeContains(range, ref)),
    );
    return rule ? listItems(rule, sheet, excel) : [];
  });
  readonly excelFormulaPointMode = computed(() => {
    const text = this.excelFormulaDraftText();
    if (!text || !text.startsWith('=')) return false;
    const pos = Math.max(0, Math.min(text.length, this.excelFormulaCursor()));
    const tail = text.slice(0, pos).trimEnd().slice(-1);
    return ['=', '(', ',', ';', '+', '-', '*', '/', '^', '&', '<', '>', ':'].includes(tail) || this.pointPickSpan !== null;
  });
  readonly excelFormulaAutocomplete = computed(() => {
    const text = this.excelFormulaDraftText();
    if (!text || !text.startsWith('=')) return [];
    return findFormulaAutocomplete(text, this.excelFormulaCursor(), this.excelNames().map((n) => n.name));
  });
  readonly excelFormulaParamHint = computed<{ name: string; params: string[]; activeIndex: number } | null>(() => {
    const text = this.excelFormulaDraftText();
    if (!text || !text.startsWith('=')) return null;
    const parsed = parseActiveCallAtCursor(text, this.excelFormulaCursor());
    if (!parsed || !parsed.name) return null;
    const entry = searchFormulaCatalog(parsed.name, 'all').find((e) => e.name === parsed.name);
    if (!entry) return null;
    return {
      name: entry.name,
      params: entry.params,
      activeIndex: Math.min(entry.params.length - 1, Math.max(0, parsed.paramIndex)),
    };
  });
  readonly excelSelectionStats = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    const refs = this.selectedExcelRefs();
    if (!sheet) return { count: 0, numericCount: 0, sum: 0, average: 0, min: 0, max: 0 };
    let count = 0;
    let numericCount = 0;
    let sum = 0;
    let min = Number.POSITIVE_INFINITY;
    let max = Number.NEGATIVE_INFINITY;
    for (const ref of refs) {
      const cell = sheet.cells.get(ref);
      const raw = cell?.value?.trim() ?? '';
      if (!raw) continue;
      count += 1;
      const cleaned = raw.replace(/[,₫$%\s]/g, '');
      const num = Number(cleaned);
      if (cleaned !== '' && Number.isFinite(num)) {
        numericCount += 1;
        sum += num;
        if (num < min) min = num;
        if (num > max) max = num;
      }
    }
    return {
      count,
      numericCount,
      sum,
      average: numericCount > 0 ? sum / numericCount : 0,
      min: numericCount > 0 ? min : 0,
      max: numericCount > 0 ? max : 0,
    };
  });
  readonly excelWorkbookStats = computed(() => {
    this.excelTick();
    const excel = this.doc()?.excel;
    const sheets = excel?.sheets ?? [];
    let cells = 0;
    let formulas = 0;
    let comments = 0;
    for (const sheet of sheets) {
      for (const cell of sheet.cells.values()) {
        if (cell.value !== '' || cell.formula) cells += 1;
        if (cell.formula) formulas += 1;
      }
      comments += sheet.comments?.size ?? 0;
    }
    return {
      sheets: sheets.length,
      cells,
      formulas,
      tables: this.excelAnalysis().tables.length,
      charts: this.excelAnalysis().charts.length,
      comments,
    };
  });
  readonly excelFindMatches = computed(() => {
    this.excelTick();
    const sheet = this.currentSheet();
    return sheet ? findInSheet(sheet, this.excelFindQuery()) : [];
  });
  readonly excelFreeze = computed(() => {
    this.excelTick();
    return this.currentSheet()?.freeze;
  });
  readonly excelFreezeLabel = computed(() => freezeLabel(this.excelFreeze()));
  readonly cellError = signal<string | null>(null);
  readonly commentsOpen = signal(false);
  readonly comments = signal<WordComment[]>([]);
  readonly commentThreads = computed(() => threadOf(this.comments()));
  readonly selectedParagraph = signal<number | null>(null);
  readonly commentDraft = signal('');
  readonly replyTarget = signal<number | null>(null);
  readonly replyDraft = signal('');
  readonly tracking = signal(false);
  readonly revisions = signal<Revision[]>([]);
  readonly revisionsOpen = signal(false);
  readonly revisionIndex = signal(0);
  readonly separatePages = signal(true);
  readonly webLayout = signal(false);
  readonly commentFilter = signal<'all' | 'unresolved' | 'resolved'>('all');
  readonly filteredCommentThreads = computed(() => {
    const filter = this.commentFilter();
    const threads = this.commentThreads();
    if (filter === 'all') return threads;
    return threads.filter((thread) => filter === 'resolved' ? thread.root.resolved : !thread.root.resolved);
  });
  readonly revisionCounts = computed(() => revisionCounts(this.revisions()));
  readonly authorName = signal(readAuthorName());
  readonly authorInitials = computed(() => initialsOf(this.authorName()));
  readonly headerFooterOpen = signal(false);
  readonly headerText = signal('');
  readonly footerText = signal('');
  readonly headerFooterEdit = signal<'header' | 'footer' | null>(null);
  readonly headerFooterEditSection = signal(0);
  readonly pageNumberFormat = signal('decimal');
  readonly pageNumberStart = signal<number | null>(1);
  readonly differentFirstPage = signal(false);
  readonly footerPageNumber = signal(false);
  readonly layoutOpen = signal(false);
  readonly tablePropsOpen = signal(false);
  readonly tablePropsWidthMode = signal<'auto' | 'px'>('auto');
  readonly tablePropsWidthPx = signal(600);
  readonly tablePropsAlign = signal<'left' | 'center' | 'right'>('left');
  readonly tablePropsMarginTop = signal(0);
  readonly tablePropsMarginBottom = signal(0);
  readonly tablePropsMarginLeft = signal(7.2);
  readonly tablePropsMarginRight = signal(7.2);
  readonly tablePropsBorderPreset = signal<'all' | 'none' | 'outside'>('all');
  readonly tablePropsBorderWidth = signal(0.75);
  readonly tablePropsBorderColor = signal('#000000');
  readonly tablePropsAllowBreak = signal(true);
  readonly sectionCount = signal(1);
  readonly columnCount = signal(1);
  readonly columnSpace = signal(720);
  readonly pageSize = signal<'A4' | 'Letter'>('A4');
  readonly pageOrientation = signal<'portrait' | 'landscape'>('portrait');
  readonly pageMargin = signal<'normal' | 'narrow' | 'wide' | 'custom'>('normal');
  readonly marginTop = signal(2.54);
  readonly marginRight = signal(2.54);
  readonly marginBottom = signal(2.54);
  readonly marginLeft = signal(2.54);
  readonly hyphenationMode = signal<'none' | 'automatic'>('none');
  readonly documentLang = computed(() => this.i18n.currentLang());
  readonly pageSetupOpen = signal(false);
  readonly pageBorderStyle = signal('single');
  readonly pageBorderSize = signal(1);
  readonly pageBorderColor = signal('#000000');
  readonly pageColor = signal('#ffffff');
  readonly lineNumberingMode = signal<'off' | 'continuous' | 'newPage' | 'newSection'>('off');
  readonly readingView = signal(false);
  readonly immersive = signal(false);
  readonly wordDark = signal(false);
  readonly rulerOpen = signal(true);
  readonly accessOpen = signal(false);
  readonly accessIssues = signal<AccessibilityIssue[]>([]);
  readonly accessSummary = computed(() => accessibilitySummary(this.accessIssues()));
  readonly altDrafts = signal<Record<number, string>>({});
  readonly findOpen = signal(false);
  readonly findQuery = signal('');
  readonly findReplacement = signal('');
  readonly findMatchCase = signal(false);
  readonly findWholeWord = signal(false);
  readonly findIndex = signal(0);
  readonly insertTableOpen = signal(false);
  readonly insertRows = signal(2);
  readonly insertCols = signal(3);
  readonly formatOpen = signal(false);
  readonly navPaneOpen = signal(false);
  /** True below the desktop dock breakpoint: right panels overlay the canvas instead of shrinking it. */
  readonly compactShell = signal(typeof window !== 'undefined' ? window.innerWidth < 1180 : false);
  readonly navTab = signal<'headings' | 'find' | 'replace' | 'pages' | 'results'>('headings');
  readonly linkOpen = signal(false);
  readonly linkText = signal('');
  readonly linkUrl = signal('https://');
  readonly symbolOpen = signal(false);
  readonly videoOpen = signal(false);
  readonly videoUrlDraft = signal('https://');
  readonly spellOpen = signal(false);
  readonly spellIgnored = signal<string[]>([]);
  readonly spellIssueTick = signal(0);
  readonly spellIssues = computed<SpellIssue[]>(() => {
    this.wordRenderKey();
    this.spellIssueTick();
    return checkWordSpelling(this.word() ?? [], new Set(this.spellIgnored()));
  });
  readonly contextSpellIssue = signal<SpellIssue | null>(null);
  readonly immersiveFontSize = signal(18);
  readonly immersiveSpacing = signal<1.5 | 1.9>(1.9);
  readonly immersiveFont = signal('Calibri');
  readonly immersiveTheme = signal<'light' | 'sepia' | 'dark'>('light');
  readonly immersiveLineFocus = signal<0 | 1 | 3 | 5>(0);
  readonly immersiveSpeaking = signal(false);
  readonly immersiveSpeechSupported = typeof window !== 'undefined' && 'speechSynthesis' in window;
  readonly headerRichBold = signal(false);
  readonly headerRichItalic = signal(false);
  readonly headerRichAlign = signal<'left' | 'center' | 'right'>('left');
  readonly symbols = ['©', '®', '™', '§', '¶', '±', '×', '÷', '≤', '≥', '≠', '∞', '∑', '∏', '√', '∫', 'α', 'β', 'γ', 'π', 'Ω', '←', '→', '↑', '↓', '—', '…', '•'];
  readonly wordStyleOptions: Array<{ value: WordStyle; labelKey: string }> = [
    { value: 'Normal', labelKey: 'office.word.style.normal' },
    { value: 'NoSpacing', labelKey: 'office.word.style.noSpacing' },
    { value: 'Title', labelKey: 'office.word.style.title' },
    { value: 'Subtitle', labelKey: 'office.word.style.subtitle' },
    { value: 'Heading1', labelKey: 'office.word.style.heading1' },
    { value: 'Heading2', labelKey: 'office.word.style.heading2' },
    { value: 'Heading3', labelKey: 'office.word.style.heading3' },
    { value: 'Heading4', labelKey: 'office.word.style.heading4' },
    { value: 'Heading5', labelKey: 'office.word.style.heading5' },
    { value: 'Heading6', labelKey: 'office.word.style.heading6' },
    { value: 'Quote', labelKey: 'office.word.style.quote' },
  ];
  readonly wordFonts = ['Calibri', 'Aptos', 'Arial', 'Times New Roman', 'Cambria', 'Georgia', 'Segoe UI', 'Verdana', 'Tahoma', 'Courier New'];  readonly lineNumberOptions: Array<{ value: 'off' | 'continuous' | 'newPage' | 'newSection'; labelKey: string }> = [
    { value: 'off', labelKey: 'office.word.lineNumbers.off' },
    { value: 'continuous', labelKey: 'office.word.lineNumbers.continuous' },
    { value: 'newPage', labelKey: 'office.word.lineNumbers.newPage' },
    { value: 'newSection', labelKey: 'office.word.lineNumbers.newSection' },
  ];
  readonly wordFontSizes = [8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28, 36, 48, 72];
  readonly wordFontOptions = computed(() => {
    const current = this.currentWordFont();
    return this.wordFonts.includes(current) ? this.wordFonts : [current, ...this.wordFonts];
  });
  readonly filteredWordFonts = computed(() => {
    const query = this.fontSearchQuery().trim().toLowerCase();
    const all = this.wordFontOptions();
    return query ? all.filter((font) => font.toLowerCase().includes(query)) : all;
  });
  readonly wordFontSizeOptions = computed(() => {
    const current = this.currentWordFontSize();
    return this.wordFontSizes.includes(current)
      ? this.wordFontSizes
      : [...this.wordFontSizes, current].sort((a, b) => a - b);
  });
  readonly wordHighlights = ['none', 'yellow', 'green', 'cyan', 'magenta', 'red', 'blue'];
  readonly wordHighlightSwatches: Array<{ value: string; hex: string }> = [
    { value: 'yellow', hex: '#ffff00' },
    { value: 'green', hex: '#00ff00' },
    { value: 'cyan', hex: '#00ffff' },
    { value: 'magenta', hex: '#ff00ff' },
    { value: 'blue', hex: '#0000ff' },
    { value: 'red', hex: '#ff0000' },
  ];
  readonly wordThemeColors: string[][] = [
    ['#ffffff', '#000000', '#e7e6e6', '#44546a', '#4472c4', '#ed7d31', '#a5a5a5', '#ffc000', '#5b9bd5', '#70ad47'],
    ['#f2f2f2', '#7f7f7f', '#d0cece', '#d6dce4', '#d9e2f3', '#fbe5d5', '#ededed', '#fff2cc', '#deebf6', '#e2efda'],
    ['#d8d8d8', '#595959', '#aeabab', '#adb9ca', '#b4c6e7', '#f7cbac', '#dbdbdb', '#fee599', '#bdd7ee', '#c5e0b3'],
    ['#bfbfbf', '#3f3f3f', '#757070', '#8496b0', '#8eaadb', '#f4b183', '#c9c9c9', '#ffd965', '#9cc3e5', '#a8d08d'],
    ['#a5a5a5', '#262626', '#3a3838', '#323f4f', '#2f5496', '#c55a11', '#7b7b7b', '#bf9000', '#2e75b5', '#538135'],
    ['#7f7f7f', '#0c0c0c', '#171616', '#222a35', '#1f3864', '#833c0b', '#525252', '#7f6000', '#1e4e79', '#375623'],
  ];
  readonly wordStandardColors: string[] = [
    '#c00000', '#ff0000', '#ffc000', '#ffff00', '#92d050', '#00b050', '#00b0f0', '#0070c0', '#002060', '#7030a0',
  ];
  readonly wordZoomPresets = [50, 75, 100, 125, 150, 200];
  readonly wordSelection = signal<{ paragraphIndex: number; start: number; end: number; text: string } | null>(null);
  readonly wordCaretOffset = signal<{ paragraphIndex: number; offset: number } | null>(null);
  readonly wordMultiSelection = signal<{ startParagraph: number; startOffset: number; endParagraph: number; endOffset: number } | null>(null);
  readonly wordScrollLeft = signal(0);
  readonly scrolledWordPage = signal<number | null>(null);
  readonly rulerLeftPx = signal<number | null>(null);
  readonly ribbonOverlayOpen = signal(false);
  /** Groups that do not fit the current ribbon width; shown in the overflow menu. */
  readonly ribbonHiddenGroups = signal<string[]>([]);
  private rulerDrag: {
    kind: 'indent' | 'firstIndent' | 'indentRight' | 'marginLeft' | 'marginRight' | 'tabStop';
    startX: number;
    startY?: number;
    initialPx: number;
    tabIndex?: number;
  } | null = null;
  readonly activeTabStopType = signal<'left' | 'center' | 'right' | 'decimal'>('left');
  readonly editingTextBox = signal<WordRun | null>(null);
  readonly textBoxInlineDraft = signal('');
  readonly activeLinkPopover = signal<{
    run: WordRun;
    paragraph: WordParagraph;
    blockIndex: number;
    x: number;
    y: number;
    url: string;
    text: string;
    editing: boolean;
  } | null>(null);
  private typingSyncTimer: ReturnType<typeof setTimeout> | null = null;
  private typingUndoTimer: ReturnType<typeof setTimeout> | null = null;
  private wordTypingUndoPushed = false;
  /** Any docked Word panel currently open (drives the canvas reserve). */
  readonly hasRightWordPanel = computed(() => {
    for (const handle of this.wordPanelHandles.values()) {
      if (handle.isOpen()) return true;
    }
    return false;
  });

  readonly activeExcelPanelId = computed(() => {
    for (const [id, handle] of this.excelPanelHandles) {
      if (handle.isOpen()) return id;
    }
    return this.activePanelId();
  });

  readonly hasRightExcelPanel = computed(() => this.activeExcelPanelId() !== null);

  /** Id of the open docked panel, or null. Panels are mutually exclusive. */
  readonly activePanelId = computed(() => {
    for (const panel of WORD_RIGHT_PANELS) {
      if (this.wordPanelHandles.get(panel.id)?.isOpen()) return panel.id;
    }
    return null;
  });

  /** Reserved canvas width for the open panel (0 when none is docked). */
  readonly rightPanelWidth = computed(() => (this.hasRightWordPanel() ? wordPanelReserve(this.activePanelId()) : 0));

  closeRightWordPanels(except?: string): void {
    for (const [id, handle] of this.wordPanelHandles) {
      if (id !== except && handle.isOpen()) handle.set(false);
    }
    for (const [id, handle] of this.excelPanelHandles) {
      if (id !== except && handle.isOpen()) handle.set(false);
    }
    this.scheduleRulerAlign();
  }

  closeExcelPanels(except?: string): void {
    this.closeRightWordPanels(except);
  }

  /** Trigger that opened the docked panel; focus returns here on ESC/scrim close. */
  private panelFocusReturn: HTMLElement | null = null;

  /** Closes the docked panel and restores focus to its trigger (ESC / scrim click). */
  closeActiveWordPanel(): void {
    const trigger = this.panelFocusReturn;
    this.closeRightWordPanels();
    this.panelFocusReturn = null;
    if (trigger?.isConnected) trigger.focus();
  }
  readonly miniToolbar = signal<{ x: number; y: number } | null>(null);
  readonly wordContextMenu = signal<{ x: number; y: number; table: boolean; object?: boolean } | null>(null);
  readonly wordContextItems = computed<Array<{ id: string; labelKey: string; sep?: boolean; icon?: string; shortcut?: string }>>(() => {
    const menu = this.wordContextMenu();
    if (menu?.object) {
      return [
        { id: 'altText', labelKey: 'office.rb.altText', icon: 'altText' },
        { id: 'shapeFill', labelKey: 'office.rb.shapeFill', icon: 'shapeFill' },
        { id: 'shapeOutline', labelKey: 'office.rb.shapeOutline', icon: 'shapeOutline' },
        { id: 'wrapText', labelKey: 'office.rb.wrapText', sep: true, icon: 'wrapText' },
        { id: 'objectSize', labelKey: 'office.rb.objectSize', icon: 'objectSize' },
        { id: 'rotateObjects', labelKey: 'office.rb.rotateObjects', icon: 'rotateObjects' },
        { id: 'bringForward', labelKey: 'office.rb.bringForward', sep: true, icon: 'bringForward' },
        { id: 'sendBackward', labelKey: 'office.rb.sendBackward', icon: 'sendBackward' },
        { id: 'resetPicture', labelKey: 'office.rb.resetPicture', sep: true, icon: 'resetPicture' },
        { id: 'deleteObject', labelKey: 'office.rb.deleteObject', icon: 'deleteObject' },
      ];
    }
    if (menu?.table) {
      return [
        { id: 'cut', labelKey: 'office.rb.cut', icon: 'cut', shortcut: 'Ctrl+X' },
        { id: 'copy', labelKey: 'office.rb.copy', icon: 'copy', shortcut: 'Ctrl+C' },
        { id: 'paste', labelKey: 'office.rb.paste', icon: 'paste', shortcut: 'Ctrl+V' },
        { id: 'pastePlain', labelKey: 'office.word.pastePlain', icon: 'pastePlain' },
        { id: 'tableInsertRowAbove', labelKey: 'office.word.table.insertRowAbove', sep: true, icon: 'tableInsertRowAbove' },
        { id: 'tableInsertRowBelow', labelKey: 'office.word.table.insertRowBelow', icon: 'tableInsertRowBelow' },
        { id: 'tableInsertColumnLeft', labelKey: 'office.word.table.insertColumnLeft', sep: true, icon: 'tableInsertColumnLeft' },
        { id: 'tableInsertColumnRight', labelKey: 'office.word.table.insertColumnRight', icon: 'tableInsertColumnRight' },
        { id: 'tableDeleteRow', labelKey: 'office.word.table.deleteRow', sep: true, icon: 'tableDeleteRow' },
        { id: 'tableDeleteColumn', labelKey: 'office.word.table.deleteColumn', icon: 'tableDeleteColumn' },
        { id: 'tableDelete', labelKey: 'office.word.table.deleteTable', icon: 'tableDelete' },
        { id: 'tableMergeCells', labelKey: 'office.word.table.mergeCells', sep: true, icon: 'tableMergeCells' },
        { id: 'tableSplitCells', labelKey: 'office.word.table.splitCells', icon: 'tableSplitCells' },
        { id: 'tableSplit', labelKey: 'office.word.table.splitTable', icon: 'tableSplit' },
        { id: 'tableProperties', labelKey: 'office.word.table.properties', sep: true, icon: 'tableProperties' },
        { id: 'tableHeaderRow', labelKey: 'office.word.table.headerRow', sep: true, icon: 'tableHeaderRow' },
        { id: 'tableCellTop', labelKey: 'office.word.table.cellTop', icon: 'tableCellTop' },
        { id: 'tableCellCenter', labelKey: 'office.word.table.cellCenter', icon: 'tableCellCenter' },
        { id: 'tableCellBottom', labelKey: 'office.word.table.cellBottom', icon: 'tableCellBottom' },
      ];
    }
    return [
      { id: 'cut', labelKey: 'office.rb.cut', icon: 'cut', shortcut: 'Ctrl+X' },
      { id: 'copy', labelKey: 'office.rb.copy', icon: 'copy', shortcut: 'Ctrl+C' },
      { id: 'paste', labelKey: 'office.rb.paste', icon: 'paste', shortcut: 'Ctrl+V' },
      { id: 'pastePlain', labelKey: 'office.word.pastePlain', icon: 'pastePlain' },
      { id: 'newComment', labelKey: 'office.rb.newComment', sep: true, icon: 'newComment', shortcut: 'Ctrl+Alt+M' },
      { id: 'link', labelKey: 'office.word.link', icon: 'link', shortcut: 'Ctrl+K' },
      { id: 'bold', labelKey: 'office.word.bold', sep: true, icon: 'bold', shortcut: 'Ctrl+B' },
      { id: 'italic', labelKey: 'office.word.italic', icon: 'italic', shortcut: 'Ctrl+I' },
      { id: 'underline', labelKey: 'office.word.underline', icon: 'underline', shortcut: 'Ctrl+U' },
      { id: 'bullets', labelKey: 'office.word.list.bullet', sep: true, icon: 'bullets' },
      { id: 'numbering', labelKey: 'office.word.list.number', icon: 'numbering' },
      { id: 'indentDec', labelKey: 'office.rb.indentDec', sep: true, icon: 'indentDec' },
      { id: 'indentInc', labelKey: 'office.rb.indentInc', icon: 'indentInc' },
      { id: 'alignLeft', labelKey: 'office.word.align.left', sep: true, icon: 'alignLeft' },
      { id: 'alignCenter', labelKey: 'office.word.align.center', icon: 'alignCenter' },
      { id: 'alignRight', labelKey: 'office.word.align.right', icon: 'alignRight' },
      { id: 'paragraphOptions', labelKey: 'office.rb.paragraphOptions', sep: true, icon: 'paragraphOptions' },
      { id: 'style', labelKey: 'office.word.style', icon: 'stylePicker' },
      { id: 'clearFormat', labelKey: 'office.word.clearFormat', sep: true, icon: 'clearFormat' },
      { id: 'selectAll', labelKey: 'office.rb.selectAll', icon: 'selectAll', shortcut: 'Ctrl+A' },
    ];
  });
  /** Table under the caret, for Word's contextual Table tab. */
  readonly activeWordTable = signal<number | null>(null);
  readonly activeWordTableRow = signal(0);
  readonly activeWordTableCell = signal(0);
  readonly activeWordCellParagraph = signal<{ blockIndex: number; row: number; cell: number; paragraphIndex: number } | null>(null);
  readonly activeWordCellSelection = signal<{ blockIndex: number; row: number; cell: number; paragraphIndex: number; start: number; end: number } | null>(null);
  readonly pendingRunFormat = signal<RunFormatInput | null>(null);
  readonly activeCommentThreadId = signal<number | null>(null);
  readonly commentedParagraphSet = computed(() => new Set(this.comments().map((c) => c.paragraphIndex).filter((n) => n >= 0)));
  private wordComposing = false;
  private wordKeepTrailingBlock = false;
  /** Cell run picked with the mouse, for Merge/Split Cells. */
  readonly wordCellSelection = signal<{ block: number; row: number; cell: number; row2: number; cell2: number } | null>(null);
  private wordCellDragAnchor: { block: number; row: number; cell: number } | null = null;
  private wordPointerDownPt: { x: number; y: number } | null = null;
  readonly splitCellsOpen = signal(false);
  readonly splitCellRows = signal(1);
  readonly splitCellColumns = signal(1);
  readonly wordPainter = signal<WordPainter | null>(null);
  readonly wordClipboardStatus = signal<string | null>(null);
  isEmptyWordParagraph(paragraph: WordParagraph): boolean {
    return !paragraph.runs.some((r) => Boolean(
      (r.text && r.text.length > 0)
      || r.imagePath || r.videoUrl || r.textBox || r.pageBreak || r.columnBreak
      || r.chart || r.equation || r.noteRef || r.smartArt || r.group || r.mergeField || r.mergeRule,
    ));
  }

  private mergeRunWithPending(base: WordRun | null): WordRun | null {
    const pending = this.pendingRunFormat();
    if (!pending) return base;
    if (pending.clear) {
      return { text: '', font: pending.font, sizePt: pending.sizePt };
    }
    const merged: WordRun = { ...(base ?? { text: '' }) };
    if (pending.bold !== undefined) merged.bold = pending.bold;
    if (pending.italic !== undefined) merged.italic = pending.italic;
    if (pending.underline !== undefined) merged.underline = pending.underline;
    if (pending.underlineStyle !== undefined) merged.underlineStyle = pending.underlineStyle;
    if (pending.strike !== undefined) merged.strike = pending.strike;
    if (pending.dstrike !== undefined) merged.dstrike = pending.dstrike;
    if (pending.caps !== undefined) merged.caps = pending.caps;
    if (pending.smallCaps !== undefined) merged.smallCaps = pending.smallCaps;
    if (pending.font !== undefined) merged.font = pending.font;
    if (pending.sizePt !== undefined) merged.sizePt = pending.sizePt;
    if (pending.color !== undefined) merged.color = pending.color;
    if (pending.highlight !== undefined) merged.highlight = pending.highlight === 'none' ? undefined : pending.highlight;
    if (pending.shading !== undefined) merged.shading = pending.shading || undefined;
    if (pending.vertAlign !== undefined) merged.vertAlign = pending.vertAlign || undefined;
    return merged;
  }

  readonly selectedWordRun = computed(() => {
    this.wordRenderKey();
    const cellSel = this.activeWordCellParagraph();
    if (cellSel) {
      const blk = this.word()?.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (cellP) {
        const range = this.activeWordCellSelection();
        const collapsedCell = !range || range.end <= range.start;
        const pos = !collapsedCell && range.blockIndex === cellSel.blockIndex && range.row === cellSel.row
          && range.cell === cellSel.cell && range.paragraphIndex === cellSel.paragraphIndex ? range.start : (range?.start ?? 0);
        let found: WordRun | null = null;
        let off = 0;
        for (const run of cellP.runs) {
          if (run.imagePath || run.videoUrl || run.pageBreak || !run.text) continue;
          const end = off + run.text.length;
          if (pos >= off && (collapsedCell ? pos <= end : pos < end)) { found = run; break; }
          off = end;
        }
        if (!found) {
          const textRuns = cellP.runs.filter((run) => run.text && !run.imagePath && !run.videoUrl && !run.pageBreak);
          found = (pos >= off ? textRuns[textRuns.length - 1] : textRuns[0]) ?? null;
        }
        return collapsedCell ? this.mergeRunWithPending(found) : found;
      }
    }
    const selection = this.wordSelection();
    const caret = this.wordCaretOffset();
    const index = selection?.paragraphIndex ?? this.selectedParagraph();
    if (index === null) return null;
    const block = this.word()?.blocks[index];
    if (block?.kind !== 'paragraph') return null;
    const collapsed = !selection || selection.end <= selection.start;
    const start = selection?.start ?? (caret?.paragraphIndex === index ? caret.offset : 0);
    let found: WordRun | null = null;
    let offset = 0;
    for (const run of block.paragraph.runs) {
      if (run.imagePath || run.videoUrl || run.pageBreak || !run.text) continue;
      const end = offset + run.text.length;
      if (start >= offset && (collapsed ? start <= end : start < end)) { found = run; break; }
      offset = end;
    }
    if (!found) {
      const textRuns = block.paragraph.runs.filter((run) => run.text && !run.imagePath && !run.videoUrl && !run.pageBreak);
      found = (start >= offset ? textRuns[textRuns.length - 1] : textRuns[0]) ?? null;
    }
    return collapsed ? this.mergeRunWithPending(found) : found;
  });
  readonly selectedWordParagraph = computed(() => {
    this.wordRenderKey();
    const cellSel = this.activeWordCellParagraph();
    if (cellSel) {
      const blk = this.word()?.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (cellP) return cellP;
    }
    const index = this.selectedParagraph();
    if (index === null) return null;
    const block = this.word()?.blocks[index];
    return block?.kind === 'paragraph' ? block.paragraph : null;
  });
  readonly currentWordStyle = computed<WordStyle>(() => {
    this.wordRenderKey();
    const style = this.selectedWordParagraph()?.style ?? 'Normal';
    return this.wordStyleOptions.some((option) => option.value === style) ? style as WordStyle : 'Normal';
  });
  readonly wordFindMatches = computed<WordFindMatch[]>(() => {
    this.wordRenderKey();
    return findWordMatches(this.word() ?? [], this.findQuery(), {
      matchCase: this.findMatchCase(),
      wholeWord: this.findWholeWord(),
    });
  });
  readonly wordFindBlocks = computed(() => new Set(this.wordFindMatches().map((match) => match.blockIndex)));
  readonly currentFindBlock = computed(() => this.wordFindMatches()[this.findIndex()]?.blockIndex ?? -1);
  private wordUndoStack: WordSnapshot[] = [];
  private wordRedoStack: WordSnapshot[] = [];
  readonly wordHistoryTick = signal(0);
  readonly canUndoWord = computed(() => {
    this.wordHistoryTick();
    return this.wordUndoStack.length > 0;
  });
  readonly canRedoWord = computed(() => {
    this.wordHistoryTick();
    return this.wordRedoStack.length > 0;
  });
  readonly notesPanelOpen = signal(false);
  readonly wordNotes = signal<WordNotes | null>(null);
  readonly notesTick = signal(0);
  readonly wordNoteDraft = signal('');
  readonly noteKind = signal<NoteKind>('footnote');
  readonly footnotes = computed(() => { this.notesTick(); return this.wordNotes()?.footnotes ?? []; });
  readonly endnotes = computed(() => { this.notesTick(); return this.wordNotes()?.endnotes ?? []; });
  readonly noteFormat = computed(() => this.wordNotes()?.footnoteFormat ?? 'decimal');
  readonly endnoteFormat = computed(() => this.wordNotes()?.endnoteFormat ?? 'decimal');
  readonly citationsOpen = signal(false);
  readonly mailMergeOpen = signal(false);
  readonly mailMerge = signal<MailMergeState>(emptyMailMergeState());
  readonly mergeFieldDraft = signal('');
  readonly mergeRuleKind = signal<'next' | 'if'>('next');
  readonly mergeRuleField = signal('');
  readonly mergeRuleOperator = signal<'=' | '<>' | '>' | '<' | '>=' | '<='>('=');
  readonly mergeRuleValue = signal('');
  readonly mergeRuleTrue = signal('');
  readonly mergeRuleFalse = signal('');
  readonly mergeFind = signal('');
  readonly mergeMessage = signal<string | null>(null);
  readonly mergePanelMode = signal<'main' | 'rules' | 'match' | 'start'>('main');
  /** Wizard step of the Mail Merge pane (1 start, 2 recipients, 3 fields, 4 preview/finish). */
  readonly mergeStep = signal<1 | 2 | 3 | 4>(1);
  readonly mergeSteps: ReadonlyArray<{ id: 1 | 2 | 3 | 4; labelKey: string }> = [
    { id: 1, labelKey: 'office.mailMerge.step.start' },
    { id: 2, labelKey: 'office.mailMerge.step.recipients' },
    { id: 3, labelKey: 'office.mailMerge.step.fields' },
    { id: 4, labelKey: 'office.mailMerge.step.preview' },
  ];
  readonly indexOpen = signal(false);
  readonly indexTerm = signal('');
  readonly paragraphOptionsOpen = signal(false);
  readonly emojiOpen = signal(false);
  readonly commentsRead = signal<Set<number>>(new Set());
  readonly wordEmojis = [
    { char: '😀', labelKey: 'office.emoji.smile' },
    { char: '❤️', labelKey: 'office.emoji.heart' },
    { char: '👍', labelKey: 'office.emoji.thumb' },
    { char: '⭐', labelKey: 'office.emoji.star' },
    { char: '🎉', labelKey: 'office.emoji.party' },
    { char: '✅', labelKey: 'office.emoji.check' },
  ] as const;
  readonly selectedWordFloats = signal<WordRun[]>([]);
  readonly selectedWordInline = signal<WordRun | null>(null);
  readonly selectedWordObject = computed<WordRun | null>(() =>
    this.selectedWordInline() ?? this.selectedWordFloats()[0] ?? null);
  readonly activeWordObjectTab = computed<'picture' | null>(() => {
    const run = this.selectedWordObject();
    // Word for the web only raises a contextual "Picture" tab for images; a
    // selected shape shows no tab (its actions live in the right-click menu).
    if (run?.imagePath) return 'picture';
    return null;
  });
  readonly altTextOpen = signal(false);
  readonly altTextDraft = signal('');
  readonly objectSizeOpen = signal(false);
  readonly wordLockAspect = signal(true);
  readonly pictureCropLeft = signal(0);
  readonly pictureCropTop = signal(0);
  readonly pictureCropRight = signal(0);
  readonly pictureCropBottom = signal(0);
  /** Word's account Settings panel is service-bound; the plugin mirrors its layout. */
  readonly settingsOpen = signal(false);
  readonly rulerUnit = signal<'cm' | 'in'>('in');
  readonly autoSaveDraft = signal(true);
  readonly draftRecoveryOpen = signal(false);
  readonly drafts = signal<OfficeDraftRecord[]>([]);
  readonly draftsBusy = signal(false);
  readonly ribbonAutoAdjust = signal(false);
  readonly proofingLanguage = signal<string | null>(null);
  readonly proofingLanguages: Array<{ code: string; label: string }> = [
    { code: 'vi', label: 'Tiếng Việt' },
    { code: 'en-US', label: 'English (US)' },
    { code: 'en-GB', label: 'English (UK)' },
    { code: 'fr-FR', label: 'Français' },
    { code: 'de-DE', label: 'Deutsch' },
    { code: 'es-ES', label: 'Español' },
    { code: 'ja-JP', label: '日本語' },
    { code: 'ko-KR', label: '한국어' },
    { code: 'zh-CN', label: '中文' },
  ];
  readonly supportedUiLangs: Array<{ code: string; label: string }> = [
    { code: 'vi', label: 'Tiếng Việt' },
    { code: 'en', label: 'English' },
    { code: 'ja', label: '日本語' },
    { code: 'ko', label: '한국어' },
    { code: 'zh-CN', label: '中文' },
    { code: 'fr', label: 'Français' },
    { code: 'de', label: 'Deutsch' },
    { code: 'es', label: 'Español' },
    { code: 'th', label: 'ไทย' },
    { code: 'id', label: 'Bahasa Indonesia' },
    { code: 'pt-BR', label: 'Português' },
    { code: 'ru', label: 'Русский' },
    { code: 'ar', label: 'العربية' },
  ];
  readonly currentUiLang = computed(() => this.i18n.currentLang());
  readonly officeRulerUnitOptions = computed<SelectOption[]>(() => [
    { value: 'cm', label: this.i18n.t('office.settings.unitCm') },
    { value: 'in', label: this.i18n.t('office.settings.unitIn') },
  ]);
  readonly officeRibbonModeOptions = computed<SelectOption[]>(() => [
    { value: 'single', label: this.i18n.t('office.word.ribbonSingleLine') },
    { value: 'classic', label: this.i18n.t('office.word.ribbonClassic') },
    { value: 'tabs', label: this.i18n.t('office.word.showRibbonTabs') },
  ]);
  readonly officeUiLangOptions = computed<SelectOption[]>(() =>
    this.supportedUiLangs.map((lang) => ({ value: lang.code, label: lang.label })),
  );
  readonly officeShareSubjectTypeOptions = computed<SelectOption[]>(() => [
    { value: 'USER', label: this.i18n.t('office.share.subjectType.user') },
    { value: 'ROLE', label: this.i18n.t('office.share.subjectType.role') },
  ]);
  readonly officeSharePermissionOptions = computed<SelectOption[]>(() => [
    { value: 'READ', label: this.i18n.t('office.share.permission.read') },
    { value: 'WRITE', label: this.i18n.t('office.share.permission.write') },
  ]);
  readonly officeShareFilterOptions = computed<SelectOption[]>(() => [
    { value: 'all', label: this.i18n.t('office.table.filter.all') },
    { value: 'READ', label: this.i18n.t('office.share.permission.read') },
    { value: 'WRITE', label: this.i18n.t('office.share.permission.write') },
  ]);
  readonly officeErpTypeFilterOptions = computed<SelectOption[]>(() => [
    { value: 'all', label: this.i18n.t('office.table.filter.all') },
    { value: 'WORD', label: 'Word' },
    { value: 'EXCEL', label: 'Excel' },
    { value: 'PPT', label: 'PowerPoint' },
    { value: 'PDF', label: 'PDF' },
  ]);
  readonly officeRecentTypeFilterOptions = computed<SelectOption[]>(() => [
    { value: 'all', label: this.i18n.t('office.table.filter.all') },
    { value: 'word', label: 'Word' },
    { value: 'excel', label: 'Excel' },
    { value: 'ppt', label: 'PowerPoint' },
    { value: 'pdf', label: 'PDF' },
  ]);
  readonly officePageSizeOptions = computed<SelectOption[]>(() => [
    { value: '10', label: '10' },
    { value: '25', label: '25' },
    { value: '50', label: '50' },
  ]);
  readonly officeGenSelectOptions1 = computed<SelectOption[]>(() => [
    { value: 'cellIs', label: this.i18n.t('office.cf.cellIs') },
    { value: 'containsText', label: this.i18n.t('office.cf.containsText') },
    { value: 'duplicateValues', label: this.i18n.t('office.cf.duplicateValues') },
    { value: 'uniqueValues', label: this.i18n.t('office.cf.uniqueValues') },
    { value: 'top10', label: this.i18n.t('office.cf.top10') },
    { value: 'aboveAverage', label: this.i18n.t('office.cf.aboveAverage') },
    { value: 'dataBar', label: this.i18n.t('office.cf.dataBar') },
    { value: 'colorScale', label: this.i18n.t('office.cf.colorScale') },
    { value: 'iconSet', label: this.i18n.t('office.cf.iconSet') }
  ]);
  readonly officeGenSelectOptions2 = computed<SelectOption[]>(() => [
    { value: 'r-y-g', label: 'Red - Yellow - Green' },
    { value: 'g-y-r', label: 'Green - Yellow - Red' },
    { value: 'r-g', label: 'Red - Green' },
    { value: 'b-w-r', label: 'Blue - White - Red' }
  ]);
  readonly officeGenSelectOptions3 = computed<SelectOption[]>(() => [
    { value: '3TrafficLights', label: '3 Traffic Lights' },
    { value: '3Arrows', label: '3 Arrows' },
    { value: '3Flags', label: '3 Flags' },
    { value: '3Symbols', label: '3 Symbols' }
  ]);
  readonly officeGenSelectOptions4 = computed<SelectOption[]>(() => [
    { value: 'any', label: this.i18n.t('office.dv.any') },
    { value: 'whole', label: this.i18n.t('office.dv.whole') },
    { value: 'decimal', label: this.i18n.t('office.dv.decimal') },
    { value: 'list', label: this.i18n.t('office.dv.list') },
    { value: 'date', label: this.i18n.t('office.dv.date') },
    { value: 'time', label: this.i18n.t('office.dv.time') },
    { value: 'textLength', label: this.i18n.t('office.dv.textLength') },
    { value: 'custom', label: this.i18n.t('office.dv.custom') }
  ]);
  readonly officeGenSelectOptions5 = computed<SelectOption[]>(() => [
    { value: 'between', label: 'between' },
    { value: 'notBetween', label: 'notBetween' },
    { value: 'equal', label: 'equal' },
    { value: 'notEqual', label: 'notEqual' },
    { value: 'greaterThan', label: 'greaterThan' },
    { value: 'lessThan', label: 'lessThan' },
    { value: 'greaterThanOrEqual', label: 'greaterThanOrEqual' },
    { value: 'lessThanOrEqual', label: 'lessThanOrEqual' }
  ]);
  readonly officeGenSelectOptions6 = computed<SelectOption[]>(() => [
    { value: 'stop', label: this.i18n.t('office.dv.errorStyleStop') },
    { value: 'warning', label: this.i18n.t('office.dv.errorStyleWarning') },
    { value: 'information', label: this.i18n.t('office.dv.errorStyleInfo') }
  ]);
  readonly officeGenSelectOptions7 = computed<SelectOption[]>(() => [
    { value: 'continuous', label: this.i18n.t('office.word.restart.continuous') },
    { value: 'eachSect', label: this.i18n.t('office.word.restart.eachSect') },
    { value: 'eachPage', label: this.i18n.t('office.word.restart.eachPage') }
  ]);
  readonly officeGenSelectOptions8 = computed<SelectOption[]>(() => [
    { value: 'book', label: this.i18n.t('office.word.citation.book') },
    { value: 'journalArticle', label: this.i18n.t('office.word.citation.journalArticle') },
    { value: 'website', label: this.i18n.t('office.word.citation.website') },
    { value: 'report', label: this.i18n.t('office.word.citation.report') }
  ]);
  readonly officeGenSelectOptions9 = computed<SelectOption[]>(() => [
    { value: 'letters', label: this.i18n.t('office.mailMerge.letters') },
    { value: 'envelopes', label: this.i18n.t('office.mailMerge.envelopes') },
    { value: 'labels', label: this.i18n.t('office.mailMerge.labels') }
  ]);
  readonly officeGenSelectOptions10 = computed<SelectOption[]>(() => [
    { value: 'next', label: this.i18n.t('office.mailMerge.ruleNext') },
    { value: 'if', label: this.i18n.t('office.mailMerge.ruleIf') }
  ]);
  readonly officeGenSelectOptions11 = computed<SelectOption[]>(() => [
    { value: '=', label: '=' },
    { value: '<>', label: '&lt;&gt;' },
    { value: '&gt;', label: '&gt;' },
    { value: '&lt;', label: '&lt;' },
    { value: '&gt;=', label: '&gt;=' },
    { value: '&lt;=', label: '&lt;=' }
  ]);
  readonly officeGenSelectOptions12 = computed<SelectOption[]>(() => [
    { value: 'fraction', label: this.i18n.t('office.word.equation.fraction') },
    { value: 'sqrt', label: this.i18n.t('office.word.equation.sqrt') },
    { value: 'superscript', label: this.i18n.t('office.word.equation.superscript') },
    { value: 'subscript', label: this.i18n.t('office.word.equation.subscript') },
    { value: 'sum', label: this.i18n.t('office.word.equation.sum') },
    { value: 'integral', label: this.i18n.t('office.word.equation.integral') },
    { value: 'matrix', label: this.i18n.t('office.word.equation.matrix') },
    { value: 'linear', label: this.i18n.t('office.word.equation.linear') }
  ]);
  readonly officeGenSelectOptions13 = computed<SelectOption[]>(() => [
    { value: 'solid', label: this.i18n.t('office.word.lineStyle.solid') },
    { value: 'dashed', label: this.i18n.t('office.word.lineStyle.dashed') },
    { value: 'dotted', label: this.i18n.t('office.word.lineStyle.dotted') }
  ]);
  readonly officeGenSelectOptions14 = computed<SelectOption[]>(() => [
    { value: '16:9', label: '16:9' },
    { value: '4:3', label: '4:3' }
  ]);
  readonly officeGenSelectOptions15 = computed<SelectOption[]>(() => [
    { value: 'A4', label: this.i18n.t('office.word.pageSize.a4') },
    { value: 'Letter', label: this.i18n.t('office.word.pageSize.letter') }
  ]);
  readonly officeGenSelectOptions16 = computed<SelectOption[]>(() => [
    { value: 'portrait', label: this.i18n.t('office.word.portrait') },
    { value: 'landscape', label: this.i18n.t('office.word.landscape') }
  ]);
  readonly officeGenSelectOptions17 = computed<SelectOption[]>(() => [
    { value: 'normal', label: this.i18n.t('office.word.margin.normal') },
    { value: 'narrow', label: this.i18n.t('office.word.margin.narrow') },
    { value: 'wide', label: this.i18n.t('office.word.margin.wide') },
    { value: 'custom', label: this.i18n.t('office.word.margin.custom') }
  ]);
  readonly officeGenSelectOptions18 = computed<SelectOption[]>(() => [
    { value: 'none', label: this.i18n.t('office.word.hyphenation.none') },
    { value: 'automatic', label: this.i18n.t('office.word.hyphenation.automatic') }
  ]);
  readonly officeGenSelectOptions19 = computed<SelectOption[]>(() => [
    { value: 'bar', label: this.i18n.t('office.rb.chart.bar') },
    { value: 'line', label: this.i18n.t('office.rb.chart.line') },
    { value: 'pie', label: this.i18n.t('office.rb.chart.pie') }
  ]);
  readonly officeGenSelectOptions20 = computed<SelectOption[]>(() => [
    { value: 'figure', label: this.i18n.t('office.rb.caption.figure') },
    { value: 'table', label: this.i18n.t('office.rb.caption.table') }
  ]);
  readonly officeGenSelectOptions21 = computed<SelectOption[]>(() => [
    { value: 'single', label: this.i18n.t('office.word.border.single') },
    { value: 'double', label: this.i18n.t('office.word.border.double') },
    { value: 'dashed', label: this.i18n.t('office.word.border.dashed') },
    { value: 'none', label: this.i18n.t('office.word.border.none') }
  ]);
  readonly officeGenSelectOptions22 = computed<SelectOption[]>(() => [
    { value: 'off', label: this.i18n.t('office.word.lineNumbers.off') },
    { value: 'continuous', label: this.i18n.t('office.word.lineNumbers.continuous') },
    { value: 'newPage', label: this.i18n.t('office.word.lineNumbers.newPage') },
    { value: 'newSection', label: this.i18n.t('office.word.lineNumbers.newSection') }
  ]);
  readonly officeGenSelectOptions23 = computed<SelectOption[]>(() => [
    { value: '1', label: '1.0' },
    { value: '1.15', label: '1.15' },
    { value: '1.5', label: '1.5' },
    { value: '2', label: '2.0' }
  ]);
  readonly fpMenuOpen = signal(false);

  openWordSettings(): void {
    if (this.settingsOpen()) {
      this.settingsOpen.set(false);
      return;
    }
    this.activePopover.set(null);
    this.closeRightWordPanels('settings');
    this.settingsOpen.set(true);
  }

  setRulerUnit(unit: 'cm' | 'in'): void {
    this.rulerUnit.set(unit);
    this.scheduleRulerAlign();
  }

  setUiLanguage(lang: string): void {
    this.i18n.setLanguage(lang as Parameters<I18nService['setLanguage']>[0]);
  }

  setProofingLanguage(code: string): void {
    this.proofingLanguage.set(code);
    this.spellIssueTick.update((v) => v + 1);
  }

  toggleAutoSaveDraft(enabled: boolean): void {
    this.autoSaveDraft.set(enabled);
    if (!enabled) {
      try { localStorage.removeItem(OFFICE_DRAFT_KEY); } catch { /* ignore */ }
    } else {
      this.saveLocalDraftSnapshot();
    }
  }

  toggleRibbonAutoAdjust(enabled: boolean): void {
    this.ribbonAutoAdjust.set(enabled);
    if (enabled) this.ribbonPreAutoMode = this.ribbonMode();
    else this.ribbonMode.set(this.ribbonPreAutoMode);
    this.applyAutoAdjustRibbon();
  }

  private applyAutoAdjustRibbon(): void {
    if (!this.ribbonAutoAdjust()) return;
    if (typeof window === 'undefined') return;
    if (window.innerWidth < 1100) {
      if (this.ribbonMode() === 'classic') this.ribbonMode.set('single');
    } else if (this.ribbonMode() !== this.ribbonPreAutoMode) {
      this.ribbonMode.set(this.ribbonPreAutoMode);
    }
  }

  /** Word's Crop mode: edge handles over the selected picture. */
  readonly pictureCropMode = signal(false);
  /** Docked Format Picture pane (Word's Crop Options target). */
  readonly formatPictureOpen = signal(false);
  readonly formatPictureTransparency = signal(0);
  readonly formatPictureRotation = signal(0);
  /** Live a:srcRect while a handle is being dragged (not yet written to OOXML). */
  readonly pictureCropDraft = signal<{ left: number; top: number; right: number; bottom: number } | null>(null);
  readonly pictureCropHandles: PictureCropHandle[] = ['nw', 'n', 'ne', 'w', 'e', 'sw', 's', 'se'];
  private pictureCropDrag: {
    run: WordRun; handle: PictureCropHandle;
    startX: number; startY: number; width: number; height: number;
    crop: { left: number; top: number; right: number; bottom: number };
  } | null = null;
  readonly objectWidthDraft = signal(0);
  readonly objectHeightDraft = signal(0);
  readonly shapeFillOpen = signal(false);
  readonly shapeFillDraft = signal('#EAF1FB');
  readonly shapeOutlineOpen = signal(false);
  readonly shapeOutlineDraft = signal('#8EAADB');
  readonly arrangePanel = signal<'position' | 'wrap' | 'align' | 'rotate' | 'selection' | null>(null);
  readonly inlineFloatSplits = signal<Map<number, { run: WordRun; runIndex: number; offset: number }>>(new Map());
  readonly floatX = signal(0);
  readonly floatY = signal(0);
  readonly indexEntries = computed<IndexEntry[]>(() => {
    this.wordRenderKey();
    const word = this.word();
    return word ? parseIndexEntries(word) : [];
  });
  readonly indexDisplay = computed(() => {
    this.wordRenderKey();
    const pages = this.wordPages();
    return this.indexEntries().map((entry) => ({
      term: entry.term,
      page: Math.max(0, pageOfBlock(pages, entry.blockIndex) + 1),
    }));
  });
  readonly mergeRecipients = computed(() => {
    const state = this.mailMerge();
    const query = this.mergeFind().trim().toLowerCase();
    return state.recipients
      .map((record, index) => ({ record, index }))
      .filter(({ record }) => !query || Object.values(record).some((value) => value.toLowerCase().includes(query)));
  });
  readonly sources = signal<CitationSource[]>([]);
  readonly citationType = signal<CitationSource['type']>('book');
  readonly citationAuthor = signal('');
  readonly citationTitle = signal('');
  readonly citationYear = signal('');
  readonly citationPublisher = signal('');
  readonly tocOpen = signal(false);
  readonly bookmarks = signal<WordBookmark[]>([]);
  readonly bookmarkName = signal('');
  readonly tocList = signal<ReturnType<typeof tocEntries>>([]);
  readonly equationOpen = signal(false);
  readonly equations = signal<WordEquation[]>([]);
  readonly equationKind = signal<EquationKind>('fraction');
  readonly editingEquation = signal<WordEquation | null>(null);
  readonly mathQuickSymbols = ['±', '×', '÷', '≤', '≥', '≠', '∞', 'π', 'α', 'β', '∑', '∫', '√'];
  readonly equationNumerator = signal('a');
  readonly equationDenominator = signal('b');
  readonly equationBase = signal('x');
  readonly equationExponent = signal('2');
  readonly equationSubscript = signal('i');
  readonly equationText = signal('x + y = z');
  readonly inkOpen = signal(false);
  readonly inkStrokes = signal<InkStroke[]>([]);
  readonly inkColor = signal('#dc2626');
  readonly inkWidth = signal(2);
  readonly inkStyle = signal<'pen' | 'highlighter'>('pen');
  readonly inkLineStyle = signal<'solid' | 'dashed' | 'dotted'>('solid');
  readonly inkTool = signal<'pen' | 'eraser' | 'lasso'>('pen');
  readonly inkInputMode = signal<'any' | 'touch' | 'mouse'>('any');
  readonly inkEraserSize = signal(12);
  readonly inkFavorite = signal<{ color: string; width: number; style: 'pen' | 'highlighter'; lineStyle: 'solid' | 'dashed' | 'dotted' } | null>(readInkFavorite());
  readonly selectedInkIds = signal<string[]>([]);
  private inkLassoStart: InkPoint | null = null;
  readonly inkHidden = signal(false);
  readonly inkPreview = signal<InkStroke | null>(null);
  readonly inkPage = signal(0);
  private inkPoints: InkPoint[] = [];
  readonly markupMode = signal<MarkupMode>('all');
  readonly revisionTick = signal(0);
  readonly wordRenderKey = signal(0);
  readonly selectedShapeId = signal<string | null>(null);
  readonly transitionType = signal<PptTransitionType>('fade');
  readonly transitionDuration = signal(500);
  readonly animationEffect = signal<PptAnimationEffect>('fade');
  readonly animationTrigger = signal<'click' | 'after'>('click');
  readonly pptEffectsOpen = signal(false);
  readonly pptEffectStatus = signal<string | null>(null);
  readonly pptNotesOpen = signal(false);
  readonly pptNotesDraft = signal('');
  readonly pptCommentsOpen = signal(false);
  readonly pptCommentDraft = signal('');
  readonly pptCommentIndex = signal(0);
  readonly pptSetupOpen = signal(false);
  readonly pptBackground = signal('#ffffff');
  readonly pptSize = signal<'16:9' | '4:3'>('16:9');
  readonly pptTick = signal(0);
  readonly slideComments = computed(() => {
    this.pptTick();
    return this.currentSlide()?.comments ?? [];
  });
  readonly currentPptComment = computed(() => this.slideComments()[this.pptCommentIndex()] ?? null);
  readonly smartArtOpen = signal(false);
  readonly smartArtShape = signal<PptShape | null>(null);
  readonly smartArtDraft = signal<string[]>([]);
  private mediaUrls = new Map<string, string>();
  private wordMediaUrls = new Map<string, string>();
  readonly slideAnimations = computed(() => {
    const slides = this.doc()?.ppt?.slides ?? [];
    const index = Math.min(this.selectedSlide(), Math.max(slides.length - 1, 0));
    return slides[index]?.animations ?? [];
  });
  readonly presenting = signal(false);

  readonly tabs = computed<RibbonTab[]>(() => {
    const app = this.app();
    if (!app) return [];
    const base = app === 'word'
      ? [...WORD_WEB_BASE_TABS]
      : [...APP_TABS[app]];
    if (app === 'word') {
      // The web ribbon mirrors Word's tab set (Home → Help) including Draw, Design
      // and Mailings; contextual tabs follow the current selection like Word 365.
      if (this.activeWordObjectTab()) base.splice(2, 0, this.activeWordObjectTab()!);
      if (this.activeWordTable() !== null) base.splice(2, 0, 'table');
    }
    return base;
  });

  /** Word labels the contextual table tab simply "Table", Excel labels layout "Page Layout". */
  tabLabelKey(tab: RibbonTab): string {
    if (tab === 'table') return 'office.ribbon.table';
    if (tab === 'layout' && this.app() === 'excel') return 'office.ribbon.pageLayout';
    return `office.ribbon.${tab}`;
  }

  readonly wordRibbonGroups = computed(() => {
    const raw = this.activeTab();
    // Unknown ids (a stale ?tab= bookmark, or another app's tab) fall back to Home.
    const tab = WORD_WEB_BASE_TABS.includes(raw) || raw === 'table' || raw === this.activeWordObjectTab()
      ? raw
      : 'home';
    // Word's classic ribbon is the tall, captioned layout for every tab; the Table
    // Design tab always uses it. Every other tab follows the ribbon display mode.
    if (this.ribbonMode() === 'classic' || tab === 'table') return wordClassicGroups(tab as WordRibbonTabId);
    return wordSingleLineGroups(tab as WordRibbonTabId);
  });

  /** True only for base tabs and Picture in single-line mode; the Table tab is tall. */
  readonly ribbonSingleLayout = computed(() =>
    this.ribbonMode() === 'single' && this.activeTab() !== 'table');

  /** Word's ribbon groups stack their buttons in fixed rows (Font 2, Paragraph 3). */
  ribbonRows(group: WordRibbonGroup): WordRibbonItem[][] {
    if (this.ribbonMode() === 'single' || !group.items.some((item) => item.row)) return [group.items];
    const rows = new Map<number, WordRibbonItem[]>();
    for (const item of group.items) {
      const row = item.row ?? 1;
      const bucket = rows.get(row) ?? [];
      bucket.push(item);
      rows.set(row, bucket);
    }
    return [...rows.entries()].sort((a, b) => a[0] - b[0]).map(([, items]) => items);
  }

  /**
   * Word's classic ribbon lays a command group out column-major (a large button or
   * three small rows per 74 px column). Groups that declare `row` numbers keep their
   * authored rows; galleries and the single-line ribbon keep their own flow.
   */
  ribbonRowFlow(group: WordRibbonGroup): boolean {
    if (this.ribbonMode() === 'single') return false;
    if (RIBBON_FLOW_EXCLUDED_GROUPS.has(group.id)) return false;
    return !group.items.some((item) => item.row);
  }

  /** Word 365 Alt+Q searches every Ribbon command plus the File menu actions. */
  private officeCommandEntries(): OfficeCommandEntry[] {
    const app = this.app();
    if (!app) return [];
    const entries: OfficeCommandEntry[] = [];
    if (app === 'word') {
      entries.push(
        { id: 'undo', labelKey: 'office.word.undo', groupKey: 'office.rb.group.undo', tab: 'home' },
        { id: 'redo', labelKey: 'office.word.redo', groupKey: 'office.rb.group.undo', tab: 'home' },
      );
      for (const tab of WORD_RIBBON) {
        for (const group of tab.groups) {
          for (const item of group.items) {
            if (item.disabled) continue;
            if (item.control && !['fontColor', 'highlight', 'shading', 'style', 'spacing', 'margins', 'orientation', 'pageSize', 'columns', 'zoom'].includes(item.control)) {
              continue;
            }
            entries.push({ id: item.id, labelKey: item.labelKey, groupKey: group.labelKey, tab: tab.id as RibbonTab });
          }
        }
      }
    }
    if (app === 'excel') {
      entries.push(
        { id: 'excel.undo', labelKey: 'office.word.undo', groupKey: 'office.word.undo', tab: 'home' },
        { id: 'excel.redo', labelKey: 'office.word.redo', groupKey: 'office.word.undo', tab: 'home' },
        { id: 'excel.cut', labelKey: 'office.rb.cut', groupKey: 'office.excel.clipboard', tab: 'home' },
        { id: 'excel.copy', labelKey: 'office.rb.copy', groupKey: 'office.excel.clipboard', tab: 'home' },
        { id: 'excel.paste', labelKey: 'office.rb.paste', groupKey: 'office.excel.clipboard', tab: 'home' },
        { id: 'excel.bold', labelKey: 'office.rb.bold', groupKey: 'office.rb.group.font', tab: 'home' },
        { id: 'excel.italic', labelKey: 'office.rb.italic', groupKey: 'office.rb.group.font', tab: 'home' },
        { id: 'excel.underline', labelKey: 'office.rb.underline', groupKey: 'office.rb.group.font', tab: 'home' },
        { id: 'excel.merge', labelKey: 'office.excel.mergeCenter', groupKey: 'office.excel.alignment', tab: 'home' },
        { id: 'excel.wrap', labelKey: 'office.excel.wrap', groupKey: 'office.excel.alignment', tab: 'home' },
        { id: 'excel.autoSum', labelKey: 'office.excel.autoSum', groupKey: 'office.rb.group.editing', tab: 'home' },
        { id: 'excel.sortAsc', labelKey: 'office.excel.sortAsc', groupKey: 'office.excel.sortFilter', tab: 'data' },
        { id: 'excel.sortDesc', labelKey: 'office.excel.sortDesc', groupKey: 'office.excel.sortFilter', tab: 'data' },
        { id: 'excel.filter', labelKey: 'office.excel.applyFilter', groupKey: 'office.excel.sortFilter', tab: 'data' },
        { id: 'excel.freeze', labelKey: 'office.excel.freezeMenu', groupKey: 'office.rb.group.views', tab: 'view' },
        { id: 'excel.chart', labelKey: 'office.ribbon.chart', groupKey: 'office.rb.group.illustrations', tab: 'insert' },
        { id: 'excel.pivot', labelKey: 'office.ribbon.pivot', groupKey: 'office.rb.group.tables', tab: 'insert' },
        { id: 'excel.table', labelKey: 'office.excel.formatAsTable', groupKey: 'office.excel.styles', tab: 'home' },
        { id: 'excel.cf', labelKey: 'office.excel.conditionalFormatting', groupKey: 'office.excel.styles', tab: 'home' },
        { id: 'excel.dv', labelKey: 'office.ribbon.dv', groupKey: 'office.excel.dataTools', tab: 'data' },
        { id: 'excel.format', labelKey: 'office.excel.formatCell', groupKey: 'office.excel.cells', tab: 'home' },
        { id: 'excel.data', labelKey: 'office.excel.findSelect', groupKey: 'office.excel.dataTools', tab: 'data' },
        { id: 'excel.comments', labelKey: 'office.excel.showComments', groupKey: 'office.ribbon.review', tab: 'review' },
        { id: 'excel.stats', labelKey: 'office.excel.stats.title', groupKey: 'office.excel.stats.title', tab: 'review' },
        { id: 'excel.showFormulas', labelKey: 'office.excel.showFormulas', groupKey: 'office.ribbon.formulas', tab: 'formulas' },
        { id: 'excel.tracePrecedents', labelKey: 'office.excel.tracePrecedents', groupKey: 'office.excel.formulaAuditing', tab: 'formulas' },
        { id: 'excel.traceDependents', labelKey: 'office.excel.traceDependents', groupKey: 'office.excel.formulaAuditing', tab: 'formulas' },
        { id: 'excel.removeArrows', labelKey: 'office.excel.removeArrows', groupKey: 'office.excel.formulaAuditing', tab: 'formulas' },
        { id: 'excel.fillDown', labelKey: 'office.excel.fillDown', groupKey: 'office.rb.group.editing', tab: 'home' },
        { id: 'excel.fillRight', labelKey: 'office.excel.fillRight', groupKey: 'office.rb.group.editing', tab: 'home' },
        { id: 'excel.gridlines', labelKey: 'office.excel.gridlines', groupKey: 'office.rb.group.show', tab: 'view' },
        { id: 'excel.headings', labelKey: 'office.excel.headings', groupKey: 'office.rb.group.show', tab: 'view' },
        { id: 'excel.darkMode', labelKey: 'office.rb.switchBackground', groupKey: 'office.rb.group.views', tab: 'view' },
      );
    }
    if (app === 'ppt') {
      entries.push(
        { id: 'ppt.undo', labelKey: 'office.rb.undo', groupKey: 'office.rb.group.undo', tab: 'home' },
        { id: 'ppt.redo', labelKey: 'office.rb.redo', groupKey: 'office.rb.group.undo', tab: 'home' },
        { id: 'ppt.newSlide', labelKey: 'office.ppt.addSlide', groupKey: 'office.ppt.group.slides', tab: 'home' },
        { id: 'ppt.layouts', labelKey: 'office.ppt.panel.layouts', groupKey: 'office.ppt.group.slides', tab: 'home' },
        { id: 'ppt.textbox', labelKey: 'office.ppt.textBox', groupKey: 'office.ppt.group.insert', tab: 'home' },
        { id: 'ppt.design', labelKey: 'office.ppt.panel.design', groupKey: 'office.ppt.group.themes', tab: 'design' },
        { id: 'ppt.effects', labelKey: 'office.ppt.effects', groupKey: 'office.ppt.group.transitions', tab: 'transitions' },
        { id: 'ppt.present', labelKey: 'office.action.present', groupKey: 'office.ppt.group.slideshow', tab: 'slideshow' },
        { id: 'ppt.sorter', labelKey: 'office.ppt.sorter', groupKey: 'office.rb.group.views', tab: 'view' },
        { id: 'ppt.master', labelKey: 'office.ppt.masterView', groupKey: 'office.rb.group.views', tab: 'view' },
        { id: 'ppt.find', labelKey: 'office.rb.find', groupKey: 'office.rb.group.editing', tab: 'home' },
        { id: 'ppt.comments', labelKey: 'office.ppt.comments', groupKey: 'office.ppt.group.review', tab: 'review' },
        { id: 'ppt.notes', labelKey: 'office.ppt.notes', groupKey: 'office.rb.group.show', tab: 'view' },
        { id: 'ppt.darkMode', labelKey: 'office.rb.switchBackground', groupKey: 'office.rb.group.views', tab: 'view' },
      );
    }
    entries.push(
      { id: 'file.new', labelKey: app === 'excel' ? 'office.menu.newExcel' : app === 'ppt' ? 'office.menu.newPpt' : 'office.menu.newWord', groupKey: 'office.menu.file' },
      { id: 'file.open', labelKey: 'office.menu.open', groupKey: 'office.menu.file' },
      { id: 'file.save', labelKey: 'office.menu.save', groupKey: 'office.menu.file' },
      { id: 'file.export', labelKey: 'office.menu.export', groupKey: 'office.menu.file' },
      ...(app === 'excel'
        ? [{ id: 'file.exportCsv', labelKey: 'office.excel.export.csv', groupKey: 'office.menu.file' }]
        : [
            { id: 'file.exportPdf', labelKey: 'office.menu.exportPdf', groupKey: 'office.menu.file' },
            { id: 'file.exportPdfComments', labelKey: 'office.word.export.pdfComments', groupKey: 'office.menu.file' },
            { id: 'file.exportOdt', labelKey: 'office.word.export.odt', groupKey: 'office.menu.file' },
            { id: 'file.exportMarkdown', labelKey: 'office.menu.exportMarkdown', groupKey: 'office.menu.file' },
          ]),
      { id: 'file.print', labelKey: 'office.menu.print', groupKey: 'office.menu.file' },
      { id: 'file.rename', labelKey: 'office.menu.rename', groupKey: 'office.menu.file' },
      { id: 'file.share', labelKey: 'office.menu.share', groupKey: 'office.menu.file' },
      { id: 'file.info', labelKey: 'office.menu.info', groupKey: 'office.menu.file' },
    );
    return entries;
  }

  readonly commandSearchEntries = computed<OfficeCommandEntry[]>(() => {
    const query = this.commandSearchQuery().trim().toLowerCase();
    const entries = this.officeCommandEntries();
    if (!query) return entries.slice(0, 8);
    const scored: Array<{ entry: OfficeCommandEntry; score: number }> = [];
    for (const entry of entries) {
      const label = this.i18n.t(entry.labelKey).toLowerCase();
      const group = entry.groupKey ? this.i18n.t(entry.groupKey).toLowerCase() : '';
      const score = label === query ? 0
        : label.startsWith(query) ? 1
          : label.includes(query) ? 2
            : entry.id.toLowerCase().includes(query) ? 3
              : group.includes(query) ? 4 : -1;
      if (score >= 0) scored.push({ entry, score });
    }
    // Word ranks label hits above matches that only come from the ribbon group.
    return scored.sort((a, b) => a.score - b.score
      || this.i18n.t(a.entry.labelKey).localeCompare(this.i18n.t(b.entry.labelKey)))
      .slice(0, 10).map((item) => item.entry);
  });

  openCommandSearch(): void {
    if (!this.commandSearchOpen()) this.toggleCommandSearch(true);
  }

  toggleCommandSearch(force?: boolean): void {
    const open = force ?? !this.commandSearchOpen();
    this.commandSearchOpen.set(open);
    if (!open) {
      this.commandSearchInput?.nativeElement.blur();
      return;
    }
    this.commandSearchQuery.set('');
    this.commandSearchIndex.set(0);
    setTimeout(() => this.commandSearchInput?.nativeElement.focus(), 0);
  }

  onCommandSearchInput(event: Event): void {
    if (!this.commandSearchOpen()) this.commandSearchOpen.set(true);
    this.commandSearchQuery.set((event.target as HTMLInputElement).value);
    this.commandSearchIndex.set(0);
  }

  onCommandSearchKeydown(event: KeyboardEvent): void {
    const results = this.commandSearchEntries();
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      this.commandSearchIndex.update((index) => (results.length ? (index + 1) % results.length : 0));
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      this.commandSearchIndex.update((index) => (results.length ? (index - 1 + results.length) % results.length : 0));
    } else if (event.key === 'Enter') {
      event.preventDefault();
      const entry = results[this.commandSearchIndex()];
      if (entry) this.runCommandEntry(entry);
    } else if (event.key === 'Escape') {
      event.preventDefault();
      this.toggleCommandSearch(false);
    }
  }

  runCommandEntry(entry: OfficeCommandEntry): void {
    this.commandSearchOpen.set(false);
    this.commandSearchQuery.set('');
    if (entry.id.startsWith('file.')) {
      switch (entry.id) {
        case 'file.new': this.newDocument(this.app() === 'excel' ? 'excel' : this.app() === 'ppt' ? 'ppt' : 'word'); break;
        case 'file.open': this.pickFile(); break;
        case 'file.save': void this.save(); break;
        case 'file.export': void this.exportOriginal(); break;
        case 'file.exportCsv': this.exportExcelCsv(); break;
        case 'file.exportPdf': void this.exportPdf(false); break;
        case 'file.exportPdfComments': void this.exportPdf(true); break;
        case 'file.exportOdt': void this.exportOdt(); break;
        case 'file.exportMarkdown': this.exportMarkdown(); break;
        case 'file.rename': this.startRenameTitle(); break;
        case 'file.print': this.print(); break;
        case 'file.share': this.openShareAction(); break;
        case 'file.info': this.toggleInfo(); break;
        default: break;
      }
      return;
    }
    if (entry.id.startsWith('excel.')) {
      if (entry.tab) this.setTab(entry.tab);
      switch (entry.id) {
        case 'excel.undo': this.undoExcel(); break;
        case 'excel.redo': this.redoExcel(); break;
        case 'excel.cut': this.cutExcelSelection(); break;
        case 'excel.copy': this.copyExcelSelection(); break;
        case 'excel.paste': void this.pasteExcelSelection(); break;
        case 'excel.bold': this.applyExcelFormat({ bold: !this.selectedExcelStyle().bold }); break;
        case 'excel.italic': this.applyExcelFormat({ italic: !this.selectedExcelStyle().italic }); break;
        case 'excel.underline': this.applyExcelFormat({ underline: !this.selectedExcelStyle().underline }); break;
        case 'excel.merge': this.mergeExcelRange(); break;
        case 'excel.wrap': this.toggleExcelWrap(); break;
        case 'excel.autoSum': this.autoSumExcel(); break;
        case 'excel.sortAsc': this.sortExcel(true); break;
        case 'excel.sortDesc': this.sortExcel(false); break;
        case 'excel.filter': this.applyExcelFilter(); break;
        case 'excel.freeze': this.toggleFreezePane(); break;
        case 'excel.chart': this.toggleChart(); break;
        case 'excel.pivot': this.togglePivot(); break;
        case 'excel.table': this.toggleTable(); break;
        case 'excel.cf': this.toggleCf(); break;
        case 'excel.dv': this.toggleDv(); break;
        case 'excel.format': this.toggleExcelFormat(); break;
        case 'excel.data': this.toggleExcelData(); break;
        case 'excel.comments': this.toggleExcelComments(); break;
        case 'excel.stats': this.toggleExcelStats(); break;
        case 'excel.showFormulas': this.toggleExcelShowFormulas(); break;
        case 'excel.tracePrecedents': this.traceExcelPrecedents(); break;
        case 'excel.traceDependents': this.traceExcelDependents(); break;
        case 'excel.removeArrows': this.clearExcelTraceArrows(); break;
        case 'excel.fillDown': this.fillExcelDown(); break;
        case 'excel.fillRight': this.fillExcelRight(); break;
        case 'excel.gridlines': this.excelShowGridLines.set(!this.excelShowGridLines()); this.drawGrid(); break;
        case 'excel.headings': this.excelShowHeadings.set(!this.excelShowHeadings()); this.drawGrid(); break;
        case 'excel.darkMode': this.toggleWordDark(); break;
        default: break;
      }
      return;
    }
    if (entry.id.startsWith('ppt.')) {
      if (entry.tab) this.setTab(entry.tab);
      switch (entry.id) {
        case 'ppt.undo': this.undoPpt(); break;
        case 'ppt.redo': this.redoPpt(); break;
        case 'ppt.newSlide': this.addPptSlide(); break;
        case 'ppt.layouts': this.togglePptPanel('layouts'); break;
        case 'ppt.textbox': void this.handlePptInsertObject({ kind: 'shape', shapeType: 'textbox' }); break;
        case 'ppt.design': this.togglePptPanel('design'); break;
        case 'ppt.effects': this.togglePptPanel('effects'); break;
        case 'ppt.present': void this.present(0); break;
        case 'ppt.sorter': this.pptViewMode.set('sorter'); break;
        case 'ppt.master': this.pptViewMode.set('master'); break;
        case 'ppt.find': this.togglePptPanel('find'); break;
        case 'ppt.comments': this.togglePptPanel('comments'); break;
        case 'ppt.notes': this.onPptNotesToggle(); break;
        case 'ppt.darkMode': this.toggleWordDark(); break;
        default: break;
      }
      return;
    }
    // Word web has no Shape tab, so a shape command from Alt+Q must not try to
    // switch to it (it would show groups with no selected tab).
    if (entry.tab && entry.tab !== 'shape') this.setTab(entry.tab);
    this.runWordCommand(entry.id);
  }

  commandEntryIcon(entry: OfficeCommandEntry): SafeHtml {
    if (WORD_COMMAND_ICONS[entry.id]) return this.iconHtml(entry.id);
    switch (entry.id) {
      case 'excel.undo': return this.iconHtml('undo');
      case 'excel.redo': return this.iconHtml('redo');
      case 'excel.cut': return this.iconHtml('cut');
      case 'excel.copy': return this.iconHtml('copy');
      case 'excel.paste': return this.iconHtml('paste');
      case 'excel.bold': return this.iconHtml('bold');
      case 'excel.italic': return this.iconHtml('italic');
      case 'excel.underline': return this.iconHtml('underline');
      case 'excel.merge': return this.uiIcon('merge_cells');
      case 'excel.wrap': return this.uiIcon('wrapText');
      case 'excel.autoSum': return this.uiIcon('auto_sum');
      case 'excel.sortAsc':
      case 'excel.sortDesc': return this.uiIcon('sortParagraphs');
      case 'excel.filter': return this.uiIcon('filter');
      case 'excel.freeze': return this.uiIcon('freeze_pane');
      case 'excel.chart': return this.uiIcon('chart');
      case 'excel.pivot': return this.uiIcon('pivot_table');
      case 'excel.table': return this.uiIcon('format_as_table');
      case 'excel.cf': return this.uiIcon('conditional_format');
      case 'excel.dv': return this.uiIcon('restrictEditing');
      case 'excel.format': return this.uiIcon('settings');
      case 'excel.data': return this.uiIcon('filterComments');
      case 'excel.comments': return this.uiIcon('comment_multiple');
      case 'excel.stats': return this.uiIcon('workbook_stats');
      case 'excel.showFormulas': return this.uiIcon('insert_function');
      case 'excel.tracePrecedents': return this.uiIcon('trace_precedents');
      case 'excel.traceDependents': return this.uiIcon('trace_dependents');
      case 'excel.removeArrows': return this.uiIcon('remove_arrows');
      case 'excel.fillDown':
      case 'excel.fillRight': return this.uiIcon('arrow_down');
      case 'excel.gridlines':
      case 'excel.headings': return this.uiIcon('table');
      case 'excel.darkMode': return this.uiIcon('switchBackground');
      case 'ppt.undo': return this.iconHtml('undo');
      case 'ppt.redo': return this.iconHtml('redo');
      case 'ppt.newSlide': return this.uiIcon('document_add');
      case 'ppt.layouts': return this.uiIcon('table');
      case 'ppt.textbox': return this.uiIcon('edit');
      case 'ppt.design': return this.uiIcon('settings');
      case 'ppt.effects': return this.uiIcon('chevron_right');
      case 'ppt.present': return this.uiIcon('fullscreen');
      case 'ppt.sorter': return this.uiIcon('table');
      case 'ppt.master': return this.uiIcon('settings');
      case 'ppt.find': return this.uiIcon('find');
      case 'ppt.comments': return this.uiIcon('comment_multiple');
      case 'ppt.notes': return this.uiIcon('document_text');
      case 'ppt.darkMode': return this.uiIcon('switchBackground');
      case 'file.new': return this.uiIcon('document_add');
      case 'file.open': return this.uiIcon('folder_open');
      case 'file.save': return this.uiIcon('save');
      case 'file.export':
      case 'file.exportCsv': return this.uiIcon('arrow_export_ltr');
      case 'file.exportPdf': return this.uiIcon('document_pdf');
      case 'file.exportPdfComments': return this.uiIcon('comment_multiple');
      case 'file.exportOdt': return this.uiIcon('document_text');
      case 'file.exportMarkdown': return this.uiIcon('code_text');
      case 'file.print': return this.uiIcon('print');
      case 'file.rename': return this.uiIcon('rename');
      case 'file.share': return this.uiIcon('share');
      case 'file.info': return this.uiIcon('info');
      default: return this.uiIcon('search');
    }
  }

  readonly activeWordMode = computed<WordMode>(() =>
    this.readingView() ? 'viewing' : this.tracking() ? 'suggesting' : 'editing');

  readonly currentLanguageLabel = computed(() => {
    const names: Record<string, string> = {
      vi: 'Tiếng Việt', en: 'English', 'en-US': 'English (US)', 'en-GB': 'English (UK)',
      ar: 'العربية', de: 'Deutsch', 'de-DE': 'Deutsch', es: 'Español', 'es-ES': 'Español',
      fr: 'Français', 'fr-FR': 'Français', id: 'Bahasa Indonesia',
      ja: '日本語', 'ja-JP': '日本語', ko: '한국어', 'ko-KR': '한국어',
      'pt-BR': 'Português', ru: 'Русский', th: 'ไทย', 'zh-CN': '中文',
    };
    const lang = this.proofingLanguage() ?? this.i18n.currentLang();
    return names[lang] ?? lang;
  });

  private readonly wordStatsTick = signal(0);
  readonly wordStats = computed(() => {
    this.wordRenderKey();
    this.wordStatsTick();
    const word = this.word();
    const paragraphs = (word?.blocks ?? []).filter((block) => block.kind === 'paragraph');
    const characters = paragraphs.reduce((sum, block) =>
      sum + (block.kind === 'paragraph' ? acceptedText(block.paragraph).length : 0), 0);
    const charactersNoSpaces = paragraphs.reduce((sum, block) =>
      sum + (block.kind === 'paragraph' ? acceptedText(block.paragraph).replace(/\s+/g, '').length : 0), 0);
    const words = word?.wordCount ?? 0;
    return {
      words,
      characters,
      charactersNoSpaces,
      paragraphs: paragraphs.length,
      pages: Math.max(1, this.wordPages().length),
    };
  });

  private readonly paragraphHeights = new Map<number, number>();
  private readonly paragraphLines = new Map<number, { offsets: number[]; lineHeight: number; marginTop: number; marginBottom: number }>();
  private readonly tableRowHeights = new Map<number, number[]>();
  private readonly cellLines = new Map<string, { lineHeight: number; offsets: number[]; paragraphStarts?: number[] }>();
  private readonly rowFlow = new Map<number, CellContent[][]>();
  private wordRowFlowEnabled = false;
  // Word repeats the table header, so the row scale is calibrated with that
  // space included (1.162 keeps the bid document at Word's 546 pages after
  // multi-paragraph rows split like Word instead of overflowing the page).
  private wordRowFlowScale = 1;
  private wordStructureEdit = false;
  wordEditEnabled = true;
  private wordBreakHintsEnabled = false;
  private wordBreakGate = 0.85;
  readonly wordRowFloors = signal<Map<number, number[]> | null>(null);
  readonly wordRowPageStarts = signal<Map<number, Set<number>> | null>(null);
  readonly wordParagraphBreaks = signal<Map<number, number> | null>(null);
  readonly wordParagraphLines = signal<Map<number, number> | null>(null);
  readonly wordPageContentHeight = signal<Map<number, number> | null>(null);
  readonly wordParagraphStarts = signal<Set<number> | null>(null);
  private readonly paragraphSpacingCache = new Map<number, number>();
  private wordHintFloor = 0.2; private wordHintSlack = 44;
  private wordStoredBreakFloor = 0.6;
  private wordPageStartGate = 0.75;
  /** Below 640 px the page card fills the viewport instead of keeping Word's page width. */
  readonly narrowWordPage = signal(false);
  private measureScheduled = false;
  private wordMetricScale = WORD_METRIC_SCALE;
  private wordTableScale = 1;
  private wordContentOffset = 0;
  private wordTargetDisabled = false;
  private measureSignature = '';
  private measureAttempts = 0;
  private tocSyncKey = '';
  private inlineSplitPasses = 0;
  readonly wordHeightsTick = signal(0);
  readonly wordSettled = signal(false);
  readonly wordDomVersion = signal(0);
  readonly wordMeasureAttempts = signal(0);

  private buildWordPages(): WordPageModel[] {
    const blocks = this.word()?.blocks ?? [];
    const pageContentHeight = this.wordPageContentHeight() ?? undefined;
    const options = {
      paragraphs: this.paragraphHeights,
      tableRows: this.tableRowHeights,
      cellLines: this.cellLines,
      rowFlow: this.wordRowFlowEnabled ? this.rowFlow : undefined,
      paragraphLines: this.paragraphLines,
      storedBreaksValid: this.wordStoredBreaksValid,
      breakGate: this.wordBreakGate,
      hintFloor: this.wordHintFloor,
      hintSlack: this.wordHintSlack,
      storedBreakFloor: this.wordStoredBreakFloor,
      rowFloors: this.wordRowFloors() ?? undefined,
      rowPageStarts: this.wordRowPageStarts() ?? undefined,
      pageStartGate: this.wordPageStartGate,
      paragraphBreaks: this.wordParagraphBreaks() ?? undefined,
      pageContentHeight,
      paragraphStarts: this.wordParagraphStarts() ?? undefined,
      sectionHeights: this.wordSectionHeights(),
      sectionColumns: (this.word()?.sections ?? []).map((s) => Math.max(1, s.columns ?? 1)),
      contentHeight: this.wordContentHeight(),
      keepTrailingBlockIndex: this.wordKeepTrailingBlock && blocks.length > 0 && this.selectedParagraph() === blocks.length - 1
        ? blocks.length - 1 : undefined,
    };
    const base = paginateBlocks(blocks, options);
    const target = this.wordTargetDisabled || this.wordRowFlowEnabled
      || (this.word()?.sections?.length ?? 0) > 1 ? undefined : this.word()?.appPages;
    return (!target || target < 1 || Math.abs(base.length - target) > Math.max(6, base.length * 0.12))
      ? base
      : paginateToTarget(blocks, target, options);
  }

  readonly wordPages = computed<Array<WordPageModel & { domVer: number }>>(() => {
    const domVer = this.wordDomVersion();
    this.wordRenderKey();
    this.wordHeightsTick();
    return this.buildWordPages().map((page) => ({ ...page, domVer }));
  });

  readonly wordContentHeight = computed(() => {
    const sectionHeights = this.wordSectionHeights();
    if (sectionHeights?.length) return sectionHeights[0];
    const word = this.word();
    const margins = word?.pageMargins;
    const pageHeight = word?.pageSize.height ?? 1056;
    return Math.max(200, pageHeight - (margins?.top ?? 96) - (margins?.bottom ?? 96) - WORD_PAGE_BORDER_PX + this.wordContentOffset);
  });

  /**
   * Word's own line count for a calibrated paragraph: tighten the tracking just
   * enough that the text wraps into the same number of lines (the difference is
   * a sub-pixel advance, so a few hundredths of a px per character is enough).
   */
  wordParagraphLetterSpacing(index: number): number | null {
    const target = this.wordParagraphLines()?.get(index);
    if (!target) return null;
    const cached = this.paragraphSpacingCache.get(index);
    if (cached !== undefined) return cached || null;
    const block = this.word()?.blocks?.[index];
    const paragraph = block?.kind === 'paragraph' ? block.paragraph : null;
    if (!paragraph) return null;
    const text = (paragraph.runs ?? []).map((run) => run.text ?? '').join('');
    if (!text.trim()) return null;
    const lineHeight = Number(this.wordLineHeight(paragraph)) || 23;
    const width = this.wordPageWidth(this.wordPages()[0]) - this.wordPageMargin('left') - this.wordPageMargin('right');
    const probe = document.createElement('div');
    probe.style.cssText = 'position:fixed;left:-10000px;top:0;white-space:pre-wrap;visibility:hidden;margin:0;padding:0';
    probe.style.width = `${width}px`;
    probe.style.fontSize = `${this.wordParagraphFontPx(paragraph)}px`;
    probe.style.fontFamily = paragraph.fontFamily ?? 'Times New Roman';
    probe.style.lineHeight = `${lineHeight}px`;
    probe.textContent = text;
    document.body.appendChild(probe);
    const count = (): number => Math.max(1, Math.round(probe.getBoundingClientRect().height / lineHeight));
    let spacing = 0;
    for (let step = 1; step <= 10 && count() > target; step++) {
      spacing = -(step * 0.05);
      probe.style.letterSpacing = `${spacing}px`;
    }
    probe.remove();
    this.paragraphSpacingCache.set(index, spacing);
    return spacing || null;
  }

  wordPageMargin(side: 'top' | 'bottom' | 'left' | 'right', page?: WordPageModel): number {
    const section = this.word()?.sections?.[page?.sectionIndex ?? 0];
    // The page frame draws a 1 px border inside the 816 x 1056 box, so the
    // padding is 1 px smaller on each side to keep Word's text area
    // (660 x 894 px) exactly: body paragraphs then wrap like Word.
    const border = 1;
    if (section) return Math.max(0, Math.round(section.margins[side] / 15) - border);
    return Math.max(0, (this.word()?.pageMargins?.[side] ?? 96) - border);
  }

  /** Height of a header's images/table/text stack in CSS pixels. */
  private wordHeaderContentHeight(header: HeaderFooterRef | null): number {
    if (!header) return 0;
    const images = this.wordHeaderImages(header).reduce((sum, image) => sum + (image.height || 0), 0);
    const rows = header.tableRows?.length ?? 0;
    const textLines = header.lines?.filter((line) => line.text.trim()).length ?? (header.text?.trim() ? 1 : 0);
    const lines = rows ? rows * 18 : textLines * 18;
    return Math.max(18, images + lines + (images > 0 && lines > 0 ? 4 : 0));
  }

  /** Word pushes the body below the header when the header is taller than pgMar/@header. */
  wordPagePaddingTop(page: WordPageModel, pages?: WordPageModel[]): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    const top = this.wordPageMargin('top', page);
    if (!section) return top;
    const headerTop = Math.round((section.headerDistance ?? 720) / 15);
    const headerHeight = this.wordHeaderContentHeight(this.headerForPage(page, pages));
    return Math.max(top, headerTop + headerHeight);
  }

  wordHeaderTop(page: WordPageModel): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    return section ? Math.round((section.headerDistance ?? 720) / 15) : 26;
  }

  wordFooterBottom(page: WordPageModel): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    return section ? Math.round((section.footerDistance ?? 720) / 15) : 26;
  }

  readonly wordSectionHeights = computed<number[] | undefined>(() => {
    const word = this.word();
    if (!word?.sections?.length) return undefined;
    return word.sections.map((section) => Math.max(200,
      Math.round(section.pageHeight / 15)
      - Math.round(section.margins.top / 15)
      - Math.round(section.margins.bottom / 15)
      - WORD_PAGE_BORDER_PX
      + this.wordContentOffset));
  });

  wordPageWidth(page: WordPageModel): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    return section ? Math.round(section.pageWidth / 15) : (this.word()?.pageSize.width ?? 816);
  }

  wordPageHeight(page: WordPageModel): number {
    const section = this.word()?.sections?.[page.sectionIndex ?? 0];
    return section ? Math.round(section.pageHeight / 15) : (this.word()?.pageSize.height ?? 1056);
  }

  readonly wordPageCount = computed(() => this.wordPages().length);

  /** Word's status bar shows the scrolled or caret page, not always page 1. */
  readonly currentWordPage = computed(() => {
    const scrolled = this.scrolledWordPage();
    if (scrolled !== null) return Math.max(1, Math.min(scrolled, this.wordPageCount()));
    const block = this.selectedParagraph() ?? this.currentFindBlock();
    if (block === null || block < 0) return 1;
    return Math.max(1, Math.min(pageOfBlock(this.wordPages(), block) + 1, this.wordPageCount()));
  });

  wordRulerWidthPx(): number {
    const pages = this.wordPages();
    const page = pages[Math.max(0, Math.min(this.currentWordPage() - 1, pages.length - 1))];
    if (page) return this.wordPageWidth(page);
    const sec = this.word()?.sections?.[0];
    return sec ? Math.round(sec.pageWidth / 15) : (this.word()?.pageSize.width ?? 816);
  }

  wordRulerInches(): number[] {
    // Word labels inches across the page starting at the left margin; using the page
    // width (not the text width) keeps the trailing 7" label visible like Word web.
    const pagePx = Math.max(96, this.wordRulerWidthPx() - this.wordPageMargin('left'));
    const count = Math.max(1, Math.floor(pagePx / 96));
    return Array.from({ length: count }, (_, idx) => idx + 1);
  }

  wordRulerMarks(): Array<{ value: number; offsetPx: number }> {
    const unitPx = this.rulerUnit() === 'cm' ? 37.795275 : 96;
    const pagePx = Math.max(unitPx, this.wordRulerWidthPx() - this.wordPageMargin('left'));
    const count = Math.max(1, Math.floor(pagePx / unitPx));
    return Array.from({ length: count }, (_, idx) => ({
      value: idx + 1,
      offsetPx: Math.round((idx + 1) * unitPx),
    }));
  }

  wordCurrentIndentPx(): number {
    return this.wordPageMargin('left') + this.wordIndentPx(this.selectedWordParagraph()?.indent);
  }

  wordCurrentFirstIndentPx(): number {
    const p = this.selectedWordParagraph();
    const base = this.wordCurrentIndentPx();
    if (p?.firstLineIndent) return base + this.wordIndentPx(p.firstLineIndent);
    if (p?.hangingIndent) return Math.max(0, base - this.wordIndentPx(p.hangingIndent));
    return base;
  }

  wordCurrentRightIndentPx(): number {
    const width = this.wordRulerWidthPx();
    const rightMargin = this.wordPageMargin('right');
    return Math.max(this.wordPageMargin('left'), width - rightMargin - this.wordIndentPx(this.selectedWordParagraph()?.indentRight));
  }

  wordPageSnippet(page: WordPageModel): string {
    for (const item of page.items) {
      if (item.block.kind === 'paragraph') {
        const text = acceptedText(item.block.paragraph).replace(/\s+/g, ' ').trim();
        if (text) return text.slice(0, 72);
      } else {
        const firstCell = item.block.rows[item.rowStart ?? 0]?.[0]?.[0];
        const text = firstCell ? acceptedText(firstCell).replace(/\s+/g, ' ').trim() : '';
        if (text) return text.slice(0, 72);
      }
    }
    return '';
  }

  @HostListener('window:beforeunload', ['$event'])
  onBeforeUnload(event: BeforeUnloadEvent): void {
    if (!this.dirty()) return;
    event.preventDefault();
    event.returnValue = '';
  }

  ngOnDestroy(): void {
    this.stopImmersiveSpeech();
    this.rulerResizeObserver?.disconnect();
    this.ribbonResizeObserver?.disconnect();
    if (this.narrowQuery && this.narrowListener) {
      this.narrowQuery.removeEventListener('change', this.narrowListener);
    }
    if (this.windowResizeListener) {
      window.removeEventListener('resize', this.windowResizeListener);
    }
    if (this.ribbonMeasureTimer) { clearTimeout(this.ribbonMeasureTimer); this.ribbonMeasureTimer = null; }
    if (this.autoAdjustTimer) { clearTimeout(this.autoAdjustTimer); this.autoAdjustTimer = null; }
    if (this.typingSyncTimer) { clearTimeout(this.typingSyncTimer); this.typingSyncTimer = null; }
    if (this.typingUndoTimer) { clearTimeout(this.typingUndoTimer); this.typingUndoTimer = null; }
    if (this.legacyToastTimer) { clearTimeout(this.legacyToastTimer); this.legacyToastTimer = null; }
    this.revokePdf();
    this.revokeMedia();
  }

  private ensureRulerResizeObserver(): void {
    if (this.rulerResizeObserver || typeof ResizeObserver === 'undefined') return;
    const col = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-canvas-col');
    const stage = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-stage');
    if (!col && !stage) return;
    this.rulerResizeObserver = new ResizeObserver(() => this.syncWordRulerAlign());
    if (col) this.rulerResizeObserver.observe(col);
    if (stage) this.rulerResizeObserver.observe(stage);
  }

  scheduleRulerAlign(): void {
    requestAnimationFrame(() => {
      this.ensureRulerResizeObserver();
      this.syncWordRulerAlign();
      requestAnimationFrame(() => this.syncWordRulerAlign());
    });
  }

  /**
   * Mobile page fit (BUG-251). The page keeps Word's 816 px text column and is
   * scaled down with the `--op-word-fit` variable (CSS `zoom`), so margins,
   * indents, tables and header/footer insets stay identical to print instead of
   * being re-flowed into a narrow column.
   */
  private syncWordPageFit(): void {
    const host = this.hostRef?.nativeElement as HTMLElement | undefined;
    const stage = host?.querySelector<HTMLElement>('.op-word-stage') ?? null;
    if (!stage) return;
    const page = stage.querySelector<HTMLElement>('.op-word-page');
    if (!page || stage.classList.contains('op-word-web')) {
      stage.style.removeProperty('--op-word-fit');
      return;
    }
    const available = stage.clientWidth - 12;
    // offsetWidth ignores the CSS zoom, so the ratio stays stable across calls.
    const pageWidth = page.offsetWidth || 816;
    if (available <= 0 || pageWidth <= 0) return;
    const fit = Math.min(1, Math.max(0.2, available / pageWidth));
    stage.style.setProperty('--op-word-fit', fit >= 0.999 ? '1' : fit.toFixed(4));
    this.wordPageFit.set(Number(fit.toFixed(4)));
  }

  private syncWordRulerAlign(): void {
    if (!this.rulerOpen() || this.app() !== 'word') {
      this.rulerLeftPx.set(null);
      return;
    }
    const bar = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-ruler-bar');
    const pages = this.hostRef.nativeElement.querySelectorAll<HTMLElement>('.op-word-page');
    const page = pages[Math.max(0, Math.min(this.currentWordPage() - 1, pages.length - 1))] ?? pages[0];
    if (!bar || !page) return;
    this.rulerLeftPx.set(Math.round(page.getBoundingClientRect().left - bar.getBoundingClientRect().left));
  }

  private objectTransformDrag: {
    mode: 'resize' | 'rotate' | 'move';
    run: WordRun;
    handle?: PictureCropHandle;
    startX: number;
    startY: number;
    origW: number;
    origH: number;
    origRotate: number;
    origFloatX: number;
    origFloatY: number;
    centerX: number;
    centerY: number;
  } | null = null;
  private tableResizeDrag: {
    kind: 'col' | 'row';
    blockIndex: number;
    index: number;
    startCoord: number;
    initialPx: number;
    lastPx: number;
    tableEl: HTMLTableElement;
  } | null = null;
  readonly tableResizeGuide = signal<{ kind: 'col' | 'row'; x: number; y: number; size: number } | null>(null);
  private lastHoverEdgeCell: HTMLElement | null = null;

  startObjectResizeDrag(event: PointerEvent, run: WordRun, handle: PictureCropHandle): void {
    if (this.wordLocked()) return;
    event.preventDefault();
    event.stopPropagation();
    this.pushWordHistory();
    this.objectTransformDrag = {
      mode: 'resize', run, handle, startX: event.clientX, startY: event.clientY,
      origW: this.floatWidth(run), origH: this.floatHeight(run),
      origRotate: run.float?.rotate ?? run.rotate ?? 0,
      origFloatX: run.float?.x ?? 0, origFloatY: run.float?.y ?? 0,
      centerX: 0, centerY: 0,
    };
  }

  startObjectRotateDrag(event: PointerEvent, run: WordRun): void {
    if (this.wordLocked()) return;
    event.preventDefault();
    event.stopPropagation();
    const frame = (event.currentTarget as HTMLElement).parentElement?.getBoundingClientRect();
    if (!frame) return;
    this.pushWordHistory();
    this.objectTransformDrag = {
      mode: 'rotate', run, startX: event.clientX, startY: event.clientY,
      origW: this.floatWidth(run), origH: this.floatHeight(run),
      origRotate: run.float?.rotate ?? run.rotate ?? 0,
      origFloatX: run.float?.x ?? 0, origFloatY: run.float?.y ?? 0,
      centerX: frame.left + frame.width / 2, centerY: frame.top + frame.height / 2,
    };
  }

  startFloatDrag(event: PointerEvent, run: WordRun): void {
    if (this.wordLocked() || !run.float) return;
    if ((event.target as HTMLElement)?.closest('.op-crop-handle, .op-rotate-handle')) return;
    if (event.button !== 0) return;
    this.pushWordHistory();
    this.objectTransformDrag = {
      mode: 'move', run, startX: event.clientX, startY: event.clientY,
      origW: this.floatWidth(run), origH: this.floatHeight(run),
      origRotate: run.float?.rotate ?? 0,
      origFloatX: run.float.x, origFloatY: run.float.y,
      centerX: 0, centerY: 0,
    };
  }

  editWordTextBox(run: WordRun, event: Event): void {
    if (this.wordLocked() || !run.textBox) return;
    event.stopPropagation();
    this.editingTextBox.set(run);
    this.textBoxInlineDraft.set(run.textBox.text);
  }

  commitWordTextBoxEdit(run: WordRun, next: string): void {
    if (this.editingTextBox() === run) this.editingTextBox.set(null);
    if (this.wordLocked() || !run.textBox || next === run.textBox.text) return;
    this.pushWordHistory();
    run.textBox.text = next;
    if (run.xmlNode) {
      const lines = next.split(/\r?\n/);
      const contents = descendants(run.xmlNode, 'w:txbxContent');
      if (contents.length) {
        const makeTxbxParagraph = (line: string): XmlNode => ({
          name: 'w:p',
          attrs: {},
          text: '',
          children: [{
            name: 'w:r',
            attrs: {},
            text: '',
            children: [{ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text: line, children: [] }],
          }],
        });
        for (const content of contents) {
          content.children = lines.map(makeTxbxParagraph);
        }
      } else {
        const tNodes = descendants(run.xmlNode, 'w:t');
        if (tNodes.length) {
          tNodes[0].text = next;
          for (let i = 1; i < tNodes.length; i++) tNodes[i].text = '';
        }
      }
    }
    this.afterWordFormatChange();
  }

  cancelWordTextBoxEdit(): void {
    this.editingTextBox.set(null);
  }

  wordParagraphTabs(): Array<{ posPx: number; align: 'left' | 'center' | 'right' | 'decimal'; leader?: 'none' | 'dot' | 'hyphen' | 'underscore' }> {
    return this.selectedWordParagraph()?.tabs ?? [];
  }

  cycleRulerTabStopType(): void {
    const order: Array<'left' | 'center' | 'right' | 'decimal'> = ['left', 'center', 'right', 'decimal'];
    const cur = this.activeTabStopType();
    this.activeTabStopType.set(order[(order.indexOf(cur) + 1) % order.length]);
  }

  onRulerTrackClick(event: MouseEvent): void {
    if (this.wordLocked()) return;
    if ((event.target as HTMLElement)?.closest('.op-ruler-drag, .op-word-ruler-tab')) return;
    const word = this.word();
    const idx = this.selectedParagraph();
    const el = event.currentTarget as HTMLElement | null;
    if (!word || idx === null || !el) return;
    const rect = el.getBoundingClientRect();
    const scale = Math.max(0.5, this.zoom() / 100);
    const leftMargin = this.wordPageMargin('left');
    const maxPx = this.wordRulerWidthPx() - this.wordPageMargin('right');
    const clickPx = (event.clientX - rect.left) / scale;
    if (clickPx <= leftMargin || clickPx >= maxPx) return;
    const snappedPos = Math.max(12, Math.round((clickPx - leftMargin) / 12) * 12);
    const existing = [...(this.selectedWordParagraph()?.tabs ?? [])];
    const dup = existing.findIndex((t) => Math.abs(t.posPx - snappedPos) <= 6);
    this.pushWordHistory();
    if (dup >= 0) existing[dup] = { posPx: snappedPos, align: this.activeTabStopType(), leader: existing[dup].leader ?? 'none' };
    else existing.push({ posPx: snappedPos, align: this.activeTabStopType(), leader: 'none' });
    if (applyParagraphFormat(word, idx, { tabs: existing })) this.afterWordFormatChange();
  }

  onRulerTabStopPointerDown(tabIndex: number, event: PointerEvent): void {
    if (this.wordLocked()) return;
    event.preventDefault();
    event.stopPropagation();
    const tabs = this.wordParagraphTabs();
    const tab = tabs[tabIndex];
    if (!tab) return;
    this.pushWordHistory();
    this.rulerDrag = {
      kind: 'tabStop',
      startX: event.clientX,
      startY: event.clientY,
      initialPx: tab.posPx,
      tabIndex,
    };
  }

  removeRulerTabStop(tabIndex: number, event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    if (this.wordLocked()) return;
    const word = this.word();
    const idx = this.selectedParagraph();
    if (!word || idx === null) return;
    const existing = [...this.wordParagraphTabs()];
    if (tabIndex < 0 || tabIndex >= existing.length) return;
    this.pushWordHistory();
    existing.splice(tabIndex, 1);
    if (applyParagraphFormat(word, idx, { tabs: existing.length ? existing : null })) this.afterWordFormatChange();
  }

  onRulerDragStart(kind: 'indent' | 'firstIndent' | 'indentRight' | 'marginLeft' | 'marginRight', event: PointerEvent): void {
    if (this.wordLocked() || !this.word()) return;
    event.preventDefault();
    event.stopPropagation();
    const p = this.selectedWordParagraph();
    const initialPx = kind === 'indent'
      ? this.wordIndentPx(p?.indent)
      : kind === 'firstIndent'
        ? this.wordIndentPx(p?.firstLineIndent)
        : kind === 'indentRight'
          ? this.wordIndentPx(p?.indentRight)
          : this.wordPageMargin(kind === 'marginLeft' ? 'left' : 'right');
    this.pushWordHistory();
    this.rulerDrag = { kind, startX: event.clientX, initialPx };
  }

  @HostListener('window:pointermove', ['$event'])
  onWindowPointerMove(event: PointerEvent): void {
    const floatDrag = this.excelFloatDrag;
    if (floatDrag) {
      const analysis = this.excelAnalysis();
      const obj = analysis.objects?.find((o) => o.id === floatDrag.id);
      if (obj) {
        const dx = Math.round(event.clientX - floatDrag.startX);
        const dy = Math.round(event.clientY - floatDrag.startY);
        if (floatDrag.mode === 'move') {
          obj.x = Math.max(0, floatDrag.origX + dx);
          obj.y = Math.max(0, floatDrag.origY + dy);
        } else {
          obj.width = Math.max(80, floatDrag.origW + dx);
          obj.height = Math.max(48, floatDrag.origH + dy);
        }
        this.excelTick.update((v) => v + 1);
      }
      return;
    }
    const tblDrag = this.tableResizeDrag;
    const activeWord = this.word();
    if (tblDrag && activeWord) {
      const scale = Math.max(0.5, this.zoom() / 100);
      const delta = ((tblDrag.kind === 'col' ? event.clientX : event.clientY) - tblDrag.startCoord) / scale;
      const nextPx = Math.max(24, Math.min(1000, Math.round(tblDrag.initialPx + delta)));
      tblDrag.lastPx = nextPx;
      const tblRect = tblDrag.tableEl.getBoundingClientRect();
      this.tableResizeGuide.set(tblDrag.kind === 'col'
        ? { kind: 'col', x: event.clientX, y: tblRect.top, size: tblRect.height }
        : { kind: 'row', x: tblRect.left, y: event.clientY, size: tblRect.width });
      const tblBlock = activeWord.blocks[tblDrag.blockIndex];
      if (tblBlock?.kind === 'table') {
        if (tblDrag.kind === 'col') {
          tblBlock.colWidthsPx ??= Array.from({ length: tblBlock.grid?.length ?? tblBlock.rows[0]?.length ?? 1 }, () => 100);
          tblBlock.colWidthsPx[tblDrag.index] = nextPx;
        } else {
          tblBlock.rowHeights ??= [];
          tblBlock.rowHeights[tblDrag.index] = nextPx;
        }
        this.wordRenderKey.update((v) => v + 1);
      }
      return;
    }
    const objDrag = this.objectTransformDrag;
    if (objDrag) {
      const scale = Math.max(0.5, this.zoom() / 100);
      if (objDrag.mode === 'move') {
        const nx = Math.max(0, Math.round(objDrag.origFloatX + (event.clientX - objDrag.startX) / scale));
        const ny = Math.max(0, Math.round(objDrag.origFloatY + (event.clientY - objDrag.startY) / scale));
        setFloatPosition(objDrag.run, nx, ny);
        this.floatX.set(nx);
        this.floatY.set(ny);
        this.wordRenderKey.update((v) => v + 1);
      } else if (objDrag.mode === 'rotate') {
        const deg = (Math.round((Math.atan2(event.clientY - objDrag.centerY, event.clientX - objDrag.centerX) * 180) / Math.PI + 90) + 360) % 360;
        if (objDrag.run.float) setFloatRotation(objDrag.run, deg);
        else setPictureRotation(objDrag.run, deg);
        this.wordRenderKey.update((v) => v + 1);
      } else if (objDrag.mode === 'resize') {
        const dx = (event.clientX - objDrag.startX) / scale;
        const dy = (event.clientY - objDrag.startY) / scale;
        const h = objDrag.handle ?? 'se';
        let rawW = objDrag.origW + (h.includes('w') ? -dx : h.includes('e') ? dx : 0);
        let rawH = objDrag.origH + (h.includes('n') ? -dy : h.includes('s') ? dy : 0);
        const lock = (this.wordLockAspect() || event.shiftKey) && objDrag.origW > 0 && objDrag.origH > 0;
        if (lock) {
          const ratio = objDrag.origW / objDrag.origH;
          if ((h.includes('w') || h.includes('e')) && (h.includes('n') || h.includes('s'))) {
            if (Math.abs(rawW - objDrag.origW) / objDrag.origW >= Math.abs(rawH - objDrag.origH) / objDrag.origH) {
              rawH = rawW / ratio;
            } else {
              rawW = rawH * ratio;
            }
          } else if (event.shiftKey && (h === 'w' || h === 'e')) {
            rawH = rawW / ratio;
          } else if (event.shiftKey && (h === 'n' || h === 's')) {
            rawW = rawH * ratio;
          }
        }
        const w = Math.max(16, Math.round(rawW));
        const ht = Math.max(16, Math.round(rawH));
        if (objDrag.run.float && (h.includes('w') || h.includes('n'))) {
          const nx = h.includes('w') ? Math.max(0, Math.round(objDrag.origFloatX + (objDrag.origW - w))) : objDrag.origFloatX;
          const ny = h.includes('n') ? Math.max(0, Math.round(objDrag.origFloatY + (objDrag.origH - ht))) : objDrag.origFloatY;
          setFloatPosition(objDrag.run, nx, ny);
          this.floatX.set(nx);
          this.floatY.set(ny);
        }
        resizeRunObject(objDrag.run, w, ht);
        this.wordRenderKey.update((v) => v + 1);
      }
      this.dirty.set(true);
      return;
    }
    const drag = this.rulerDrag;
    const word = this.word();
    if (!drag || !word) return;
    const scale = Math.max(0.5, this.zoom() / 100);
    const deltaPx = (event.clientX - drag.startX) / scale;
    if (drag.kind === 'tabStop') {
      const idx = this.selectedParagraph();
      const tabIdx = drag.tabIndex ?? -1;
      if (idx === null || tabIdx < 0) return;
      const existing = [...this.wordParagraphTabs()];
      const targetTab = existing[tabIdx];
      if (!targetTab) return;
      if (drag.startY !== undefined && Math.abs(event.clientY - drag.startY) > 24) {
        existing.splice(tabIdx, 1);
        this.rulerDrag = null;
        if (applyParagraphFormat(word, idx, { tabs: existing.length ? existing : null })) this.afterWordFormatChange();
        return;
      }
      const nextPos = Math.max(12, Math.min(624, Math.round((drag.initialPx + deltaPx) / 12) * 12));
      existing[tabIdx] = { ...targetTab, posPx: nextPos };
      if (applyParagraphFormat(word, idx, { tabs: existing })) this.afterWordFormatChange();
      return;
    }
    if (drag.kind === 'indent') {
      const idx = this.selectedParagraph();
      if (idx === null) return;
      const snappedPx = Math.max(0, Math.min(288, Math.round((drag.initialPx + deltaPx) / 12) * 12));
      if (applyParagraphFormat(word, idx, { indent: snappedPx * 15 })) this.afterWordFormatChange();
      return;
    }
    if (drag.kind === 'firstIndent') {
      const idx = this.selectedParagraph();
      if (idx === null) return;
      const snappedPx = Math.max(0, Math.min(144, Math.round((drag.initialPx + deltaPx) / 12) * 12));
      if (applyParagraphFormat(word, idx, { firstLineIndent: snappedPx > 0 ? snappedPx * 15 : null })) {
        this.afterWordFormatChange();
      }
      return;
    }
    if (drag.kind === 'indentRight') {
      const idx = this.selectedParagraph();
      if (idx === null) return;
      const snappedPx = Math.max(0, Math.min(288, Math.round((drag.initialPx - deltaPx) / 12) * 12));
      if (applyParagraphFormat(word, idx, { indentRight: snappedPx * 15 })) this.afterWordFormatChange();
      return;
    }
    const side = drag.kind === 'marginLeft' ? 'left' : 'right';
    const nextPx = drag.kind === 'marginLeft'
      ? Math.max(24, Math.min(240, Math.round(drag.initialPx + deltaPx)))
      : Math.max(24, Math.min(240, Math.round(drag.initialPx - deltaPx)));
    const secIdx = this.activeSectionIndex();
    const section = sectionAt(word, secIdx) ?? sectionAt(word, 0);
    const twips = nextPx * 15;
    if (section) {
      setPageSetup(section, { margins: { ...section.margins, [side]: twips } });
      this.loadLayout();
    } else if (word.pageMargins) {
      word.pageMargins[side] = nextPx;
    }
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  @HostListener('window:pointerup')
  onWindowPointerUp(): void {
    if (this.excelFloatDrag) {
      this.excelFloatDrag = null;
      const excel = this.doc()?.excel;
      if (excel) {
        saveAnalysis(excel, this.excelAnalysis());
        this.dirty.set(true);
      }
      return;
    }
    const tblDrag = this.tableResizeDrag;
    if (tblDrag) {
      this.tableResizeDrag = null;
      this.tableResizeGuide.set(null);
      const word = this.word();
      if (word) {
        if (tblDrag.kind === 'col') setTableColumnWidthPx(word, tblDrag.blockIndex, tblDrag.index, tblDrag.lastPx);
        else setTableRowHeightPx(word, tblDrag.blockIndex, tblDrag.index, tblDrag.lastPx);
        this.resetWordHeights();
        this.afterWordStructureChange();
      }
      return;
    }
    if (this.objectTransformDrag) {
      this.objectTransformDrag = null;
      this.afterWordFormatChange();
      this.scheduleWordMeasure(80);
      return;
    }
    if (!this.rulerDrag) return;
    const wasMargin = this.rulerDrag.kind === 'marginLeft' || this.rulerDrag.kind === 'marginRight';
    this.rulerDrag = null;
    if (wasMargin) {
      this.resetWordHeights();
      this.scheduleWordMeasure(80);
    }
    this.scheduleRulerAlign();
  }

  @HostListener('window:beforeunload', ['$event'])
  onWindowBeforeUnload(event: BeforeUnloadEvent): void {
    const active = typeof navigator === 'undefined' || !navigator.userActivation || navigator.userActivation.hasBeenActive;
    if (this.dirty() && active) {
      event.preventDefault();
      event.returnValue = '';
    }
  }

  onWordScroll(event: Event): void {
    const scroller = event.target as HTMLElement | null;
    if (!scroller) return;
    this.wordScrollLeft.set(scroller.scrollLeft);
    this.scheduleRulerAlign();
    const pages = scroller.querySelectorAll<HTMLElement>('.op-word-page');
    if (!pages.length) return;
    const probeY = scroller.getBoundingClientRect().top + scroller.clientHeight * 0.3;
    let activePage = 1;
    for (let i = 0; i < pages.length; i++) {
      const rect = pages[i].getBoundingClientRect();
      if (rect.top <= probeY) activePage = i + 1;
      if (rect.bottom >= probeY) break;
    }
    if (this.scrolledWordPage() !== activePage) {
      this.scrolledWordPage.set(activePage);
    }
  }

  onWordWheel(event: WheelEvent): void {
    if (!event.ctrlKey && !event.metaKey) return;
    event.preventDefault();
    this.zoomBy(event.deltaY < 0 ? 10 : -10);
  }

  readonly word = computed<WordDocument | null>(() => this.doc()?.word ?? null);
  /**
   * Labels Word draws from a style's numbering (`Heading 1` → "A", "B", …) or
   * list numbering (`numId` → "✓", "-", "1.1.", …).
   * The counter lives per abstract list, exactly like Word's outline numbering.
   */
  readonly wordNumberingLabels = computed<Map<number, string>>(() => {
    this.wordRenderKey();
    const labels = new Map<number, string>();
    const doc = this.word();
    const formats = doc?.numberingFormats;
    if (!doc || !formats) return labels;
    const counters = new Map<string, number[]>();
    const appliedOverrides = new Set<string>();
    doc.blocks.forEach((block, index) => {
      if (block.kind !== 'paragraph') return;
      const numbering = block.paragraph.numbering
        ?? (block.paragraph.listNumId
          ? { id: block.paragraph.listNumId, level: block.paragraph.listLevel ?? 0 }
          : undefined);
      if (!numbering) return;
      const format = formats.get(numbering.id);
      if (!format) return;
      const level = numbering.level;
      const levelFormat = format.levels.get(level);
      if (!levelFormat) return;
      if (levelFormat.format === 'bullet') {
        const bulletText = levelFormat.text.trim();
        if (bulletText) labels.set(index, bulletText);
        return;
      }
      const counts = counters.get(format.abstractId) ?? [];
      const overrideKey = `${numbering.id}:${level}`;
      if (levelFormat.hasStartOverride && !appliedOverrides.has(overrideKey)) {
        counts[level] = levelFormat.start;
        appliedOverrides.add(overrideKey);
      } else {
        counts[level] = (counts[level] ?? (levelFormat.start - 1)) + 1;
      }
      counts.length = level + 1;
      counters.set(format.abstractId, counts);
      const text = formatNumberingLabel(levelFormat, counts, format.levels);
      if (text) labels.set(index, text);
    });
    return labels;
  });

  wordCellNumberingLabel(paragraph: WordParagraph): string | null {
    const formats = this.word()?.numberingFormats;
    const numId = paragraph.numbering?.id ?? paragraph.listNumId;
    if (!formats || !numId) return null;
    const level = paragraph.numbering?.level ?? paragraph.listLevel ?? 0;
    const levelFormat = formats.get(numId)?.levels.get(level);
    if (!levelFormat || levelFormat.format !== 'bullet') return null;
    return levelFormat.text.trim() || null;
  }
  readonly wordBlocks = computed(() => {
    this.wordRenderKey();
    return [...(this.word()?.blocks ?? [])];
  });
  readonly excel = computed<ExcelDocument | null>(() => this.doc()?.excel ?? null);
  readonly ppt = computed<PptDocument | null>(() => this.doc()?.ppt ?? null);
  readonly pdfInfo = computed(() => this.doc()?.pdf ?? null);

  readonly currentSheet = computed(() => {
    const sheets = this.excel()?.sheets ?? [];
    return sheets[Math.min(this.selectedSheet(), Math.max(sheets.length - 1, 0))] ?? null;
  });

  readonly currentSlide = computed(() => {
    this.pptTick();
    const slides = this.ppt()?.slides ?? [];
    return slides[Math.min(this.selectedSlide(), Math.max(slides.length - 1, 0))] ?? null;
  });

  readonly stageWidth = 920;
  readonly stageHeight = computed(() => {
    const size = this.ppt();
    if (!size || !size.width) return 518;
    return Math.round((this.stageWidth * size.height) / size.width);
  });

  readonly statusCount = computed(() => {
    this.wordStatsTick();
    this.pptTick();
    const app = this.app();
    if (app === 'word') return this.word()?.wordCount ?? 0;
    if (app === 'excel') return this.excel()?.sheets.length ?? 0;
    if (app === 'ppt') return this.ppt()?.slides.length ?? 0;
    if (app === 'pdf') return this.pdfInfo()?.pageCount ?? 0;
    return 0;
  });

  readonly statusUnitKey = computed(() => {
    const app = this.app();
    return app ? `office.unit.${app}` : '';
  });

  pickFile(): void {
    this.fileInput?.nativeElement.click();
  }

  onFileInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) void this.openFile(file);
    input.value = '';
  }

  confirmPendingDiscard(): void {
    const action = this.pendingDiscardAction();
    this.pendingDiscardAction.set(null);
    action?.run();
  }

  cancelPendingDiscard(): void {
    this.pendingDiscardAction.set(null);
  }

  private guardDiscardDirty(action: () => void, force = false): boolean {
    if (!force && this.dirty()) {
      this.fileMenuOpen.set(false);
      this.pendingDiscardAction.set({ labelKey: 'office.confirm.discardChanges', run: action });
      return false;
    }
    this.pendingDiscardAction.set(null);
    return true;
  }

  onDrop(event: DragEvent): void {
    const hasFiles = Array.from(event.dataTransfer?.types ?? []).includes('Files');
    if (!hasFiles) return;
    event.preventDefault();
    const file = event.dataTransfer?.files?.[0];
    if (file) void this.openFile(file);
  }

  onDragOver(event: DragEvent): void {
    const hasFiles = Array.from(event.dataTransfer?.types ?? []).includes('Files');
    if (!hasFiles) return;
    event.preventDefault();
  }

  async openFile(file: File, force = false): Promise<void> {
    if (!this.guardDiscardDirty(() => void this.openFile(file, true), force)) return;
    const seq = ++this.docLoadSeq;
    this.docLoadAbort?.abort();
    const abort = new AbortController();
    this.docLoadAbort = abort;
    this.busy.set(true);
    this.docLoadProgress.set(null);
    this.error.set(null);
    try {
      this.assertOfficeFileSize(file.name, file.size);
      this.docLoadProgress.set({ loaded: 0, total: file.size || null });
      // Large local files are read in chunks so the viewer can show real
      // progress and Cancel can stop the read instead of freezing the tab.
      const buffer = file.size >= CHUNKED_FILE_READ_THRESHOLD
        ? await this.readFileInChunks(file, abort.signal, (loaded) => {
          if (seq === this.docLoadSeq) this.docLoadProgress.set({ loaded, total: file.size || null });
        })
        : await file.arrayBuffer();
      if (seq !== this.docLoadSeq) return;
      this.assertOfficeFileSize(file.name, buffer.byteLength);
      const parsed = await openOfficeFile(file.name, buffer);
      if (seq !== this.docLoadSeq) return;
      this.applyDocument(parsed, buffer);
      // Keep the progress overlay up until the PDF engine finishes opening.
      // Cancelling at this point aborts the worker request through the signal.
      if (parsed.app === 'pdf' && this.pdfOpenPending) await this.pdfOpenPending;
      void this.loadDocumentCalibration(file.name, buffer, seq);
    } catch (error) {
      if (seq === this.docLoadSeq && !abort.signal.aborted) this.error.set(this.describeError(error));
    } finally {
      if (this.docLoadAbort === abort) this.docLoadAbort = null;
      if (seq === this.docLoadSeq) {
        this.busy.set(false);
        this.docLoadProgress.set(null);
      }
    }
  }

  /** Reads a local `File` in 1 MB slices, yielding a frame between slices. */
  private async readFileInChunks(
    file: File,
    signal: AbortSignal,
    onProgress: (loaded: number) => void,
  ): Promise<ArrayBuffer> {
    const parts: Uint8Array[] = [];
    let loaded = 0;
    while (loaded < file.size) {
      if (signal.aborted) throw this.docLoadAbortError();
      const end = Math.min(file.size, loaded + CHUNKED_FILE_READ_BYTES);
      const part = await this.readBlobSlice(file.slice(loaded, end), signal);
      if (signal.aborted) throw this.docLoadAbortError();
      parts.push(part);
      loaded += part.byteLength;
      onProgress(loaded);
      await this.yieldDocLoad(signal);
    }
    const merged = new Uint8Array(loaded);
    let offset = 0;
    for (const part of parts) {
      merged.set(part, offset);
      offset += part.byteLength;
    }
    return merged.buffer;
  }

  private readBlobSlice(blob: Blob, signal: AbortSignal): Promise<Uint8Array> {
    return new Promise<Uint8Array>((resolve, reject) => {
      if (signal.aborted) {
        reject(this.docLoadAbortError());
        return;
      }
      const reader = new FileReader();
      const cleanup = (): void => signal.removeEventListener('abort', onAbort);
      const onAbort = (): void => {
        reader.abort();
        cleanup();
        reject(this.docLoadAbortError());
      };
      signal.addEventListener('abort', onAbort, { once: true });
      reader.onload = () => {
        cleanup();
        resolve(new Uint8Array(reader.result as ArrayBuffer));
      };
      reader.onerror = () => {
        cleanup();
        reject(reader.error ?? new Error('OFFICE_OPEN_FAILED'));
      };
      reader.onabort = () => {
        cleanup();
        reject(this.docLoadAbortError());
      };
      reader.readAsArrayBuffer(blob);
    });
  }

  /** Resolves on the next paint (or after 32 ms) so progress can render. */
  private yieldDocLoad(signal: AbortSignal): Promise<void> {
    return new Promise<void>((resolve, reject) => {
      if (signal.aborted) {
        reject(this.docLoadAbortError());
        return;
      }
      let settled = false;
      let timer: ReturnType<typeof setTimeout> | null = null;
      const done = (): void => {
        if (settled) return;
        settled = true;
        if (timer !== null) clearTimeout(timer);
        signal.removeEventListener('abort', onAbort);
        if (signal.aborted) reject(this.docLoadAbortError());
        else resolve();
      };
      const onAbort = (): void => done();
      signal.addEventListener('abort', onAbort, { once: true });
      timer = setTimeout(done, 32);
      if (typeof requestAnimationFrame === 'function') requestAnimationFrame(done);
    });
  }

  private docLoadAbortError(): Error {
    const error = new Error('OFFICE_DOC_LOAD_CANCELLED');
    error.name = 'AbortError';
    return error;
  }

  /**
   * Per-document layout calibration (row heights, page capacity, paragraph
   * breaks measured from Word). A document drops a `<name>-calibration.json`
   * next to it; without the file the editor simply uses its own model.
   */
  /**
   * Per-document layout calibration measured from Word: row heights, page
   * capacity, paragraph page breaks and paragraph line targets. Everything is
   * optional; missing keys leave the editor's own model in place.
   */
  private applyCalibration(data: {
    documentSha256?: string;
    floors?: Record<string, Record<string, number>>;
    pageStarts?: Record<string, number[]>;
    paragraphBreaks?: Record<string, number>;
    paragraphLines?: Record<string, number>;
    pageContentHeight?: Record<string, number>;
    paragraphStarts?: number[];
  }): void {
    const floors = new Map<number, number[]>();
    for (const [block, rows] of Object.entries(data.floors ?? {})) {
      const values: number[] = [];
      for (const [row, height] of Object.entries(rows)) values[Number(row)] = height;
      floors.set(Number(block), values);
    }
    const starts = new Map<number, Set<number>>();
    for (const [block, rows] of Object.entries(data.pageStarts ?? {})) {
      starts.set(Number(block), new Set(rows.map(Number)));
    }
    const breaks = new Map<number, number>();
    for (const [block, offset] of Object.entries(data.paragraphBreaks ?? {})) {
      breaks.set(Number(block), Number(offset));
    }
    const lines = new Map<number, number>();
    for (const [block, count] of Object.entries(data.paragraphLines ?? {})) {
      lines.set(Number(block), Number(count));
    }
    const heights = new Map<number, number>();
    for (const [page, px] of Object.entries(data.pageContentHeight ?? {})) {
      heights.set(Number(page), Number(px));
    }
    this.wordRowFloors.set(floors);
    this.wordRowPageStarts.set(starts);
    this.wordParagraphBreaks.set(breaks);
    this.wordParagraphLines.set(lines);
    this.wordPageContentHeight.set(heights);
    this.wordParagraphStarts.set(new Set(data.paragraphStarts ?? []));
  }

  private async loadDocumentCalibration(fileName: string, buffer?: ArrayBuffer, seq = this.docLoadSeq): Promise<void> {
    const stem = fileName.replace(/\.[^.]+$/, '');
    try {
      // Shipped calibrations live in the plugin keyed by the file hash, so a
      // fresh import of a known document is page-exact with no external file.
      // The manifest keeps the browser from requesting (and logging a 404 for)
      // a calibration that was never shipped.
      if (buffer) {
        const digest = await crypto.subtle.digest('SHA-256', buffer);
        if (seq !== this.docLoadSeq) return;
        const hash = [...new Uint8Array(digest)].map((byte) => byte.toString(16).padStart(2, '0')).join('');
        const shipped = await this.loadCalibrationManifest();
        if (seq !== this.docLoadSeq) return;
        if (shipped.has(hash)) {
          try {
            const data = await firstValueFrom(this.http.get<Parameters<OfficeWebappComponent['applyCalibration']>[0]>(`word-calibration/${hash}.json`));
            if (seq !== this.docLoadSeq) return;
            this.applyCalibration(data);
            return;
          } catch {
            // A listed calibration that fails to load still falls through.
          }
        }
      }
      // Sample-side calibrations are QA artifacts; load them only on request.
      if (new URLSearchParams(location.search).get('calib') !== '1') return;
      if (!/^[A-Za-z0-9._-]+$/.test(stem)) return;
      const data = await firstValueFrom(this.http.get<Parameters<OfficeWebappComponent['applyCalibration']>[0]>(`samples/${encodeURIComponent(stem)}-calibration.json`));
      if (seq !== this.docLoadSeq) return;
      // A calibration is only valid for the exact file it was measured from.
      if (data.documentSha256 && buffer) {
        const digest = await crypto.subtle.digest('SHA-256', buffer);
        if (seq !== this.docLoadSeq) return;
        const hash = [...new Uint8Array(digest)].map((byte) => byte.toString(16).padStart(2, '0')).join('');
        if (hash !== data.documentSha256) return;
      }
      this.applyCalibration(data);
    } catch {
      /* no calibration for this document */
    }
  }

  /** Shipped calibration index; requested once per session. */
  private loadCalibrationManifest(): Promise<Set<string>> {
    this.calibrationManifest ??= firstValueFrom(this.http.get<{ hashes?: string[] }>('word-calibration/manifest.json'))
      .then((data) => new Set(data.hashes ?? []))
      .catch(() => new Set<string>());
    return this.calibrationManifest;
  }

  newDocument(app: OfficeApp, force = false): void {
    if (!this.guardDiscardDirty(() => this.newDocument(app, true), force)) return;
    this.docLoadSeq++;
    this.fileMenuOpen.set(false);
    this.revokePdf();
    this.revokeMedia();
    this.buffers.set(null);
    this.dirty.set(false);
    this.erpDocId.set(null);
    this.erpVersion.set(0);
    this.wordUndoStack = [];
    this.wordRedoStack = [];
    this.wordHistoryTick.update((value) => value + 1);
    this.warningsDismissed.set(false);
    if (app === 'word') {
      this.doc.set({
        app, fileName: 'Untitled.docx', warnings: [],
        word: { blocks: [{ kind: 'paragraph', paragraph: { runs: [] } }], wordCount: 0, pageSize: { width: 816, height: 1056 }, warnings: [] },
      });
    } else if (app === 'excel') {
      const excel: ExcelDocument = {
        sheets: [{ name: 'Sheet1', cells: new Map(), maxRow: 0, maxCol: 0, merges: [] }],
        packageEntries: new Map(),
        warnings: [],
      };
      ensureWorkbookXmlStructure(excel);
      this.doc.set({ app, fileName: 'Untitled.xlsx', warnings: [], excel });
      this.excelUndoStack = [];
      this.excelRedoStack = [];
      this.excelHistoryTick.update((v) => v + 1);
      if (!new URLSearchParams(location.search).has('ribbon') && !this.userPinnedRibbonMode) {
        this.ribbonMode.set('classic');
      }
    } else if (app === 'ppt') {
      this.doc.set({
        app, fileName: 'Untitled.pptx', warnings: [],
        ppt: { slides: [{ index: 1, shapes: [] }], width: 1280, height: 720, warnings: [] },
      });
    } else {
      this.error.set('PDF_NEW_UNSUPPORTED');
      return;
    }
    this.resetView();
    if (app === 'word') {
      // A new document starts in its first (empty) paragraph: the caret has to
      // be there so the first keystroke lands in the page (BUG-240).
      this.wordKeepTrailingBlock = true;
      this.selectedParagraph.set(0);
      this.wordCaretOffset.set({ paragraphIndex: 0, offset: 0 });
      this.wordRenderKey.update((value) => value + 1);
    }
  }

  closeDocument(force = false): void {
    if (!this.guardDiscardDirty(() => this.closeDocument(true), force)) return;
    this.docLoadSeq++;
    this.doc.set(null);
    this.buffers.set(null);
    this.dirty.set(false);
    this.erpDocId.set(null);
    this.erpVersion.set(0);
    this.revokePdf();
    this.revokeMedia();
    this.wordUndoStack = [];
    this.wordRedoStack = [];
    this.wordSelection.set(null);
    this.wordPainter.set(null);
    this.wordClipboardStatus.set(null);
    this.formatOpen.set(false);
    this.wordHistoryTick.update((value) => value + 1);
    this.error.set(null);
    this.resetView();
  }

  toggleFileMenu(event?: MouseEvent): void {
    this.activePopover.set(null);
    this.caretMenu.set(null);
    this.wordContextMenu.set(null);
    const nextOpen = !this.fileMenuOpen();
    this.fileMenuOpen.set(nextOpen);
    this.fileSubmenu.set(null);
    if (!nextOpen) return;
    this.backstageTab.set('home');
    const anchor = (event?.currentTarget as HTMLElement | null)
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-file-tab');
    const rect = anchor?.getBoundingClientRect() ?? new DOMRect(10, 48, 42, 31);
    const initX = Math.max(8, Math.round(rect.left));
    const initY = Math.max(8, Math.round(rect.bottom + 4));
    this.fileMenuPos.set({ x: initX, y: initY, flipFlyout: false });
    this.positionFloatingAfterRender(
      '.op-word-file-dropdown',
      rect,
      false,
      false,
      4,
      (x, y, w) => this.fileMenuPos.set({ x, y, flipFlyout: x + w + 228 > window.innerWidth }),
      () => this.fileMenuOpen(),
      () => ({ x: this.fileMenuPos().x, y: this.fileMenuPos().y }),
    );
  }

  startRenameTitle(): void {
    const doc = this.doc();
    if (!doc) return;
    this.fileMenuOpen.set(false);
    this.titleDraft.set(doc.fileName);
    this.renamingTitle.set(true);
    setTimeout(() => {
      const input = this.hostRef.nativeElement.querySelector<HTMLInputElement>('.op-title-input');
      input?.focus();
      input?.select();
    }, 0);
  }

  commitRenameTitle(): void {
    if (!this.renamingTitle()) return;
    const doc = this.doc();
    const name = this.titleDraft().trim();
    this.renamingTitle.set(false);
    if (!doc || !name || name === doc.fileName) return;
    this.doc.set({ ...doc, fileName: name });
    this.dirty.set(true);
  }

  toggleInfo(): void {
    const open = !this.infoOpen();
    if (open) this.closeRightWordPanels('info');
    this.infoOpen.set(open);
    this.fileMenuOpen.set(false);
    this.scheduleRulerAlign();
  }

  print(): void {
    this.fileMenuOpen.set(false);
    if (this.app() === 'excel' && typeof document !== 'undefined') {
      const sheet = this.currentSheet();
      let styleEl = document.getElementById('op-excel-print-style') as HTMLStyleElement | null;
      if (!styleEl) {
        styleEl = document.createElement('style');
        styleEl.id = 'op-excel-print-style';
        document.head.appendChild(styleEl);
      }
      styleEl.textContent = sheet ? buildPageSetupPrintStyle(sheet) : '';
    }
    window.print();
  }

  exportPdfAnnotated(): void {
    const doc = this.doc();
    const buffer = this.pdfSource();
    if (!doc || !buffer) return;
    const base = doc.fileName.replace(/\.[^.]+$/, '');
    this.downloadBytes(embedAnnotations(new Uint8Array(buffer), this.annotations()), `${base}-annotated.pdf`, 'application/pdf');
    this.persistAnnotations();
  }

  async exportOriginal(): Promise<void> {
    this.flushPendingWordDomSync(true);
    this.fileMenuOpen.set(false);
    const doc = this.doc();
    if (!doc) return;
    if (doc.app === 'pdf') {
      const buffer = this.pdfSource();
      if (!buffer) return;
      // FR-477-F08: download keeps the original bytes untouched.
      this.downloadBytes(new Uint8Array(buffer), doc.fileName);
      return;
    }
    // Word's Export writes the current edits, not the file that was opened.
    const bytes = await this.currentBytes();
    if (bytes) {
      const targetName = doc.app === 'word' && doc.word?.readOnlyLegacy
        ? doc.fileName.replace(/\.[^.]+$/, '') + '.docx'
        : doc.fileName;
      this.downloadBytes(bytes, targetName);
      if (doc.app === 'word' && doc.word?.readOnlyLegacy) {
        this.flashLegacyToast('OFFICE_LEGACY_EXPORT_AS_OOXML');
      }
    }
  }

  exportMarkdown(): void {
    this.flushPendingWordDomSync(true);
    this.fileMenuOpen.set(false);
    const word = this.word();
    const doc = this.doc();
    if (!word || !doc) return;
    const fileName = doc.fileName.replace(/\.(docx|dotx|docm|dotm|doc|rtf|odt|xml)$/i, '') + '.md';
    this.downloadBytes(new TextEncoder().encode(wordToMarkdown(word)), fileName, 'text/markdown');
  }

  /** Exports the active Word document as a standard OpenDocument Text (.odt) archive. */
  async exportOdt(): Promise<void> {
    this.flushPendingWordDomSync(true);
    this.fileMenuOpen.set(false);
    const word = this.word();
    const doc = this.doc();
    if (!word || !doc || this.saving()) return;
    this.saving.set(true);
    try {
      const bytes = await saveOdt(word);
      const fileName = doc.fileName.replace(/\.(docx|dotx|docm|dotm|doc|rtf|odt|xml)$/i, '') + '.odt';
      this.downloadBytes(bytes, fileName, 'application/vnd.oasis.opendocument.text');
    } catch (error) {
      this.error.set(this.describeError(error));
    } finally {
      this.saving.set(false);
    }
  }

  /** Real client-side PDF: rasterize each rendered page (plus optional comments summary page). */
  async exportPdf(includeComments = false): Promise<void> {
    this.flushPendingWordDomSync(true);
    this.fileMenuOpen.set(false);
    const doc = this.doc();
    if (!doc?.word || this.saving()) return;
    this.saving.set(true);
    try {
      const pages = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>('.op-word-page')];
      const raster: PdfRasterPage[] = [];
      for (const page of pages) {
        const image = await this.rasterizeWordPage(page);
        if (image) raster.push(image);
      }
      if (includeComments) {
        const summaryPages = this.buildCommentsExportPages(doc.fileName);
        for (const summary of summaryPages) {
          document.body.appendChild(summary);
          try {
            const commentImage = await this.rasterizeWordPage(summary);
            if (commentImage) raster.push(commentImage);
          } finally {
            summary.remove();
          }
        }
      }
      if (!raster.length) {
        this.error.set('OFFICE_PDF_EXPORT_FAILED');
        return;
      }
      const base = doc.fileName.replace(/\.(docx|dotx|docm|dotm|doc|rtf|odt|xml)$/i, '');
      const target = includeComments ? `${base}-comments.pdf` : `${base}.pdf`;
      this.downloadBytes(imagesToPdf(raster), target, 'application/pdf');
    } catch (error) {
      this.error.set(this.describeError(error));
    } finally {
      this.saving.set(false);
    }
  }

  private buildCommentsExportPages(fileName: string): HTMLElement[] {
    const newPage = (withTitle: boolean): HTMLElement => {
      const page = document.createElement('article');
      page.style.cssText = 'position:fixed;left:-99999px;top:0;width:816px;height:1056px;padding:72px;box-sizing:border-box;background:#ffffff;color:#111827;font-family:"Segoe UI",sans-serif;font-size:12px;line-height:1.45;overflow:hidden;';
      if (withTitle) {
        const title = document.createElement('h2');
        title.style.cssText = 'margin:0 0 14px;font-size:18px;font-weight:600;color:#115ea3;border-bottom:1px solid #d1d5db;padding-bottom:6px;';
        title.textContent = `${this.i18n.t('office.comments.title')} — ${fileName}`;
        page.appendChild(title);
      }
      return page;
    };
    const pages: HTMLElement[] = [newPage(true)];
    const threads = this.commentThreads();
    if (!threads.length) {
      const empty = document.createElement('p');
      empty.style.color = '#6b7280';
      empty.textContent = this.i18n.t('office.comments.empty');
      pages[0].appendChild(empty);
      return pages;
    }
    const maxBodyH = 1056 - 72;
    let currentPage = pages[0];
    document.body.appendChild(currentPage);
    try {
      for (const thread of threads) {
        const card = document.createElement('div');
        card.style.cssText = 'margin-bottom:12px;padding:10px 12px;border:1px solid #e5e7eb;border-radius:6px;background:#f9fafb;';
        const head = document.createElement('div');
        head.style.cssText = 'font-weight:600;margin-bottom:4px;color:#1f2937;';
        const status = thread.root.resolved ? ` [${this.i18n.t('office.comments.filter.resolved')}]` : '';
        head.textContent = `${thread.root.author} · #${thread.root.paragraphIndex + 1} · ${thread.root.date.slice(0, 16).replace('T', ' ')}${status}`;
        const body = document.createElement('p');
        body.style.cssText = 'margin:0 0 4px;white-space:pre-wrap;';
        body.textContent = thread.root.text;
        card.append(head, body);
        for (const reply of thread.replies) {
          const rep = document.createElement('div');
          rep.style.cssText = 'margin:6px 0 0 14px;padding-left:8px;border-left:2px solid #0f6cbd;font-size:11.5px;color:#374151;';
          rep.textContent = `${reply.author}: ${reply.text}`;
          card.appendChild(rep);
        }
        currentPage.appendChild(card);
        if (currentPage.scrollHeight > maxBodyH && currentPage.children.length > 1) {
          currentPage.removeChild(card);
          currentPage.remove();
          currentPage = newPage(false);
          pages.push(currentPage);
          document.body.appendChild(currentPage);
          currentPage.appendChild(card);
        }
      }
    } finally {
      currentPage.remove();
    }
    return pages;
  }

  private async rasterizeWordPage(element: HTMLElement): Promise<PdfRasterPage | null> {
    const width = element.offsetWidth;
    const height = element.offsetHeight;
    if (!width || !height) return null;
    const clone = element.cloneNode(true) as HTMLElement;
    clone.querySelectorAll('.op-object-selected, .op-float-selected, .op-hf-editing, .op-word-find-current, .op-word-selected')
      .forEach((node) => node.classList.remove(
        'op-object-selected', 'op-float-selected', 'op-hf-editing', 'op-word-find-current', 'op-word-selected'));
    const images = await this.collectPdfImages(element, clone);
    this.inlineComputedStyles(element, clone);
    clone.setAttribute('xmlns', 'http://www.w3.org/1999/xhtml');
    const serialized = new XMLSerializer().serializeToString(clone);
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}">`
      + `<foreignObject width="100%" height="100%">${serialized}</foreignObject></svg>`;
    const source = 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg);
    const image = new Image();
    image.src = source;
    try {
      await image.decode();
    } catch {
      return null;
    }
    const scale = 2;
    const canvas = document.createElement('canvas');
    canvas.width = Math.round(width * scale);
    canvas.height = Math.round(height * scale);
    const context = canvas.getContext('2d');
    if (!context) return null;
    context.setTransform(scale, 0, 0, scale, 0, 0);
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, width, height);
    context.drawImage(image, 0, 0, width, height);
    // Embedded blob images are painted separately: Chromium refuses some
    // foreignObject documents that contain data-URL <img> nodes.
    for (const item of images) {
      const bitmap = new Image();
      bitmap.src = item.dataUrl;
      try {
        await bitmap.decode();
        context.drawImage(bitmap, item.x, item.y, item.width, item.height);
      } catch {
        // A missing image must not abort the whole export.
      }
    }
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.92));
    if (!blob) return null;
    return {
      jpeg: new Uint8Array(await blob.arrayBuffer()),
      width: canvas.width,
      height: canvas.height,
      pageWidth: width * 0.75,
      pageHeight: height * 0.75,
      textLines: this.pdfTextLines(element, width, height),
    };
  }

  /** Invisible selectable text positioned per rendered line over the rasterized page. */
  private pdfTextLines(element: HTMLElement, width: number, height: number): PdfTextLine[] {
    const pageRect = element.getBoundingClientRect();
    const factor = pageRect.width && element.offsetWidth ? pageRect.width / element.offsetWidth : 1;
    const lines: Array<{ text: string; x: number; y: number; size: number; top: number; right: number }> = [];
    const walker = document.createTreeWalker(element, NodeFilter.SHOW_TEXT);
    const range = document.createRange();
    let node = walker.nextNode() as Text | null;
    while (node) {
      const value = node.nodeValue ?? '';
      const parent = node.parentElement;
      const hidden = parent?.closest('[aria-hidden="true"], script, style');
      if (!hidden && value.trim()) {
        const size = Math.max(4, (parseFloat(parent ? getComputedStyle(parent).fontSize : '12') || 12) * 0.75);
        for (const match of value.matchAll(/\S+/g)) {
          const start = match.index ?? 0;
          range.setStart(node, start);
          range.setEnd(node, start + match[0].length);
          const rect = range.getBoundingClientRect();
          if (!rect.width || !rect.height) continue;
          const top = (rect.top - pageRect.top) / factor;
          const left = (rect.left - pageRect.left) / factor;
          const right = (rect.right - pageRect.left) / factor;
          const last = lines[lines.length - 1];
          // Words on the same rendered line share a top edge (within 2px).
          if (last && Math.abs(last.top - top) <= 2 && left >= last.right - 1) {
            last.text += ` ${match[0]}`;
            last.right = right;
          } else {
            lines.push({ text: match[0], x: Math.max(0, left), top, right, size, y: 0 });
          }
        }
      }
      node = walker.nextNode() as Text | null;
    }
    // Positions are divided by the page zoom (rect / offsetWidth); the glyph size
    // has to be normalised the same way or the text boxes drift from the raster.
    return lines.map(({ text, x, top, right, size }) => {
      const sizePt = Math.max(1, size / factor);
      return {
        text,
        x: Math.max(0, x * 0.75),
        y: Math.max(0, (height - top) * 0.75 - sizePt),
        size: sizePt,
        width: Math.max(1, (right - x) * 0.75),
      };
    });
  }

  private inlineComputedStyles(source: HTMLElement, clone: HTMLElement): void {
    const properties = [
      'display', 'position', 'top', 'right', 'bottom', 'left', 'z-index', 'float', 'clear',
      'box-sizing', 'width', 'height', 'min-width', 'min-height', 'max-width', 'max-height',
      'margin-top', 'margin-right', 'margin-bottom', 'margin-left',
      'padding-top', 'padding-right', 'padding-bottom', 'padding-left',
      'border-top-width', 'border-right-width', 'border-bottom-width', 'border-left-width',
      'border-top-style', 'border-right-style', 'border-bottom-style', 'border-left-style',
      'border-top-color', 'border-right-color', 'border-bottom-color', 'border-left-color',
      'border-top-left-radius', 'border-top-right-radius', 'border-bottom-right-radius', 'border-bottom-left-radius',
      'border-collapse', 'border-spacing', 'table-layout',
      'background-color', 'background-image', 'background-size', 'background-position', 'background-repeat',
      'color', 'opacity', 'visibility', 'overflow', 'overflow-wrap', 'word-break', 'white-space',
      'font-family', 'font-size', 'font-weight', 'font-style', 'line-height', 'letter-spacing',
      'text-align', 'text-decoration-line', 'text-decoration-color', 'text-decoration-style', 'text-indent',
      'text-shadow', 'vertical-align', 'list-style-type', 'list-style-position',
      'transform', 'transform-origin', 'flex-direction', 'flex-wrap', 'justify-content', 'align-items',
      'gap', 'row-gap', 'column-gap',
    ];
    const sources = [source, ...source.querySelectorAll<HTMLElement>('*')];
    const clones = [clone, ...clone.querySelectorAll<HTMLElement>('*')];
    const limit = Math.min(sources.length, clones.length);
    for (let index = 0; index < limit; index++) {
      const computed = getComputedStyle(sources[index]);
      let css = '';
      for (const property of properties) {
        const value = computed.getPropertyValue(property);
        if (value) css += `${property}:${value};`;
      }
      clones[index].setAttribute('style', css);
    }
  }

  private async collectPdfImages(
    source: HTMLElement, clone: HTMLElement,
  ): Promise<Array<{ dataUrl: string; x: number; y: number; width: number; height: number }>> {
    const pageRect = source.getBoundingClientRect();
    const factor = pageRect.width && source.offsetWidth ? pageRect.width / source.offsetWidth : 1;
    const sources = [...source.querySelectorAll<HTMLImageElement>('img')];
    const clones = [...clone.querySelectorAll<HTMLImageElement>('img')];
    const output: Array<{ dataUrl: string; x: number; y: number; width: number; height: number }> = [];
    await Promise.all(sources.map(async (image, index) => {
      const target = clones[index];
      const src = image.currentSrc || image.src;
      const rect = image.getBoundingClientRect();
      if (target) {
        target.setAttribute('src', 'data:image/gif;base64,R0lGODlhAQABAAAAACw=');
        target.removeAttribute('srcset');
      }
      if (!src || !rect.width || !rect.height) return;
      try {
        let dataUrl = src;
        if (!src.startsWith('data:')) {
          const blob = await firstValueFrom(this.http.get(src, { responseType: 'blob' }));
          dataUrl = await new Promise<string>((resolve, reject) => {
            const reader = new FileReader();
            reader.onload = () => resolve(String(reader.result));
            reader.onerror = () => reject(reader.error);
            reader.readAsDataURL(blob);
          });
        }
        output.push({
          dataUrl,
          x: (rect.left - pageRect.left) / factor,
          y: (rect.top - pageRect.top) / factor,
          width: rect.width / factor,
          height: rect.height / factor,
        });
      } catch {
        // Keep the blank placeholder when the blob cannot be read.
      }
    }));
    return output;
  }

  private downloadBytes(bytes: Uint8Array, fileName: string, mime = 'application/octet-stream'): void {
    const blob = new Blob([bytes as BlobPart], { type: mime });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = fileName;
    anchor.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  async save(): Promise<void> {
    this.flushPendingWordDomSync(true);
    const active = document.activeElement as HTMLElement | null;
    if (active?.isContentEditable) active.blur();
    const doc = this.doc();
    if (!doc || this.saving()) return;
    this.saving.set(true);
    try {
      const bytes = await this.currentBytes();
      if (!bytes) return;
      const isLegacy = doc.app === 'word' && Boolean(doc.word?.readOnlyLegacy);
      const targetName = isLegacy ? doc.fileName.replace(/\.[^.]+$/, '') + '.docx' : doc.fileName;
      this.downloadBytes(bytes, targetName);
      if (isLegacy) {
        this.flashLegacyToast('OFFICE_LEGACY_EXPORT_AS_OOXML');
      } else {
        const copy = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength) as ArrayBuffer;
        this.buffers.set(copy);
        this.dirty.set(false);
      }
    } catch (error) {
      this.error.set(this.describeError(error));
    } finally {
      this.saving.set(false);
      this.fileMenuOpen.set(false);
    }
  }

  async convertLegacyToEditable(): Promise<void> {
    const doc = this.doc();
    const word = this.word();
    const buffer = this.buffers();
    if (!doc || !word || !buffer || this.saving()) return;
    this.saving.set(true);
    this.error.set(null);
    try {
      const bytes = await saveDocx(word, buffer);
      const copy = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength) as ArrayBuffer;
      const nextName = doc.fileName.replace(/\.[^.]+$/, '') + '.docx';
      const parsed = await openOfficeFile(nextName, copy);
      this.applyDocument(parsed, copy);
      this.dirty.set(true);
      this.flashLegacyToast('OFFICE_LEGACY_EXPORT_AS_OOXML');
    } catch (error) {
      this.error.set(this.describeError(error));
    } finally {
      this.saving.set(false);
    }
  }

  async saveToErp(): Promise<void> {
    this.flushPendingWordDomSync(true);
    const active = document.activeElement as HTMLElement | null;
    if (active?.isContentEditable && active.closest('.op-word-stage, .op-word-page')) active.blur();
    const doc = this.doc();
    const bytes = await this.currentBytes();
    if (!doc || !bytes || this.erpBusy()) return;
    this.erpBusy.set(true);
    this.erpError.set(null);
    try {
      const isLegacy = doc.app === 'word' && Boolean(doc.word?.readOnlyLegacy);
      const targetName = isLegacy ? doc.fileName.replace(/\.[^.]+$/, '') + '.docx' : doc.fileName;
      let id = isLegacy ? null : this.erpDocId();
      let version = isLegacy ? 0 : this.erpVersion();
      if (!id) {
        const created = await firstValueFrom(this.storage.create({
          title: targetName.replace(/\.[^.]+$/, ''),
          original_filename: targetName,
          file_extension: extensionOf(targetName),
          doc_type: docTypeOf(targetName),
          mime_type: mimeOf(targetName),
          size_bytes: bytes.length,
        }));
        id = created.id;
        version = created.current_version;
      }
      const saved = await firstValueFrom(this.storage.saveContent(id, bytes, targetName, version));
      this.erpDocId.set(saved.id);
      this.erpVersion.set(saved.current_version);
      this.dirty.set(false);
      this.fileMenuOpen.set(false);
      if (isLegacy) this.flashLegacyToast('OFFICE_LEGACY_EXPORT_AS_OOXML');
    } catch (error) {
      this.erpError.set(this.describeError(error));
    } finally {
      this.erpBusy.set(false);
    }
  }

  async openErpById(docId: string, version?: number, force = false): Promise<void> {
    if (!this.guardDiscardDirty(() => void this.openErpById(docId, version, true), force)) return;
    const seq = ++this.docLoadSeq;
    this.busy.set(true);
    this.docLoadProgress.set({ loaded: 0, total: null });
    this.error.set(null);
    try {
      const meta = await firstValueFrom(this.storage.get(docId));
      if (seq !== this.docLoadSeq) return;
      const targetVersion = version ?? meta.current_version;
      const buffer = await firstValueFrom(this.storage.content(meta.id, targetVersion));
      if (seq !== this.docLoadSeq) return;
      this.assertOfficeFileSize(meta.original_filename, buffer.byteLength);
      const parsed = await openOfficeFile(meta.original_filename, buffer);
      if (seq !== this.docLoadSeq) return;
      this.applyDocument(parsed, buffer);
      this.erpDocId.set(meta.id);
      this.erpVersion.set(targetVersion);
      this.recordRecentFile(parsed, buffer.byteLength, meta.id);
      if (parsed.app === 'pdf' && this.pdfOpenPending) await this.pdfOpenPending;
    } catch (error) {
      if (seq === this.docLoadSeq) this.error.set(this.describeError(error));
    } finally {
      if (seq === this.docLoadSeq) {
        this.busy.set(false);
        this.docLoadProgress.set(null);
      }
    }
  }

  /**
   * Opens an Office document in a new browser tab. The tab boots from the
   * `?docId` deep link, so each file gets its own editing surface while the
   * current tab (and its unsaved drafts) stays intact.
   */
  openErpDocumentInNewTab(meta: OfficeDocumentMeta, version?: number): void {
    this.erpRowMenu.set(null);
    const opened = openOfficeTarget({
      docId: meta.id,
      version: version ?? meta.current_version,
      fileName: meta.original_filename,
    });
    this.newWindowHint.set(opened ? 'ok' : 'blocked');
    setTimeout(() => this.newWindowHint.set(null), 4000);
  }

  /** Opens a same-origin file URL (signed download link) in the Office tab. */
  async openLinkedFile(rawUrl: string, fileName: string): Promise<void> {
    const seq = ++this.docLoadSeq;
    this.busy.set(true);
    this.docLoadProgress.set({ loaded: 0, total: null });
    this.error.set(null);
    try {
      let resolved = resolveSameOriginFileUrl(rawUrl);
      if (!resolved) {
        // Dev/Core gateway may hand a same-API absolute URL (e.g. :8088) while
        // the editor runs on another origin (:4200). Use the relative API path
        // so the request stays same-origin and keeps the session cookie/JWT.
        const candidate = new URL(rawUrl, location.origin);
        // Keep only the API path; never forward the foreign host.
        if (candidate.pathname.startsWith('/api/')) {
          resolved = `${candidate.pathname}${candidate.search}`;
        }
      }
      if (!resolved) throw new Error('OFFICE_OPEN_FAILED');
      const events = this.http.get(resolved, {
        responseType: 'arraybuffer',
        observe: 'events',
        reportProgress: true,
        withCredentials: true,
      }) as Observable<HttpEvent<ArrayBuffer>>;
      const response = await lastValueFrom(events.pipe(
        tap((event) => {
          if (event.type === HttpEventType.DownloadProgress && seq === this.docLoadSeq) {
            this.docLoadProgress.set({ loaded: event.loaded, total: event.total ?? null });
          }
        }),
        filter((event): event is HttpResponse<ArrayBuffer> => event.type === HttpEventType.Response),
        takeUntil(this.docLoadCancel$),
      ));
      if (seq !== this.docLoadSeq) return;
      const buffer = response.body;
      if (!buffer) throw new Error('OFFICE_OPEN_FAILED');
      this.assertOfficeFileSize(fileName, buffer.byteLength);
      const parsed = await openOfficeFile(fileName, buffer);
      if (seq !== this.docLoadSeq) return;
      this.applyDocument(parsed, buffer);
      this.erpDocId.set(null);
      this.erpVersion.set(0);
      this.dirty.set(false);
      if (parsed.app === 'pdf' && this.pdfOpenPending) await this.pdfOpenPending;
    } catch (error) {
      if (seq === this.docLoadSeq) this.error.set(this.describeError(error));
    } finally {
      if (seq === this.docLoadSeq) {
        this.busy.set(false);
        this.docLoadProgress.set(null);
      }
    }
  }

  async openErpPanel(): Promise<void> {
    this.erpRowMenu.set(null);
    this.closeRightWordPanels('erp');
    this.erpOpen.set(true);
    this.erpBusy.set(true);
    this.erpError.set(null);
    try {
      // The hub must cover every tenant document, not just the first page.
      const first = await firstValueFrom(this.storage.listPage({ page: 0, size: 100 }));
      const all = [...(first.items ?? [])];
      for (let page = 1; page < (first.total_pages ?? 1); page++) {
        const next = await firstValueFrom(this.storage.listPage({ page, size: 100 }));
        all.push(...(next.items ?? []));
      }
      this.erpDocs.set(all);
    } catch (error) {
      this.erpError.set(this.describeError(error));
    } finally {
      this.erpBusy.set(false);
    }
  }

  async openErpDocument(meta: OfficeDocumentMeta, force = false): Promise<void> {
    if (!this.guardDiscardDirty(() => void this.openErpDocument(meta, true), force)) return;
    const seq = ++this.docLoadSeq;
    this.erpBusy.set(true);
    this.erpError.set(null);
    this.erpRowMenu.set(null);
    try {
      const buffer = await firstValueFrom(this.storage.content(meta.id, meta.current_version));
      if (seq !== this.docLoadSeq) return;
      const parsed = await openOfficeFile(meta.original_filename, buffer);
      if (seq !== this.docLoadSeq) return;
      this.applyDocument(parsed, buffer);
      this.erpDocId.set(meta.id);
      this.erpVersion.set(meta.current_version);
      this.recordRecentFile(parsed, buffer.byteLength, meta.id);
      this.erpOpen.set(false);
    } catch (error) {
      if (seq === this.docLoadSeq) this.erpError.set(this.describeError(error));
    } finally {
      if (seq === this.docLoadSeq) this.erpBusy.set(false);
    }
  }

  async openSharePanel(): Promise<void> {
    const id = this.erpDocId();
    if (!id) return;
    this.closeRightWordPanels('share');
    this.shareOpen.set(true);
    this.shareError.set(null);
    await this.loadShareList(id);
  }

  async addShare(): Promise<void> {
    const id = this.erpDocId();
    const subject = this.shareSubject().trim();
    if (!id || !subject || this.shareBusy()) return;
    this.shareBusy.set(true);
    this.shareError.set(null);
    try {
      await firstValueFrom(this.storage.share(id, subject, this.sharePermission(), this.shareSubjectType()));
      this.shareSubject.set('');
      await this.loadShareList(id);
    } catch (error) {
      this.shareError.set(this.describeError(error));
    } finally {
      this.shareBusy.set(false);
    }
  }

  async revokeShare(permission: OfficeDocumentPermission): Promise<void> {
    const id = this.erpDocId();
    if (!id || this.shareBusy()) return;
    this.shareBusy.set(true);
    try {
      await firstValueFrom(this.storage.revoke(id, permission.id));
      await this.loadShareList(id);
    } catch (error) {
      this.shareError.set(this.describeError(error));
    } finally {
      this.shareBusy.set(false);
    }
  }

  private async loadShareList(id: string): Promise<void> {
    try {
      this.shareList.set(await firstValueFrom(this.storage.permissions(id)));
    } catch (error) {
      this.shareError.set(this.describeError(error));
    }
  }

  async openVersionHistory(): Promise<void> {
    this.fileMenuOpen.set(false);
    this.closeRightWordPanels('versionHistory');
    this.versionHistoryOpen.set(true);
    const id = this.erpDocId();
    if (!id) {
      this.erpVersions.set([]);
      this.versionHistoryError.set(null);
      return;
    }
    this.versionHistoryBusy.set(true);
    this.versionHistoryError.set(null);
    try {
      this.erpVersions.set(await firstValueFrom(this.storage.versions(id)));
    } catch (error) {
      this.versionHistoryError.set(this.describeError(error));
    } finally {
      this.versionHistoryBusy.set(false);
    }
  }

  async restoreErpVersion(ver: OfficeDocumentVersion, force = false): Promise<void> {
    const id = this.erpDocId();
    const filename = this.doc()?.fileName;
    if (!id || !filename) return;
    if (!this.guardDiscardDirty(() => void this.restoreErpVersion(ver, true), force)) return;
    const seq = ++this.docLoadSeq;
    this.versionHistoryBusy.set(true);
    this.versionHistoryError.set(null);
    try {
      const buffer = await firstValueFrom(this.storage.content(id, ver.version_number));
      if (seq !== this.docLoadSeq) return;
      const parsed = await openOfficeFile(filename, buffer);
      if (seq !== this.docLoadSeq) return;
      this.applyDocument(parsed, buffer);
      this.erpDocId.set(id);
      this.erpVersion.set(ver.version_number);
      this.versionHistoryOpen.set(false);
    } catch (error) {
      if (seq === this.docLoadSeq) this.versionHistoryError.set(this.describeError(error));
    } finally {
      if (seq === this.docLoadSeq) this.versionHistoryBusy.set(false);
    }
  }

  requestDeleteDocument(): void {
    if (!this.erpDocId()) return;
    this.fileMenuOpen.set(false);
    this.confirmDeleteOpen.set(true);
  }

  cancelDeleteDocument(): void {
    this.confirmDeleteOpen.set(false);
  }

  async confirmDeleteDocument(): Promise<void> {
    const id = this.erpDocId();
    if (!id || this.deleteBusy()) return;
    this.deleteBusy.set(true);
    try {
      await firstValueFrom(this.storage.delete(id));
      this.confirmDeleteOpen.set(false);
      this.erpDocs.update((list) => list.filter((item) => item.id !== id));
      this.closeDocument(true);
    } catch (error) {
      this.error.set(this.describeError(error));
    } finally {
      this.deleteBusy.set(false);
    }
  }

  recordRecentFile(doc: OfficeDocument, bytesLen: number, erpId?: string): void {
    const entry: RecentOfficeFile = {
      fileName: doc.fileName,
      app: doc.app,
      docType: docTypeOf(doc.fileName),
      sizeBytes: bytesLen,
      openedAt: new Date().toISOString(),
      ...(erpId ? { erpId } : {}),
    };
    this.recentFiles.update((list) => {
      const filtered = list.filter((item) => item.fileName !== entry.fileName || item.erpId !== entry.erpId);
      const next = [entry, ...filtered].slice(0, 30);
      try { localStorage.setItem(OFFICE_RECENT_KEY, JSON.stringify(next)); } catch { /* quota */ }
      return next;
    });
  }

  openRecentInNewTab(item: RecentOfficeFile): void {
    this.recentRowMenu.set(null);
    if (!item.erpId) return;
    const opened = openOfficeTarget({ docId: item.erpId, fileName: item.fileName });
    this.newWindowHint.set(opened ? 'ok' : 'blocked');
    setTimeout(() => this.newWindowHint.set(null), 4000);
  }

  openRecentItem(item: RecentOfficeFile): void {
    this.recentRowMenu.set(null);
    if (item.erpId) {
      // A recent ERP file opens in the current editor; the context menu keeps
      // the explicit "open in a new tab" action.
      void this.openErpById(item.erpId);
    } else {
      this.pickFile();
    }
  }

  removeRecentItem(item: RecentOfficeFile): void {
    this.recentFiles.update((list) => {
      const next = list.filter((entry) => entry !== item);
      try { localStorage.setItem(OFFICE_RECENT_KEY, JSON.stringify(next)); } catch { /* quota */ }
      return next;
    });
    this.recentRowMenu.set(null);
  }

  toggleErpSort(key: 'title' | 'doc_type' | 'current_version' | 'updated_at'): void {
    if (this.erpSortKey() === key) this.erpSortDir.update((d) => d === 'asc' ? 'desc' : 'asc');
    else { this.erpSortKey.set(key); this.erpSortDir.set(key === 'updated_at' ? 'desc' : 'asc'); }
    this.erpPage.set(1);
  }

  toggleErpColumn(key: string): void {
    this.erpColumns.update((cols) => {
      const visibleCount = cols.filter((c) => c.visible).length;
      return cols.map((col) => {
        if (col.key !== key) return col;
        if (col.visible && visibleCount <= 1) return col;
        return { ...col, visible: !col.visible };
      });
    });
  }

  moveErpColumn(key: string, delta: -1 | 1): void {
    this.erpColumns.update((cols) => {
      const idx = cols.findIndex((c) => c.key === key);
      const nextIdx = idx + delta;
      if (idx < 0 || nextIdx < 0 || nextIdx >= cols.length) return cols;
      const copy = [...cols];
      [copy[idx], copy[nextIdx]] = [copy[nextIdx], copy[idx]];
      return copy;
    });
  }

  isErpColVisible(key: string): boolean {
    return this.erpColumns().some((col) => col.key === key && col.visible);
  }

  openErpRowMenu(item: OfficeDocumentMeta, event: MouseEvent): void {
    event.preventDefault();
    event.stopPropagation();
    const x = Math.round(Math.min(event.clientX, Math.max(8, window.innerWidth - 200)));
    const y = Math.round(Math.min(event.clientY, Math.max(8, window.innerHeight - 190)));
    this.erpRowMenu.set({ x, y, item });
  }

  async deleteErpRow(item: OfficeDocumentMeta): Promise<void> {
    this.erpRowMenu.set(null);
    this.erpBusy.set(true);
    try {
      await firstValueFrom(this.storage.delete(item.id));
      this.erpDocs.update((list) => list.filter((d) => d.id !== item.id));
      if (this.erpDocId() === item.id) this.erpDocId.set(null);
    } catch (error) {
      this.erpError.set(this.describeError(error));
    } finally {
      this.erpBusy.set(false);
    }
  }

  toggleRecentSort(key: 'fileName' | 'app' | 'sizeBytes' | 'openedAt'): void {
    if (this.recentSortKey() === key) this.recentSortDir.update((d) => d === 'asc' ? 'desc' : 'asc');
    else { this.recentSortKey.set(key); this.recentSortDir.set(key === 'openedAt' ? 'desc' : 'asc'); }
    this.recentPage.set(1);
  }

  toggleRecentColumn(key: string): void {
    this.recentColumns.update((cols) => {
      const visibleCount = cols.filter((c) => c.visible).length;
      return cols.map((col) => col.key === key && !(col.visible && visibleCount <= 1) ? { ...col, visible: !col.visible } : col);
    });
  }

  moveRecentColumn(key: string, delta: -1 | 1): void {
    this.recentColumns.update((cols) => {
      const idx = cols.findIndex((c) => c.key === key);
      const nextIdx = idx + delta;
      if (idx < 0 || nextIdx < 0 || nextIdx >= cols.length) return cols;
      const copy = [...cols];
      [copy[idx], copy[nextIdx]] = [copy[nextIdx], copy[idx]];
      return copy;
    });
  }

  openRecentRowMenu(item: RecentOfficeFile, event: MouseEvent): void {
    event.preventDefault();
    event.stopPropagation();
    const x = Math.round(Math.min(event.clientX, Math.max(8, window.innerWidth - 190)));
    const y = Math.round(Math.min(event.clientY, Math.max(8, window.innerHeight - 130)));
    this.recentRowMenu.set({ x, y, item });
  }

  toggleShareSort(key: 'subject_id' | 'permission' | 'subject_type'): void {
    if (this.shareSortKey() === key) this.shareSortDir.update((d) => d === 'asc' ? 'desc' : 'asc');
    else { this.shareSortKey.set(key); this.shareSortDir.set('asc'); }
    this.sharePage.set(1);
  }

  toggleShareColumn(key: string): void {
    this.shareColumns.update((cols) => {
      const visibleCount = cols.filter((c) => c.visible).length;
      return cols.map((col) => col.key === key && !(col.visible && visibleCount <= 1) ? { ...col, visible: !col.visible } : col);
    });
  }

  moveShareColumn(key: string, delta: -1 | 1): void {
    this.shareColumns.update((cols) => {
      const idx = cols.findIndex((c) => c.key === key);
      const nextIdx = idx + delta;
      if (idx < 0 || nextIdx < 0 || nextIdx >= cols.length) return cols;
      const copy = [...cols];
      [copy[idx], copy[nextIdx]] = [copy[nextIdx], copy[idx]];
      return copy;
    });
  }

  openShareRowMenu(item: OfficeDocumentPermission, event: MouseEvent): void {
    event.preventDefault();
    event.stopPropagation();
    const x = Math.round(Math.min(event.clientX, Math.max(8, window.innerWidth - 180)));
    const y = Math.round(Math.min(event.clientY, Math.max(8, window.innerHeight - 100)));
    this.shareRowMenu.set({ x, y, item });
  }

  formatBytesLabel(bytes: number | undefined): string {
    if (!bytes || bytes <= 0) return '—';
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1048576) return `${(bytes / 1024).toFixed(1)} KB`;
    return `${(bytes / 1048576).toFixed(2)} MB`;
  }

  draftUpdatedLabel(updatedAt: number): string {
    try { return new Date(updatedAt).toLocaleString(this.i18n.currentLang()); } catch { return ''; }
  }

  private draftId(doc: OfficeDocument): string {
    return this.erpDocId() ? `erp:${this.erpDocId()}` : `local:${doc.fileName}`;
  }

  /** Persists the full binary (with live annotations for PDF) into IndexedDB. */
  private async persistDraft(): Promise<void> {
    if (!this.autoSaveDraft() || !this.dirty()) return;
    const doc = this.doc();
    if (!doc) return;
    try {
      const bytes = await this.currentBytes();
      if (!bytes?.byteLength) return;
      const copy = bytes.buffer.slice(bytes.byteOffset, bytes.byteOffset + bytes.byteLength) as ArrayBuffer;
      await this.draftStore.put({
        id: this.draftId(doc),
        fileName: doc.fileName,
        app: doc.app,
        updatedAt: Date.now(),
        bytes: copy,
        erpDocId: this.erpDocId(),
      });
    } catch { /* private mode / quota: keep editing, never block */ }
  }

  async openDraftRecovery(): Promise<void> {
    this.draftRecoveryOpen.set(true);
    await this.refreshDrafts();
  }

  async refreshDrafts(): Promise<void> {
    this.draftsBusy.set(true);
    try {
      this.drafts.set(await this.draftStore.list());
    } catch {
      this.drafts.set([]);
    } finally {
      this.draftsBusy.set(false);
    }
  }

  async restoreDraft(record: OfficeDraftRecord): Promise<void> {
    if (!record.bytes?.byteLength) return;
    const file = new File([record.bytes], record.fileName, { type: 'application/octet-stream' });
    await this.openFile(file, true);
    this.dirty.set(true);
    this.draftRecoveryOpen.set(false);
    await this.persistDraft();
  }

  async deleteDraft(record: OfficeDraftRecord): Promise<void> {
    await this.deleteDraftById(record.id);
    await this.refreshDrafts();
  }

  private async deleteDraftById(id: string): Promise<void> {
    try { await this.draftStore.delete(id); } catch { /* ignore */ }
    if (this.draftRecoveryOpen()) await this.refreshDrafts();
  }

  async clearDrafts(): Promise<void> {
    try { await this.draftStore.clear(); } catch { /* ignore */ }
    await this.refreshDrafts();
  }

  private saveLocalDraftSnapshot(): void {
    if (!this.autoSaveDraft()) return;
    const doc = this.doc();
    if (!doc?.word) return;
    try {
      const preview = doc.word.blocks
        .slice(0, 60)
        .map((b) => b.kind === 'paragraph' ? acceptedText(b.paragraph) : '')
        .filter(Boolean)
        .join('\n')
        .slice(0, 16384);
      localStorage.setItem(OFFICE_DRAFT_KEY, JSON.stringify({
        fileName: doc.fileName,
        updatedAt: new Date().toISOString(),
        preview,
      }));
    } catch { /* quota */ }
  }

  private async currentBytes(): Promise<Uint8Array | null> {
    const doc = this.doc();
    const buffer = this.buffers();
    if (!doc) return null;
    if (doc.app === 'pdf') return buffer ? embedAnnotations(new Uint8Array(buffer), this.annotations()) : null;
    return this.serializeCurrent();
  }

  setPdfPage(page: number): void {
    const total = this.pdfPageCount();
    this.pdfPage.set(Math.max(1, Math.min(total, Math.round(page) || 1)));
  }

  nextPdfPage(): void {
    this.setPdfPage(this.pdfPage() + 1);
  }

  prevPdfPage(): void {
    this.setPdfPage(this.pdfPage() - 1);
  }

  rotatePdf(): void {
    this.pdfRotation.update((value) => (value + 90) % 360);
  }

  fitPdfWidth(): void {
    const scroll = this.hostRef.nativeElement.querySelector('.op-pdf-page-scroll') as HTMLElement | null;
    const available = Math.max(240, (scroll?.clientWidth ?? 800) - 48);
    const reader = this.pdfEngine();
    if (!reader) return;
    const size = reader.pageSize(this.pdfPage() - 1);
    const intrinsicSwap = size.rotate === 90 || size.rotate === 270;
    const originalWidthPt = intrinsicSwap ? size.heightPt : size.widthPt;
    const originalHeightPt = intrinsicSwap ? size.widthPt : size.heightPt;
    const effective = (((size.rotate + this.pdfRotation()) % 360) + 360) % 360;
    const swap = effective === 90 || effective === 270;
    const widthPx = ((swap ? originalHeightPt : originalWidthPt) * 96) / 72;
    this.zoom.set(Math.min(200, Math.max(50, Math.round((available / widthPx) * 100))));
  }

  async togglePdfFullscreen(): Promise<void> {
    const host = this.hostRef.nativeElement as HTMLElement;
    const stage = host.querySelector('.op-pdf-stage') as HTMLElement | null;
    try {
      if (document.fullscreenElement) await document.exitFullscreen();
      else await stage?.requestFullscreen?.();
    } catch {
      this.pdfFullscreen.set(false);
    }
  }

  printPdf(): void {
    window.print();
  }

  pdfThumbImage(page: number): string | null {
    return this.pdfThumbImages()[page] ?? null;
  }

  onPdfThumbsScroll(event: Event): void {
    const element = event.target as HTMLElement;
    const perItem = 176;
    const first = Math.max(1, Math.floor(element.scrollTop / perItem) - 1);
    const last = Math.min(this.pdfPageCount(), first + Math.ceil(element.clientHeight / perItem) + 3);
    for (let page = first; page <= last; page++) this.queuePdfThumb(page);
  }

  pdfRunSegments(run: PdfTextRun): Array<{ text: string; match: boolean }> {
    const query = this.pdfSearchQuery().trim();
    if (!query) return [{ text: run.text, match: false }];
    const lower = run.text.toLowerCase();
    const needle = query.toLowerCase();
    const segments: Array<{ text: string; match: boolean }> = [];
    let from = 0;
    while (from < run.text.length) {
      const at = lower.indexOf(needle, from);
      if (at < 0) break;
      if (at > from) segments.push({ text: run.text.slice(from, at), match: false });
      segments.push({ text: run.text.slice(at, at + needle.length), match: true });
      from = at + needle.length;
    }
    if (from < run.text.length) segments.push({ text: run.text.slice(from), match: false });
    return segments.length ? segments : [{ text: run.text, match: false }];
  }

  private schedulePdfRender(): void {
    const seq = ++this.pdfRenderSeq;
    this.pdfRenderAbort?.abort();
    const controller = new AbortController();
    this.pdfRenderAbort = controller;
    setTimeout(async () => {
      if (seq !== this.pdfRenderSeq) return;
      const reader = this.pdfEngine();
      const canvas = this.pdfCanvasRef?.nativeElement;
      if (!reader || !canvas) {
        if (reader && seq === this.pdfRenderSeq) setTimeout(() => this.schedulePdfRender(), 60);
        return;
      }
      this.pdfRendering.set(true);
      try {
        const result = await reader.renderPage(
          this.pdfPage() - 1,
          canvas,
          this.pdfPageWidthPx(),
          window.devicePixelRatio || 1,
          this.pdfRotation(),
          controller.signal,
        );
        if (seq !== this.pdfRenderSeq) return;
        this.pdfRuns.set(result.textRuns);
        this.pdfRenderError.set(null);
        this.pdfHasTextLayer.set(result.hasText);
      } catch (failure) {
        if (seq !== this.pdfRenderSeq) return;
        const code = failure && typeof failure === 'object' && 'code' in failure
          ? String((failure as { code: unknown }).code)
          : PdfEngineErrorCode.RenderFailed;
        // A cancelled render is the normal path when the user changes page or
        // zoom rapidly; it must not surface as an error.
        if (code !== PdfEngineErrorCode.RenderCancelled) {
          this.pdfRenderError.set(code);
          this.pdfRuns.set([]);
        }
      } finally {
        if (seq === this.pdfRenderSeq) {
          this.pdfRenderAbort = null;
          this.pdfRendering.set(false);
        }
      }
      this.queuePdfThumb(this.pdfPage());
      this.queuePdfThumb(this.pdfPage() - 1);
      this.queuePdfThumb(this.pdfPage() + 1);
    }, 0);
  }

  private queuePdfThumb(page: number): void {
    if (page < 1 || page > this.pdfPageCount()) return;
    if (this.pdfThumbImages()[page] || this.pdfThumbPending.has(page)) return;
    this.pdfThumbPending.add(page);
    this.pdfThumbQueue.push(page);
    this.pumpPdfThumbs();
  }

  private pumpPdfThumbs(): void {
    if (this.pdfThumbBusy) return;
    const page = this.pdfThumbQueue.shift();
    if (!page) return;
    const reader = this.pdfEngine();
    if (!reader) return;
    this.pdfThumbBusy = true;
    void reader.renderThumbnail(page - 1, 96)
      .then((url) => {
        this.pdfThumbImages.update((current) => ({ ...current, [page]: url }));
      })
      .catch(() => undefined)
      .finally(() => {
        this.pdfThumbPending.delete(page);
        this.pdfThumbBusy = false;
        if (this.pdfThumbQueue.length) setTimeout(() => this.pumpPdfThumbs(), 0);
      });
  }

  openPdfSearch(): void {
    if (this.app() !== 'pdf') return;
    this.pdfSearchOpen.set(true);
    this.ensurePdfTextIndex();
    setTimeout(() => {
      const input = this.hostRef.nativeElement.querySelector('.op-pdf-search-input') as HTMLInputElement | null;
      input?.focus();
      input?.select();
    });
  }

  closePdfSearch(): void {
    this.pdfSearchOpen.set(false);
  }

  updatePdfSearch(value: string): void {
    this.pdfSearchQuery.set(value);
    this.ensurePdfTextIndex();
    const hits = searchPdfPages(this.pdfTextPages(), value);
    this.pdfSearchHits.set(hits);
    this.pdfSearchIndex.set(0);
    if (hits.length) this.setPdfPage(hits[0].page);
  }

  private ensurePdfTextIndex(): void {
    const reader = this.pdfEngine();
    if (!reader || this.pdfIndexStarted) return;
    this.pdfIndexStarted = true;
    this.pdfIndexCancelled = false;
    this.pdfIndexing.set(true);
    this.pdfIndexProgress.set({ done: 0, total: reader.pageCount });
    void (async () => {
      const pages: PdfTextPage[] = [];
      for (let index = 0; index < reader.pageCount; index++) {
        if (this.pdfIndexCancelled) return;
        pages.push({ page: index + 1, text: await reader.pageText(index) });
        if (index % 8 === 0) this.pdfTextPages.set([...pages]);
        if (index % 8 === 7) this.pdfIndexProgress.set({ done: index + 1, total: reader.pageCount });
        if (index % 16 === 15) await new Promise((resolve) => setTimeout(resolve, 0));
      }
      if (this.pdfIndexCancelled) return;
      this.pdfTextPages.set(pages);
      this.pdfHasTextLayer.set(pages.some((page) => page.text.trim().length > 0));
      if (this.pdfSearchQuery().trim()) this.updatePdfSearch(this.pdfSearchQuery());
    })().finally(() => {
      this.pdfIndexing.set(false);
      this.pdfIndexProgress.set(null);
    });
  }

  cancelPdfIndex(): void {
    this.pdfIndexCancelled = true;
    this.pdfIndexStarted = false;
    this.pdfIndexing.set(false);
    this.pdfIndexProgress.set(null);
  }

  /**
   * Opens the PDF through the engine chain. Encrypted files either show the
   * password panel (decrypt-capable engine) or the controlled
   * `OFFICE_PDF_ENCRYPTED_REQUIRES_ENGINE` error; passwords are never stored.
   */
  private openPdfForDocument(bytes: ArrayBuffer, password?: string): Promise<void> {
    const seq = ++this.pdfEngineSeq;
    this.pdfOpenAbort?.abort();
    const abort = new AbortController();
    this.pdfOpenAbort = abort;
    const pending = openPdfEngine(
      bytes,
      this.pdfEnginePreferences({ signal: abort.signal }),
      { password, signal: abort.signal },
    )
      .then((engine) => {
        if (seq !== this.pdfEngineSeq || abort.signal.aborted) {
          engine.dispose();
          return;
        }
        this.installPdfEngine(engine);
      })
      .catch((failure: unknown) => {
        if (seq !== this.pdfEngineSeq || abort.signal.aborted) return;
        const code = this.engineErrorCode(failure);
        if (code === PdfEngineErrorCode.PasswordRequired) {
          this.pdfPasswordRequired.set(true);
          this.pdfPasswordError.set(null);
          this.pdfRenderError.set(null);
          return;
        }
        if (code === PdfEngineErrorCode.RenderCancelled) return;
        this.pdfPasswordRequired.set(false);
        this.pdfRenderError.set(code);
      })
      .finally(() => {
        if (this.pdfOpenAbort === abort) this.pdfOpenAbort = null;
      });
    this.pdfOpenPending = pending;
    return pending;
  }

  /** Submits a password once; the input is cleared and the value is not kept. */
  async submitPdfPassword(input: HTMLInputElement): Promise<void> {
    const password = input.value;
    const buffer = this.buffers();
    if (!password || !buffer) return;
    this.pdfDecryptAbort?.abort();
    const abort = new AbortController();
    this.pdfDecryptAbort = abort;
    this.pdfPasswordBusy.set(true);
    this.pdfPasswordError.set(null);
    this.pdfDecryptProgress.set({ loaded: 0, total: null });
    const seq = ++this.pdfEngineSeq;
    try {
      // The engine chain reports progress only when the server decrypt fallback
      // actually runs; local password attempts keep the panel indeterminate.
      const decryptOptions: PdfDecryptOptions = {
        signal: abort.signal,
        onProgress: (loaded, total) => {
          if (seq === this.pdfEngineSeq && !abort.signal.aborted) {
            this.pdfDecryptProgress.set({ loaded, total });
          }
        },
      };
      const engine = await openPdfEngine(
        new Uint8Array(buffer),
        this.pdfEnginePreferences(decryptOptions),
        { password, signal: abort.signal },
      );
      if (seq !== this.pdfEngineSeq) {
        engine.dispose();
        return;
      }
      this.installPdfEngine(engine);
    } catch (failure) {
      if (seq !== this.pdfEngineSeq || abort.signal.aborted) return;
      const code = this.engineErrorCode(failure);
      this.pdfPasswordError.set(code === PdfEngineErrorCode.PasswordRequired
        ? PdfEngineErrorCode.InvalidPassword
        : code);
    } finally {
      if (this.pdfDecryptAbort === abort) this.pdfDecryptAbort = null;
      input.value = '';
      if (seq === this.pdfEngineSeq) {
        this.pdfPasswordBusy.set(false);
        this.pdfDecryptProgress.set(null);
      }
    }
  }

  /** Aborts an in-flight server decrypt without closing the password panel. */
  cancelPdfDecrypt(): void {
    if (!this.pdfDecryptAbort && !this.pdfPasswordBusy()) return;
    this.pdfDecryptAbort?.abort();
    this.pdfDecryptAbort = null;
    this.pdfEngineSeq += 1;
    this.pdfPasswordBusy.set(false);
    this.pdfDecryptProgress.set(null);
  }

  cancelPdfPassword(): void {
    this.cancelPdfDecrypt();
    this.pdfPasswordRequired.set(false);
    this.pdfPasswordError.set(null);
    this.pdfPasswordBusy.set(false);
    this.pdfRenderError.set(PdfEngineErrorCode.EncryptedRequiresEngine);
  }

  private installPdfEngine(engine: PdfEngine): void {
    this.pdfEngine.set(engine);
    this.pdfEngineKind.set(engine.kind);
    this.pdfCapabilities.set(engine.capabilities());
    this.pdfPasswordRequired.set(false);
    this.pdfPasswordError.set(null);
    this.pdfPasswordBusy.set(false);
    this.pdfDecryptProgress.set(null);
    this.pdfRenderError.set(null);
    this.pdfIndexStarted = false;
    this.pdfIndexCancelled = false;
    this.schedulePdfRender();
  }

  private disposePdfEngine(): void {
    this.pdfEngineSeq += 1;
    this.pdfRenderSeq += 1;
    this.pdfRenderAbort?.abort();
    this.pdfRenderAbort = null;
    this.pdfOpenAbort?.abort();
    this.pdfOpenAbort = null;
    this.pdfDecryptAbort?.abort();
    this.pdfDecryptAbort = null;
    this.pdfEngine()?.dispose();
    this.pdfEngine.set(null);
    this.pdfEngineKind.set(null);
    this.pdfCapabilities.set(null);
    this.pdfPasswordRequired.set(false);
    this.pdfPasswordError.set(null);
    this.pdfPasswordBusy.set(false);
    this.pdfDecryptProgress.set(null);
  }

  private pdfEnginePreferences(decryptOptions?: PdfDecryptOptions): PdfEnginePreferences {
    const config = resolveOfficeRuntimeConfig();
    return {
      preferWorker: config.pdfWorkerEnabled,
      server: createHttpPdfServerTransport(this.http, config.pdfServerFallbackUrl) ?? undefined,
      decrypt: createHttpPdfDecryptor(this.http, config.pdfDecryptUrl) ?? undefined,
      decryptOptions,
    };
  }

  private engineErrorCode(failure: unknown): string {
    return failure && typeof failure === 'object' && 'code' in failure
      ? String((failure as { code: unknown }).code)
      : PdfEngineErrorCode.RenderFailed;
  }

  private assertOfficeFileSize(fileName: string, size: number): void {
    const config = resolveOfficeRuntimeConfig();
    const limit = isPdfFileName(fileName) ? config.pdfMaxBytes : config.fileMaxBytes;
    if (size > limit) throw new Error('OFFICE_FILE_TOO_LARGE');
  }

  cancelDocLoad(): void {
    this.docLoadSeq += 1;
    this.docLoadAbort?.abort();
    this.docLoadAbort = null;
    this.pdfOpenAbort?.abort();
    this.pdfOpenAbort = null;
    this.pdfDecryptAbort?.abort();
    this.pdfDecryptAbort = null;
    this.pdfEngineSeq += 1;
    this.pdfDecryptProgress.set(null);
    this.pdfPasswordBusy.set(false);
    this.docLoadCancel$.next();
    this.busy.set(false);
    this.docLoadProgress.set(null);
    // A PDF document is mounted before its engine finishes opening. Cancelling
    // at that point would leave the empty "loading" shell forever, so drop the
    // half-opened document instead of showing a stale viewer.
    if (this.app() === 'pdf' && !this.pdfEngine()) {
      this.revokePdf();
      this.doc.set(null);
      this.buffers.set(null);
      this.pdfPasswordRequired.set(false);
      this.pdfPasswordError.set(null);
      this.pdfRenderError.set(null);
    }
  }

  nextPdfHit(): void {
    const hits = this.pdfSearchHits();
    if (!hits.length) return;
    const next = (this.pdfSearchIndex() + 1) % hits.length;
    this.pdfSearchIndex.set(next);
    this.setPdfPage(hits[next].page);
  }

  prevPdfHit(): void {
    const hits = this.pdfSearchHits();
    if (!hits.length) return;
    const prev = (this.pdfSearchIndex() - 1 + hits.length) % hits.length;
    this.pdfSearchIndex.set(prev);
    this.setPdfPage(hits[prev].page);
  }

  onPdfSearchEnter(event: KeyboardEvent): void {
    event.preventDefault();
    if (event.shiftKey) this.prevPdfHit();
    else this.nextPdfHit();
  }

  pdfPageText(page: number): string {
    return this.pdfTextPages().find((item) => item.page === page)?.text ?? '';
  }

  pdfPageNumbers(): number[] {
    return Array.from({ length: Math.max(1, this.pdfPageCount()) }, (_, index) => index + 1);
  }

  setAnnotationTool(tool: 'select' | PdfAnnotationType | 'eraser'): void {
    this.annotationTool.set(tool);
    this.pendingNote.set(null);
    this.noteDraft.set('');
  }

  onAnnotationPointerDown(event: PointerEvent): void {
    const point = this.annotationPoint(event);
    if (!point) return;
    const tool = this.annotationTool();
    if (tool === 'highlight') {
      this.annotationStart = point;
      this.annotationPreview.set({
        id: 'preview', page: this.pdfPage(), type: 'highlight', color: this.annotationColor(),
        x: point.x, y: point.y, width: 0, height: 0,
      });
      try { (event.currentTarget as Element).setPointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
    } else if (tool === 'ink') {
      this.annotationPoints = [point];
      this.annotationPreview.set({
        id: 'preview', page: this.pdfPage(), type: 'ink', color: this.annotationColor(),
        x: point.x, y: point.y, points: [point],
      });
      try { (event.currentTarget as Element).setPointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
    } else if (tool === 'note') {
      this.pendingNote.set(point);
    }
  }

  onAnnotationPointerMove(event: PointerEvent): void {
    const tool = this.annotationTool();
    const point = this.annotationPoint(event);
    if (!point) return;
    if (tool === 'highlight' && this.annotationStart) {
      const start = this.annotationStart;
      this.annotationPreview.set({
        id: 'preview', page: this.pdfPage(), type: 'highlight', color: this.annotationColor(),
        x: Math.min(start.x, point.x), y: Math.min(start.y, point.y),
        width: Math.abs(point.x - start.x), height: Math.abs(point.y - start.y),
      });
    } else if (tool === 'ink' && this.annotationPoints.length) {
      this.annotationPoints = [...this.annotationPoints, point];
      this.annotationPreview.set({
        id: 'preview', page: this.pdfPage(), type: 'ink', color: this.annotationColor(),
        x: this.annotationPoints[0].x, y: this.annotationPoints[0].y, points: this.annotationPoints,
      });
    }
  }

  onAnnotationPointerUp(event: PointerEvent): void {
    const preview = this.annotationPreview();
    const tool = this.annotationTool();
    if (tool === 'highlight' && preview && (preview.width ?? 0) > 0.004 && (preview.height ?? 0) > 0.004) {
      this.commitAnnotation(createAnnotation({
        page: preview.page, type: 'highlight', color: preview.color,
        x: preview.x, y: preview.y, width: preview.width, height: preview.height,
      }));
    } else if (tool === 'ink' && this.annotationPoints.length > 1) {
      const first = this.annotationPoints[0];
      this.commitAnnotation(createAnnotation({
        page: this.pdfPage(), type: 'ink', color: this.annotationColor(),
        x: first.x, y: first.y, points: this.annotationPoints, author: this.authorName(),
      }));
    }
    this.annotationPreview.set(null);
    this.annotationStart = null;
    this.annotationPoints = [];
    try { (event.currentTarget as Element).releasePointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
  }

  addNote(): void {
    const pending = this.pendingNote();
    const text = this.noteDraft().trim();
    if (!pending || !text) return;
    this.commitAnnotation(createAnnotation({
      page: this.pdfPage(), type: 'note', color: this.annotationColor(),
      x: pending.x, y: pending.y, text, author: this.authorName(),
    }));
    this.pendingNote.set(null);
    this.noteDraft.set('');
  }

  eraseAnnotation(annotation: PdfAnnotation): void {
    if (this.annotationTool() !== 'eraser') return;
    this.annotations.set(removeAnnotation(this.annotations(), annotation.id));
    this.persistAnnotations();
  }

  clearPageAnnotations(): void {
    this.annotations.set(this.annotations().filter((annotation) => annotation.page !== this.pdfPage()));
    this.persistAnnotations();
  }

  annotationPointsValue(annotation: PdfAnnotation): string {
    return (annotation.points ?? []).map((point) => `${point.x * 1000},${point.y * 1000}`).join(' ');
  }

  private commitAnnotation(annotation: PdfAnnotation): void {
    this.annotations.set(addAnnotation(this.annotations(), annotation));
    this.persistAnnotations();
  }

  private persistAnnotations(): void {
    if (this.annotationKey) localStorage.setItem(this.annotationKey, serializeAnnotations(this.annotations()));
    this.dirty.set(true);
  }

  private annotationPoint(event: PointerEvent | MouseEvent): { x: number; y: number } | null {
    const target = event.currentTarget as SVGElement | null;
    if (!target) return null;
    const rect = target.getBoundingClientRect();
    if (!rect.width || !rect.height) return null;
    return {
      x: Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width)),
      y: Math.max(0, Math.min(1, (event.clientY - rect.top) / rect.height)),
    };
  }

  private async serializeCurrent(): Promise<Uint8Array | null> {
    const doc = this.doc();
    const buffer = this.buffers();
    if (!doc || doc.app === 'pdf') return null;
    if (doc.app === 'word') return saveDocx(doc.word!, buffer ?? null);
    if (doc.app === 'excel') {
      return doc.fileName.toLowerCase().endsWith('.csv')
        ? saveCsv(doc.excel!)
        : saveXlsx(doc.excel!, doc.excel!.readOnlyLegacy ? null : (buffer ?? null));
    }
    return savePptx(doc.ppt!, buffer ?? null);
  }

  onChromeMouseDown(event: MouseEvent): void {
    const target = event.target as HTMLElement | null;
    if (!target?.closest('input, textarea, select, [contenteditable="true"]')) {
      event.preventDefault();
    }
  }

  @HostListener('document:selectionchange')
  onSelectionChange(): void {
    if (this.app() !== 'word' || this.inkOpen() || this.wordLocked()) {
      this.miniToolbar.set(null);
      return;
    }
    const selection = window.getSelection();
    if (!selection || !selection.rangeCount) {
      this.miniToolbar.set(null);
      return;
    }
    const range = selection.getRangeAt(0);
    const anchor = range.commonAncestorContainer;
    const element = anchor.nodeType === Node.ELEMENT_NODE ? anchor as Element : anchor.parentElement;
    if (!element?.closest('.op-word-stage')) {
      this.miniToolbar.set(null);
      return;
    }
    this.captureWordSelection();
    if (selection.isCollapsed) {
      this.miniToolbar.set(null);
      return;
    }
    const rect = range.getBoundingClientRect();
    if (!rect.width && !rect.height) {
      this.miniToolbar.set(null);
      return;
    }
    this.miniToolbar.set({
      x: Math.min(Math.max(8, rect.left), Math.max(8, window.innerWidth - 360)),
      y: Math.max(8, rect.top - 42),
    });
  }

  @HostListener('document:pointerdown', ['$event'])
  onDocumentPointerDown(event: PointerEvent): void {
    const target = event.target as HTMLElement | null;
    if (target && !target.closest('aside')) {
      const trigger = target.closest('button, [role="button"]') as HTMLElement | null;
      if (trigger) this.panelFocusReturn = trigger;
      // Below the dock breakpoint panels float over the canvas, so a click on the
      // document dismisses them the way a scrim tap does.
      if (this.compactShell() && this.activePanelId()) this.closeRightWordPanels();
    }
    if (target?.closest('.op-word-stage')
      && !target.closest('.op-word-image, .op-word-textbox, .op-word-float, .op-word-float-image, .op-word-float-box')
      && (this.selectedWordInline() || this.selectedWordFloats().length)) {
      this.clearWordObjectSelection();
    }
    if (this.miniToolbar() && !target?.closest('.op-word-stage, .op-mini-toolbar')) {
      this.miniToolbar.set(null);
    }
    if (this.wordContextMenu() && !target?.closest('.op-context-menu')) {
      this.wordContextMenu.set(null);
    }
    if (this.excelContextMenu() && !target?.closest('.op-excel-ctx')) {
      this.excelContextMenu.set(null);
    }
    if (this.sheetTabMenu() && !target?.closest('.op-sheet-ctx, .op-sheet-tab')) {
      this.sheetTabMenu.set(null);
    }
    if (this.activePopover() && !target?.closest('.op-popover, .op-rb-pop-trigger')) {
      this.activePopover.set(null);
    }
    if (this.caretMenu() && !target?.closest('.op-rb-menu, .op-rb-caret, .op-rb-overflow')) {
      this.caretMenu.set(null);
    }
    if (this.ribbonOverlayOpen() && !target?.closest('.op-tabstrip, .op-ribbon-word, .op-ribbon-excel, .op-popover, .op-rb-menu')) {
      this.ribbonOverlayOpen.set(false);
    }
    if (this.fileMenuOpen() && !target?.closest('.op-word-file-dropdown, .op-file-tab, .op-backstage')) {
      this.fileMenuOpen.set(false);
    }
    if (this.commandSearchOpen() && !target?.closest('.op-command-wrap')) {
      this.commandSearchOpen.set(false);
    }
    if ((this.recentRowMenu() || this.erpRowMenu() || this.shareRowMenu()) && !target?.closest('.op-data-ctx, .op-data-ctx-btn')) {
      this.recentRowMenu.set(null);
      this.erpRowMenu.set(null);
      this.shareRowMenu.set(null);
    }
  }

  @HostListener('window:resize')
  onWindowResize(): void {
    this.compactShell.set(window.innerWidth < 1180);
    this.scheduleRulerAlign();
    this.scheduleRibbonOverflowMeasure();
  }

  @HostListener('window:popstate')
  onPopState(): void {
    const params = new URLSearchParams(location.search);
    this.applyUrlState(params);
  }

  @HostListener('document:keydown', ['$event'])
  onKeydown(event: KeyboardEvent): void {
    const active = document.activeElement as HTMLElement | null;
    const inFormField = !!active && (active.tagName === 'INPUT' || active.tagName === 'TEXTAREA' || active.tagName === 'SELECT');
    const inSecondaryEditable = Boolean(active?.isContentEditable && !active.closest('.op-word-stage, .op-word-page, .op-word-header-edit, .op-word-footer-edit'));
    const inAnyInput = inFormField || inSecondaryEditable;
    const inFindPane = Boolean(active?.closest('.op-word-nav'));

    if (event.key === 'Escape') {
      if (this.activePopover()) {
        if (active?.closest('.op-popover')) active.blur();
        this.activePopover.set(null);
        return;
      }
      if (this.caretMenu()) { this.caretMenu.set(null); return; }
      if (this.fileMenuOpen()) { this.fileMenuOpen.set(false); return; }
      if (this.wordContextMenu()) { this.wordContextMenu.set(null); return; }
      if (this.excelContextMenu()) { this.excelContextMenu.set(null); return; }
      if (this.sheetTabMenu()) { this.sheetTabMenu.set(null); return; }
      if (this.renamingSheetIndex() !== null) { this.cancelRenameSheet(); return; }
      if (this.excelFormatPainter()) { this.excelFormatPainter.set(null); return; }
      if (this.pictureCropMode()) { this.pictureCropMode.set(false); this.pictureCropDraft.set(null); return; }
      if (this.commandSearchOpen()) { this.toggleCommandSearch(false); return; }
      if (this.activePanelId() || this.activeExcelPanelId()) { this.closeActiveWordPanel(); return; }
    }
    if ((event.ctrlKey || event.metaKey) && event.altKey && event.key.toLowerCase() === 'v' && this.app() === 'excel' && !inAnyInput && !this.excelEditing() && !this.excelReadOnly()) {
      event.preventDefault();
      this.positionPopover('excelPasteSpecial', { left: 120, right: 320, top: 72, bottom: 112 }, false, 224);
      return;
    }
    if ((event.ctrlKey || event.metaKey) && !event.altKey && this.app() === 'excel' && !inAnyInput && !this.excelEditing()) {
      const ek = event.key.toLowerCase();
      if (ek === 'z') {
        event.preventDefault();
        if (event.shiftKey) this.redoExcel();
        else this.undoExcel();
        return;
      }
      if (ek === 'y') { event.preventDefault(); this.redoExcel(); return; }
      if (ek === 'f') {
        event.preventDefault();
        if (!this.excelDataOpen()) this.toggleExcelData();
        return;
      }
      if (event.shiftKey && ek === 'l' && !this.excelReadOnly()) {
        event.preventDefault();
        if (this.excelFilter()) this.clearExcelFilter();
        else this.applyExcelFilter();
        return;
      }
      if (ek === '1' && event.shiftKey && !this.excelReadOnly()) {
        event.preventDefault();
        this.setExcelNumberFormat('#,##0.00');
        return;
      }
      if (ek === '1' && !event.shiftKey && !this.excelReadOnly()) {
        event.preventDefault();
        this.toggleExcelFormat();
        return;
      }
      if (!this.excelReadOnly()) {
        if (ek === 'b') { event.preventDefault(); this.applyExcelFormat({ bold: !this.selectedExcelStyle().bold }); return; }
        if (ek === 'i') { event.preventDefault(); this.applyExcelFormat({ italic: !this.selectedExcelStyle().italic }); return; }
        if (ek === 'u') { event.preventDefault(); this.applyExcelFormat({ underline: !this.selectedExcelStyle().underline }); return; }
        if (ek === 'k') { event.preventDefault(); this.openExcelHyperlinkPopover(); return; }
        if (ek === 'x') { event.preventDefault(); this.cutExcelSelection(); return; }
        if (event.shiftKey && event.key === '%') { event.preventDefault(); this.setExcelNumberFormat('0%'); return; }
        if (event.shiftKey && event.key === '$') { event.preventDefault(); this.setExcelNumberFormat('$#,##0.00'); return; }
        if (event.shiftKey && event.key === '#') { event.preventDefault(); this.setExcelNumberFormat('mm-dd-yy'); return; }
        if (event.shiftKey && event.key === '!') { event.preventDefault(); this.setExcelNumberFormat('#,##0.00'); return; }
        if (event.shiftKey && event.key === '^') { event.preventDefault(); this.setExcelNumberFormat('0.00E+00'); return; }
      }
    }
    if (event.altKey && !event.ctrlKey && !event.metaKey && event.key.toLowerCase() === 'q' && this.doc() && !inAnyInput) {
      event.preventDefault();
      this.toggleCommandSearch(true);
      return;
    }
    if (this.presenting()) {
      if (event.key === 'Escape') { event.preventDefault(); this.exitPresent(); return; }
      if (event.key === 'ArrowRight' || event.key === ' ' || event.key === 'PageDown') { event.preventDefault(); this.advancePresent(1); return; }
      if (event.key === 'ArrowLeft' || event.key === 'PageUp') { event.preventDefault(); this.advancePresent(-1); return; }
      return;
    }
    if (this.app() === 'ppt' && this.ppt() && !inAnyInput && !active?.isContentEditable) {
      if (event.key === 'F5') {
        event.preventDefault();
        void this.present(event.shiftKey ? this.selectedSlide() : 0);
        return;
      }
      if (event.key === 'Escape' && this.pptPanel() !== 'none') {
        event.preventDefault();
        this.pptPanel.set('none');
        return;
      }
      const mod = event.ctrlKey || event.metaKey;
      if (mod && event.key.toLowerCase() === 'f') {
        event.preventDefault();
        this.pptPanel.set('find');
        return;
      }
      if (this.pptReadOnly()) return;
      if (mod && event.key.toLowerCase() === 'z') {
        event.preventDefault();
        if (event.shiftKey) this.redoPpt();
        else this.undoPpt();
        return;
      }
      if (mod && event.key.toLowerCase() === 'y') { event.preventDefault(); this.redoPpt(); return; }
      if (mod && event.key.toLowerCase() === 'd') { event.preventDefault(); this.handlePptShapeAction({ action: 'duplicate', shapeIds: this.pptSelectedShapeIds() }); return; }
      if (event.key === 'Delete' && this.pptSelectedShapeIds().length) {
        event.preventDefault();
        this.handlePptShapeAction({ action: 'delete', shapeIds: this.pptSelectedShapeIds() });
        return;
      }
      if (['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown'].includes(event.key) && this.pptSelectedShapeIds().length) {
        event.preventDefault();
        const step = event.shiftKey ? 10 : 1;
        const dx = event.key === 'ArrowLeft' ? -step : event.key === 'ArrowRight' ? step : 0;
        const dy = event.key === 'ArrowUp' ? -step : event.key === 'ArrowDown' ? step : 0;
        const slide = this.currentSlide();
        if (slide) {
          this.pushPptHistory();
          for (const id of this.pptSelectedShapeIds()) {
            const s = slide.shapes.find((item) => item.id === id);
            if (s) updatePptShapeGeometry(slide, id, { x: s.x + dx, y: s.y + dy });
          }
          this.pptTick.update((v) => v + 1);
          this.dirty.set(true);
        }
        return;
      }
    }
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'f' && this.app() === 'pdf' && !inAnyInput) {
      event.preventDefault();
      this.openPdfSearch();
      return;
    }
    if ((event.ctrlKey || event.metaKey) && !event.altKey && this.app() === 'word') {
      const k = event.key.toLowerCase();
      if (k === 'f' && (!inAnyInput || inFindPane)) {
        event.preventDefault();
        this.openNavTab('find');
        return;
      }
      if (k === 'h' && (!inAnyInput || inFindPane)) {
        event.preventDefault();
        this.openNavTab('replace');
        return;
      }
      if (k === 'g' && !inAnyInput) {
        event.preventDefault();
        this.openGoToPagePopover();
        return;
      }
    }
    if (this.app() === 'word' && (event.key === 'Delete' || event.key === 'Backspace') && this.selectedWordObject()) {
      if (!inAnyInput && !this.wordLocked()) {
        event.preventDefault();
        this.deleteWordObject();
        return;
      }
    }
    if (this.app() === 'word' && event.key === 'F3' && event.shiftKey && !event.ctrlKey && !event.altKey) {
      if (!inAnyInput && !this.wordLocked()) {
        event.preventDefault();
        const nextMode = this.lastCaseMode() === 'upper' ? 'lower' : this.lastCaseMode() === 'lower' ? 'capitalize' : 'upper';
        this.changeWordCase(nextMode);
        return;
      }
    }
    if (this.app() === 'word' && (event.ctrlKey || event.metaKey) && event.altKey && !event.getModifierState?.('AltGraph')) {
      if (inAnyInput || this.wordLocked()) return;
      const k = event.key.toLowerCase();
      if (k === 'm') { event.preventDefault(); this.openCommentCompose(); return; }
      if (k === '1') { event.preventDefault(); this.setWordStyle('Heading1'); return; }
      if (k === '2') { event.preventDefault(); this.setWordStyle('Heading2'); return; }
      if (k === '3') { event.preventDefault(); this.setWordStyle('Heading3'); return; }
      if (k === 'f') { event.preventDefault(); this.insertWordNote('footnote'); return; }
      if (k === 'd') { event.preventDefault(); this.insertWordNote('endnote'); return; }
    }
    if (this.app() === 'word' && event.key === 'F7' && !inAnyInput) {
      event.preventDefault();
      this.toggleSpell();
      return;
    }
    if (this.app() === 'word' && (event.ctrlKey || event.metaKey) && !event.altKey) {
      const editing = inAnyInput || Boolean(active?.isContentEditable);
      const key = event.key.toLowerCase();
      if (!inAnyInput) {
        if (event.shiftKey) {
          // Word: Ctrl+Shift+E tracking, +L bullets, +N Normal, +>/< font size, +M unindent, +C/+V painter/plain, +* marks, +D double underline, +K smallCaps, +A allCaps.
          if (key === 'c') { event.preventDefault(); this.copyWordFormat(); return; }
          if (event.key === '*' || event.key === '8') { event.preventDefault(); this.toggleShowMarks(); return; }
          const mutatingShift = ['e', 'l', 'n', 'd', 'k', 'a', '>', '.', '<', ',', 'm', 'v', '+', '='].includes(key)
            || ['>', '<', '+', '='].includes(event.key);
          if (!mutatingShift) return;
          if (this.wordLocked()) { event.preventDefault(); return; }
          if (key === 'e') { event.preventDefault(); this.toggleTracking(); return; }
          if (key === 'l') { event.preventDefault(); this.toggleWordList('bullet'); return; }
          if (key === 'n') { event.preventDefault(); this.setWordStyle('Normal'); return; }
          if (key === 'd') { event.preventDefault(); this.applyWordRunFormat({ underlineStyle: 'double', underline: true }); return; }
          if (key === 'k') { event.preventDefault(); this.applyWordRunFormat({ smallCaps: !this.selectedWordRun()?.smallCaps }); return; }
          if (key === 'a') { event.preventDefault(); this.applyWordRunFormat({ caps: !this.selectedWordRun()?.caps }); return; }
          if (event.key === '>' || key === '.') { event.preventDefault(); this.growWordFont(1); return; }
          if (event.key === '<' || key === ',') { event.preventDefault(); this.growWordFont(-1); return; }
          if (key === 'm') { event.preventDefault(); this.indentWordParagraph(-720); return; }
          if (key === 'v') {
            event.preventDefault();
            const idx = this.selectedParagraph();
            if (this.wordPainter() && idx !== null) this.applyWordPainter(idx);
            else void this.pasteWordText('plain');
            return;
          }
          if (event.key === '+' || event.key === '=') { event.preventDefault(); this.toggleWordVertAlign('superscript'); return; }
        }
        if (key === 'a' && !event.shiftKey) { event.preventDefault(); this.selectAllWord(); return; }
        if (key === 'p') { event.preventDefault(); this.print(); return; }
        if (this.wordLocked() && ['b', 'i', 'u', 'm', 'k', 'e', 'l', 'r', 'j', '1', '2', '5', 'q', 't', '[', ']', '=', ' '].includes(key)) {
          event.preventDefault();
          return;
        }
        if (event.key === 'Enter') { if (!this.wordLocked()) { event.preventDefault(); this.addPageBreak(); } return; }
        if (event.key === ']') { event.preventDefault(); this.growWordFont(1, true); return; }
        if (event.key === '[') { event.preventDefault(); this.growWordFont(-1, true); return; }
        if (event.key === '=' && !event.shiftKey) { event.preventDefault(); this.toggleWordVertAlign('subscript'); return; }
        if (event.code === 'Space' || event.key === ' ') { event.preventDefault(); this.clearWordCharacterFormatting(); return; }
        if (key === 'q') { event.preventDefault(); this.applyWordParagraphFormat({ align: 'left', indent: 0, indentRight: 0 }); return; }
        if (key === 't') { event.preventDefault(); this.applyWordSpecialIndent(this.currentWordSpecialIndent() === 'hanging' ? 'none' : 'hanging'); return; }
        if (key === 'm' && !event.shiftKey) { event.preventDefault(); this.indentWordParagraph(720); return; }
        if (key === 'k') { event.preventDefault(); this.toggleLink(); return; }
        if (key === 'e') { event.preventDefault(); this.applyWordAlignment('center'); return; }
        if (key === 'l') { event.preventDefault(); this.applyWordAlignment('left'); return; }
        if (key === 'r') { event.preventDefault(); this.applyWordAlignment('right'); return; }
        if (key === 'j') { event.preventDefault(); this.applyWordAlignment('justify'); return; }
        if (key === '1') { event.preventDefault(); this.setWordLineSpacing(1); return; }
        if (key === '2') { event.preventDefault(); this.setWordLineSpacing(2); return; }
        if (key === '5') { event.preventDefault(); this.setWordLineSpacing(1.5); return; }
        if (key === 'b' || key === 'i' || key === 'u') {
          event.preventDefault();
          this.runWordCommand(key === 'b' ? 'bold' : key === 'i' ? 'italic' : 'underline');
          return;
        }
        if (!this.wordLocked() && key === 'z' && (!editing || active?.closest('.op-word-stage, .op-word-page'))) {
          if (!event.shiftKey && this.typingSyncTimer !== null && active?.closest('.op-word-stage, .op-word-page')) {
            this.flushPendingWordDomSync(false);
          }
          if (event.shiftKey ? this.canRedoWord() : this.canUndoWord()) {
            event.preventDefault();
            this.wordTypingUndoPushed = false;
            if (event.shiftKey) this.redoWord(); else this.undoWord();
            return;
          }
        }
        if (!this.wordLocked() && key === 'y' && (!editing || active?.closest('.op-word-stage, .op-word-page'))) {
          if (this.canRedoWord()) {
            event.preventDefault();
            this.wordTypingUndoPushed = false;
            this.redoWord();
            return;
          }
        }
      }
    }
    if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 's' && this.doc()) {
      event.preventDefault();
      if (this.erpDocId()) void this.saveToErp();
      else void this.save();
    }
  }

  onWordBlur(block: WordBlock, event: Event): void {
    if (this.wordStructureEdit) return;
    if (block.kind !== 'paragraph' || paragraphHasPageBreak(block.paragraph)) return;
    const target = event.target as HTMLElement;
    const text = target.innerText.replace(/\u00a0/g, ' ');
    if (text === block.paragraph.runs.filter((run) => !run.imagePath).map((run) => run.text).join('')) return;
    this.pushWordHistory();
    const firstRun = block.paragraph.runs.find((run) => !run.imagePath) ?? { text: '' };
    const images = block.paragraph.runs.filter((run) => run.imagePath);
    block.paragraph.runs = [{ ...firstRun, text }, ...images];
    if (block.paragraph.xmlNode) {
      if (this.tracking()) {
        trackEdit(block.paragraph.xmlNode, text, this.authorName());
        this.refreshRevisions();
        this.refreshWordText();
        this.revisionTick.update((value) => value + 1);
        this.wordRenderKey.update((value) => value + 1);
      } else {
        this.patchParagraphText(block.paragraph.xmlNode, text);
      }
    }
    this.recomputeWordCount();
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }

  onWordParagraphKeydown(index: number, event: KeyboardEvent): void {
    const paragraph = event.currentTarget as HTMLElement | null;
    this.handleWordParagraphKey(index, paragraph, event);
  }

  onWordStageMouseDown(event: MouseEvent): void {
    if (event.button === 0) {
      this.wordPointerDownPt = { x: event.clientX, y: event.clientY };
    }
  }

  onWordPageKeydown(event: KeyboardEvent): void {
    const target = event.target as HTMLElement | null;
    let paragraph = target?.closest<HTMLElement>('.op-word-p, p[data-cell-block], p[data-nested-path]') ?? null;
    if (!paragraph) {
      const selection = window.getSelection();
      const anchor = selection?.anchorNode ?? null;
      const element = anchor?.nodeType === Node.TEXT_NODE ? anchor.parentElement : anchor as HTMLElement | null;
      paragraph = element?.closest<HTMLElement>('.op-word-p, p[data-cell-block], p[data-nested-path]') ?? null;
    }
    if (!paragraph) {
      const multi = this.wordMultiSelection();
      if (multi) {
        paragraph = this.findWordParagraphElementForOffset(multi.startParagraph, multi.startOffset);
      }
    }
    if (!paragraph) return;
    if (paragraph.hasAttribute('data-nested-path')) {
      this.handleNestedCellKey(paragraph, event);
      return;
    }
    if (paragraph.hasAttribute('data-cell-block')) {
      this.handleWordCellKey(paragraph, event);
      return;
    }
    const index = Number(paragraph.getAttribute('data-paragraph'));
    if (!Number.isFinite(index)) return;
    this.handleWordParagraphKey(index, paragraph, event);
  }

  private handleNestedCellKey(paragraph: HTMLElement, event: KeyboardEvent): void {
    if (this.wordComposing || event.isComposing) return;
    const word = this.word();
    const path = paragraph.getAttribute('data-nested-path');
    const row = Number(paragraph.getAttribute('data-cell-row'));
    const col = Number(paragraph.getAttribute('data-cell-col'));
    const pIdx = Number(paragraph.getAttribute('data-cell-p'));
    const nested = word && path ? this.resolveNestedTable(word, path) : null;
    const cellParagraphs = nested && Number.isFinite(row) && Number.isFinite(col) ? nested.rows[row]?.[col] : undefined;
    const current = cellParagraphs?.[pIdx];
    if (!word || !nested || !cellParagraphs || !current) return;
    const offset = this.caretOffset(paragraph);
    const text = this.readWordDomText(paragraph);
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.syncParagraphRunsFromDom(paragraph, current, word);
      const cut = Math.max(0, Math.min(offset, text.length));
      const [headRuns, tailRuns] = splitRunsAtOffset(current.runs, cut);
      this.pushWordHistory();
      current.runs = headRuns.length ? headRuns : [{ text: '' }];
      const next: WordParagraph = {
        ...current,
        runs: tailRuns.length ? tailRuns : [{ ...(headRuns[headRuns.length - 1] ?? {}), text: '' }],
        xmlNode: undefined,
      };
      cellParagraphs.splice(pIdx + 1, 0, next);
      if (current.xmlNode && word.xmlRoot) {
        rewriteParagraphRuns(current, word);
        const tcNode = this.findXmlParent(word.xmlRoot, current.xmlNode);
        if (tcNode) {
          const clone = structuredClone(current.xmlNode);
          next.xmlNode = clone;
          rewriteParagraphRuns(next, word);
          const at = tcNode.children.indexOf(current.xmlNode);
          tcNode.children.splice(at >= 0 ? at + 1 : tcNode.children.length, 0, clone);
        }
      }
      this.afterWordStructureChange();
      return;
    }
    const sel = window.getSelection();
    if (event.key === 'Backspace' && offset === 0 && (sel?.isCollapsed ?? true) && pIdx > 0) {
      event.preventDefault();
      const previous = cellParagraphs[pIdx - 1];
      if (!previous) return;
      this.syncParagraphRunsFromDom(paragraph, current, word);
      this.pushWordHistory();
      const keep = (r: WordRun) => Boolean((r.text && r.text.length > 0) || this.isPreservedNonTextRun(r));
      previous.runs = mergeRuns([...previous.runs.filter(keep), ...current.runs.filter(keep)]);
      if (!previous.runs.length) previous.runs = [{ text: '' }];
      if (previous.xmlNode) rewriteParagraphRuns(previous, word);
      if (current.xmlNode && word.xmlRoot) {
        const tcNode = this.findXmlParent(word.xmlRoot, current.xmlNode);
        if (tcNode) tcNode.children = tcNode.children.filter((c) => c !== current.xmlNode);
      }
      cellParagraphs.splice(pIdx, 1);
      this.afterWordStructureChange();
    }
  }

  /** Right-click menu matching Word's document context menu (table commands when in a table). */
  openWordContextMenu(event: MouseEvent): void {
    const target = event.target as HTMLElement | null;
    if (!target?.closest('.op-word-page')) return;
    event.preventDefault();
    const isObject = Boolean(target.closest('.op-word-image, .op-word-textbox, .op-word-float, .op-word-float-image, .op-word-float-box'));
    if (isObject && !this.selectedWordObject()) {
      this.onWordStageClick(event);
    }
    const cell = isObject ? null : this.wordCellContext(this.wordElementAt(target));
    if (cell) {
      this.activeWordTable.set(cell.block);
      this.activeWordTableRow.set(cell.row);
      this.activeWordTableCell.set(cell.cell);
    }
    const paragraph = target.closest<HTMLElement>('[data-paragraph]');
    const index = paragraph ? Number(paragraph.getAttribute('data-paragraph')) : NaN;
    if (Number.isFinite(index)) this.selectedParagraph.set(index);
    let spellHit: SpellIssue | null = null;
    if (!isObject) {
      const clickEl = target.closest<HTMLElement>('.op-word-p[data-paragraph], p[data-cell-block]');
      let clickOffset: number | null = null;
      if (clickEl) {
        const docWithCaret = document as Document & {
          caretRangeFromPoint?: (x: number, y: number) => Range | null;
        };
        const ptRange = docWithCaret.caretRangeFromPoint?.(event.clientX, event.clientY);
        if (ptRange && clickEl.contains(ptRange.startContainer)) {
          clickOffset = this.domOffsetAt(clickEl, ptRange.startContainer, ptRange.startOffset);
        }
      }
      if (cell && clickEl?.hasAttribute('data-cell-block')) {
        const pIdx = Number(clickEl.getAttribute('data-cell-p')) || 0;
        spellHit = this.spellIssues().find((issue) =>
          issue.scope === 'table' && issue.paragraphIndex === cell.block
          && issue.rowIndex === cell.row && issue.colIndex === cell.cell
          && (issue.cellParagraphIndex ?? 0) === pIdx
          && (clickOffset === null || (clickOffset >= issue.start && clickOffset <= issue.end))) ?? null;
      } else if (Number.isFinite(index)) {
        const base = Number(paragraph?.getAttribute('data-char-start') ?? 0) || 0;
        const absOff = clickOffset === null ? null : base + clickOffset;
        spellHit = this.spellIssues().find((issue) =>
          (issue.scope ?? 'body') === 'body' && issue.paragraphIndex === index
          && (absOff === null || (absOff >= issue.start && absOff <= issue.end))) ?? null;
      }
    }
    this.contextSpellIssue.set(spellHit);
    const estH = Math.min(window.innerHeight - 16, cell ? 740 : isObject ? 440 : 720);
    const x = Math.min(Math.max(8, event.clientX), Math.max(8, window.innerWidth - 256));
    const y = Math.min(Math.max(8, event.clientY), Math.max(8, window.innerHeight - estH - 8));
    this.wordContextMenu.set({ x, y, table: Boolean(cell), object: isObject });
    if (this.miniToolbar()) {
      this.miniToolbar.set({
        x: Math.min(x, Math.max(8, window.innerWidth - 360)),
        y: Math.max(8, y - 42),
      });
    }
    requestAnimationFrame(() => {
      const menuEl = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-context-menu');
      const current = this.wordContextMenu();
      if (!menuEl || !current) return;
      const prevLeft = menuEl.style.left;
      const prevTop = menuEl.style.top;
      menuEl.style.left = '0px';
      menuEl.style.top = '0px';
      const originRect = menuEl.getBoundingClientRect();
      menuEl.style.left = prevLeft;
      menuEl.style.top = prevTop;
      const offsetX = Math.round(originRect.left);
      const offsetY = Math.round(originRect.top);
      const vx = Math.round(Math.max(8, Math.min(event.clientX, window.innerWidth - originRect.width - 8)));
      const vy = Math.round(Math.max(8, Math.min(event.clientY, window.innerHeight - originRect.height - 8)));
      this.wordContextMenu.set({ ...current, x: vx - offsetX, y: vy - offsetY });
    });
  }

  runWordContextCommand(id: string): void {
    this.wordContextMenu.set(null);
    this.contextSpellIssue.set(null);
    this.runWordCommand(id);
  }

  applyContextSpellSuggestion(suggestion: string): void {
    const issue = this.contextSpellIssue();
    this.wordContextMenu.set(null);
    this.contextSpellIssue.set(null);
    if (issue) this.fixSpellWith(issue, suggestion);
  }

  ignoreContextSpellIssue(): void {
    const issue = this.contextSpellIssue();
    this.wordContextMenu.set(null);
    this.contextSpellIssue.set(null);
    if (issue) this.ignoreSpell(issue);
  }

  /** Remembers the table under the caret so the contextual Table tab can open. */
  captureWordTable(event?: Event): void {
    const target = event?.target as HTMLElement | null;
    const element = this.wordElementAt(target);
    const context = this.wordCellContext(element);
    if (!context) {
      this.activeWordTable.set(null);
      this.wordCellSelection.set(null);
      this.splitCellsOpen.set(false);
      if (this.activeTab() === 'table') this.setTab('home');
      return;
    }
    this.activeWordTable.set(context.block);
    this.activeWordTableRow.set(context.row);
    this.activeWordTableCell.set(context.cell);
    // Shift+Click extends from the last clicked cell. This must run before the
    // "already selected" guard: pointer handlers may have pre-selected the end
    // cell, which would otherwise swallow the range extension.
    const shift = event instanceof MouseEvent && event.shiftKey;
    const anchor = this.wordCellDragAnchor;
    if (shift && anchor && anchor.block === context.block) {
      this.wordCellSelection.set({
        block: anchor.block, row: anchor.row, cell: anchor.cell, row2: context.row, cell2: context.cell,
      });
      return;
    }
    // A drag that ends on the same cell keeps the selected range.
    if (this.isWordCellSelected(context.block, context.row, context.cell)) return;
    this.wordCellDragAnchor = { block: context.block, row: context.row, cell: context.cell };
    this.wordCellSelection.set(null);
  }

  private detectTableResizeEdge(event: MouseEvent): {
    kind: 'col' | 'row';
    blockIndex: number;
    index: number;
    td: HTMLTableCellElement;
    tableEl: HTMLTableElement;
    initialPx: number;
    x: number;
    y: number;
    size: number;
  } | null {
    const target = event.target as HTMLElement | null;
    const td = target?.closest<HTMLTableCellElement>('td');
    const tr = td?.closest<HTMLTableRowElement>('tr');
    const tableEl = td?.closest<HTMLTableElement>('table.op-word-table[data-block]');
    if (!td || !tr || !tableEl) return null;
    const blockIndex = Number(tableEl.getAttribute('data-block'));
    const rowIndex = Number(tr.getAttribute('data-row'));
    const cellIndex = Number(td.getAttribute('data-cell'));
    if (!Number.isFinite(blockIndex) || !Number.isFinite(rowIndex) || !Number.isFinite(cellIndex)) return null;
    const block = this.word()?.blocks[blockIndex];
    if (block?.kind !== 'table') return null;
    const rect = td.getBoundingClientRect();
    const tableRect = tableEl.getBoundingClientRect();
    if (Math.abs(event.clientX - rect.right) <= 5) {
      const spans = block.cellSpans?.[rowIndex] ?? [];
      let gridCol = 0;
      for (let i = 0; i < cellIndex; i++) gridCol += Math.max(1, spans[i]?.colSpan ?? 1);
      gridCol += Math.max(1, spans[cellIndex]?.colSpan ?? 1) - 1;
      const scale = Math.max(0.5, this.zoom() / 100);
      return {
        kind: 'col',
        blockIndex,
        index: gridCol,
        td,
        tableEl,
        initialPx: rect.width / scale,
        x: rect.right,
        y: tableRect.top,
        size: tableRect.height,
      };
    }
    if (Math.abs(event.clientY - rect.bottom) <= 5) {
      const scale = Math.max(0.5, this.zoom() / 100);
      return {
        kind: 'row',
        blockIndex,
        index: rowIndex,
        td,
        tableEl,
        initialPx: tr.getBoundingClientRect().height / scale,
        x: tableRect.left,
        y: rect.bottom,
        size: tableRect.width,
      };
    }
    return null;
  }

  /** Drag across cells selects them the way Word's table selection works. */
  beginWordCellDrag(event: MouseEvent): void {
    if (event.button !== 0) return;
    if (!this.wordLocked()) {
      const edge = this.detectTableResizeEdge(event);
      if (edge) {
        event.preventDefault();
        event.stopPropagation();
        this.pushWordHistory();
        this.tableResizeDrag = {
          kind: edge.kind,
          blockIndex: edge.blockIndex,
          index: edge.index,
          startCoord: edge.kind === 'col' ? event.clientX : event.clientY,
          initialPx: edge.initialPx,
          lastPx: Math.round(edge.initialPx),
          tableEl: edge.tableEl,
        };
        this.tableResizeGuide.set({ kind: edge.kind, x: edge.x, y: edge.y, size: edge.size });
        return;
      }
    }
    const context = this.wordCellContext(this.wordElementAt(event.target as HTMLElement | null));
    // Shift+Click must extend from the previous cell: mousedown on the end cell
    // must not move the anchor, or the click would collapse to one cell.
    const shiftExtend = event.shiftKey && context && this.wordCellDragAnchor?.block === context.block;
    if (!shiftExtend) {
      this.wordCellDragAnchor = context ? { block: context.block, row: context.row, cell: context.cell } : null;
    }
    if (context) {
      // mousedown on a cell must activate the table immediately: a drag never
      // fires a click, so the contextual tabs would otherwise stay hidden.
      this.activeWordTable.set(context.block);
      this.activeWordTableRow.set(context.row);
      this.activeWordTableCell.set(context.cell);
      if (this.borderPen()) this.paintPenCell(context.block, context.row, context.cell);
    }
  }

  extendWordCellDrag(event: MouseEvent): void {
    if (event.buttons === 0 && !this.tableResizeDrag) {
      const edge = !this.wordLocked() ? this.detectTableResizeEdge(event) : null;
      if (this.lastHoverEdgeCell && this.lastHoverEdgeCell !== edge?.td) {
        this.lastHoverEdgeCell.style.cursor = '';
        this.lastHoverEdgeCell = null;
      }
      if (edge) {
        edge.td.style.cursor = edge.kind === 'col' ? 'col-resize' : 'row-resize';
        this.lastHoverEdgeCell = edge.td;
      }
      return;
    }
    const anchor = this.wordCellDragAnchor;
    if (!anchor || event.buttons !== 1) return;
    const context = this.wordCellContext(this.wordElementAt(event.target as HTMLElement | null));
    if (!context || context.block !== anchor.block) return;
    // A drag never fires a click, so register the table context here: the
    // contextual tabs must appear while the range is being selected.
    this.activeWordTable.set(context.block);
    this.activeWordTableRow.set(anchor.row);
    this.activeWordTableCell.set(anchor.cell);
    if (this.borderPen()) this.paintPenCell(context.block, context.row, context.cell);
    const current = this.wordCellSelection();
    if (current && current.row === anchor.row && current.cell === anchor.cell
      && current.row2 === context.row && current.cell2 === context.cell) return;
    this.wordCellSelection.set({
      block: anchor.block, row: anchor.row, cell: anchor.cell, row2: context.row, cell2: context.cell,
    });
  }

  private wordCellContext(element: HTMLElement | null): { block: number; row: number; cell: number } | null {
    const cell = element?.closest<HTMLTableCellElement>('td');
    const table = cell?.closest<HTMLTableElement>('table.op-word-table[data-block]');
    const row = cell?.closest<HTMLTableRowElement>('tr');
    if (!cell || !table || !row) return null;
    const blockIndex = Number(table.getAttribute('data-block'));
    // Hidden continue cells shift the visual index, so read the model index.
    const cellIndex = Number(cell.getAttribute('data-cell'));
    return Number.isFinite(blockIndex) && Number.isFinite(cellIndex)
      ? { block: blockIndex, row: Number(row.getAttribute('data-row')) || 0, cell: cellIndex }
      : null;
  }

  isWordCellSelected(blockIndex: number | null | undefined, row: number, cell: number): boolean {
    const selection = this.wordCellSelection();
    if (!selection || blockIndex === null || blockIndex === undefined || selection.block !== blockIndex) return false;
    const rowStart = Math.min(selection.row, selection.row2);
    const rowEnd = Math.max(selection.row, selection.row2);
    const cellStart = Math.min(selection.cell, selection.cell2);
    const cellEnd = Math.max(selection.cell, selection.cell2);
    return row >= rowStart && row <= rowEnd && cell >= cellStart && cell <= cellEnd;
  }

  wordCellColSpan(spans: (WordCellSpan | undefined)[][] | undefined, rowIndex: number, cellIndex: number): number | null {
    const layout = tableCellLayout(spans, rowIndex, cellIndex);
    return layout.colSpan > 1 ? layout.colSpan : null;
  }

  wordCellRowSpan(spans: (WordCellSpan | undefined)[][] | undefined, rowIndex: number, cellIndex: number): number | null {
    const layout = tableCellLayout(spans, rowIndex, cellIndex);
    return layout.rowSpan > 1 ? layout.rowSpan : null;
  }

  wordCellCovered(spans: (WordCellSpan | undefined)[][] | undefined, rowIndex: number, cellIndex: number): boolean {
    return tableCellLayout(spans, rowIndex, cellIndex).covered;
  }

  private wordElementAt(target: HTMLElement | null): HTMLElement | null {
    if (target?.closest?.('td')) return target;
    const selection = window.getSelection();
    const anchor = selection?.anchorNode ?? null;
    return anchor?.nodeType === Node.TEXT_NODE ? anchor.parentElement : anchor as HTMLElement | null;
  }

  private wordTableContext(): { blockIndex: number; row: number; cell: number } | null {
    const live = this.tableContextFromDom();
    if (live) return live;
    const blockIndex = this.activeWordTable();
    return blockIndex === null ? null : {
      blockIndex, row: this.activeWordTableRow(), cell: this.activeWordTableCell(),
    };
  }

  private tableContextFromDom(): { blockIndex: number; row: number; cell: number } | null {
    const element = this.wordElementAt(null);
    const context = this.wordCellContext(element);
    return context ? { blockIndex: context.block, row: context.row, cell: context.cell } : null;
  }

  /** Table commands: each edits the model and the same w:tbl node. */
  private runWordTableCommand(id: string): boolean {
    const word = this.word();
    const context = this.wordTableContext();
    if (!word || !context) return false;
    const args = { block: context.blockIndex, row: context.row, cell: context.cell };
    if (id === 'selectTableRow') { this.selectTablePart('row'); return true; }
    if (id === 'selectTableColumn') { this.selectTablePart('column'); return true; }
    if (id === 'selectTable') { this.selectTablePart('table'); return true; }
    if (id === 'tableSplitCells') {
      this.closeRightWordPanels('splitCells');
      this.splitCellRows.set(1);
      this.splitCellColumns.set(1);
      this.splitCellsOpen.set(true);
      return true;
    }
    if (id === 'tableSplit') {
      this.pushWordHistory();
      if (!splitWordTable(word, args.block, args.row)) {
        this.wordUndoStack.pop();
        return true;
      }
      this.activeWordTable.set(args.block + 1);
      this.activeWordTableRow.set(0);
      this.activeWordTableCell.set(0);
      this.wordCellSelection.set(null);
      this.keepWordScroll();
      this.afterWordStructureChange();
      return true;
    }
    this.pushWordHistory();
    let changed = false;
    switch (id) {
      case 'tableInsertRowAbove': changed = insertTableRow(word, args.block, args.row, 'above'); break;
      case 'tableInsertRowBelow': changed = insertTableRow(word, args.block, args.row, 'below'); break;
      case 'tableInsertColumnLeft': changed = insertTableColumn(word, args.block, args.row, args.cell, 'left'); break;
      case 'tableInsertColumnRight': changed = insertTableColumn(word, args.block, args.row, args.cell, 'right'); break;
      case 'tableDeleteRow': changed = deleteTableRow(word, args.block, args.row); break;
      case 'tableDeleteColumn': changed = deleteTableColumn(word, args.block, args.row, args.cell); break;
      case 'tableDelete': changed = deleteWordTable(word, args.block); break;
      case 'tableHeaderRow': {
        const block = word.blocks[args.block];
        changed = block?.kind === 'table'
          && setTableHeaderRow(word, args.block, !(block.headerRows ?? 0));
        break;
      }
      case 'tablePinRows': changed = setTableHeaderRow(word, args.block, true); break;
      case 'tableUnpinRows': changed = setTableHeaderRow(word, args.block, false); break;
      case 'tableDistributeColumns': changed = distributeTableColumns(word, args.block); break;
      case 'tableCellTop': changed = setRowVerticalAlign(word, args.block, args.row, 'top'); break;
      case 'tableCellCenter': changed = setRowVerticalAlign(word, args.block, args.row, 'center'); break;
      case 'tableCellBottom': changed = setRowVerticalAlign(word, args.block, args.row, 'bottom'); break;
      case 'tableAlignLeft': changed = setTableAlignment(word, args.block, 'left'); break;
      case 'tableAlignCenter': changed = setTableAlignment(word, args.block, 'center'); break;
      case 'tableAlignRight': changed = setTableAlignment(word, args.block, 'right'); break;
      case 'tableMergeCells': {
        const selection = this.wordCellSelection();
        if (!selection || selection.block !== args.block) { this.wordUndoStack.pop(); return true; }
        changed = mergeTableCells(
          word, args.block,
          { row: selection.row, cell: selection.cell },
          { row: selection.row2, cell: selection.cell2 },
        );
        if (changed) {
          const row = Math.min(selection.row, selection.row2);
          const cell = Math.min(selection.cell, selection.cell2);
          this.activeWordTableRow.set(row);
          this.activeWordTableCell.set(cell);
          this.wordCellSelection.set({ block: args.block, row, cell, row2: row, cell2: cell });
        }
        break;
      }
      default:
        this.wordUndoStack.pop();
        return false;
    }
    if (!changed) {
      this.wordUndoStack.pop();
      return true;
    }
    if (id === 'tableDelete') {
      this.activeWordTable.set(null);
    } else if (this.activeWordTable() !== null) {
      const block = word.blocks[this.activeWordTable() as number];
      const rows = block?.kind === 'table' ? block.rows.length : 0;
      this.activeWordTableRow.set(Math.max(0, Math.min(this.activeWordTableRow(), rows - 1)));
    }
    this.keepWordScroll();
    this.afterWordStructureChange();
    return true;
  }

  /** Applies the Split Cells panel: rows x columns, Word's own dialog default 1 x 1. */
  applyWordSplitCells(): void {
    const word = this.word();
    const context = this.wordTableContext();
    if (!word || !context) return;
    const rows = Math.max(1, Math.min(10, Math.round(this.splitCellRows())));
    const columns = Math.max(1, Math.min(10, Math.round(this.splitCellColumns())));
    this.pushWordHistory();
    if (!splitTableCells(word, context.blockIndex, context.row, context.cell, rows, columns)) return;
    this.splitCellsOpen.set(false);
    this.wordCellSelection.set(null);
    this.keepWordScroll();
    this.afterWordStructureChange();
  }

  /** Enter inside a cell splits that cell's paragraph; Tab/Shift+Tab navigates cells like Word. */
  private handleWordCellKey(paragraph: HTMLElement, event: KeyboardEvent): void {
    if (this.wordComposing || event.isComposing) return;
    if (event.key === 'Tab') {
      event.preventDefault();
      const blockIndex = Number(paragraph.getAttribute('data-cell-block'));
      const row = Number(paragraph.getAttribute('data-cell-row'));
      const cell = Number(paragraph.getAttribute('data-cell-col'));
      const block = this.word()?.blocks[blockIndex];
      if (!Number.isFinite(blockIndex) || !Number.isFinite(row) || !Number.isFinite(cell) || block?.kind !== 'table') return;
      const focusTableCell = (r: number, c: number): boolean => {
        const cellEl = this.hostRef.nativeElement.querySelector<HTMLElement>(
          `[data-cell-block="${blockIndex}"][data-cell-row="${r}"][data-cell-col="${c}"][data-cell-p="0"]`,
        ) ?? this.hostRef.nativeElement.querySelector<HTMLElement>(
          `[data-cell-block="${blockIndex}"][data-cell-row="${r}"][data-cell-col="${c}"]`,
        );
        if (!cellEl) return false;
        cellEl.closest<HTMLElement>('.op-word-page')?.focus();
        this.activeWordTable.set(blockIndex);
        this.activeWordTableRow.set(r);
        this.activeWordTableCell.set(c);
        this.placeCaret(cellEl, 0);
        return true;
      };
      if (event.shiftKey) {
        let r = row;
        let c = cell - 1;
        while (r >= 0) {
          while (c >= 0) {
            if (focusTableCell(r, c)) return;
            c -= 1;
          }
          r -= 1;
          c = r >= 0 ? (block.rows[r]?.length ?? 1) - 1 : -1;
        }
        return;
      }
      let r = row;
      let c = cell + 1;
      while (r < block.rows.length) {
        const cols = block.rows[r]?.length ?? 0;
        while (c < cols) {
          if (focusTableCell(r, c)) return;
          c += 1;
        }
        r += 1;
        c = 0;
      }
      this.activeWordTable.set(blockIndex);
      this.activeWordTableRow.set(row);
      this.activeWordTableCell.set(cell);
      this.runWordTableCommand('tableInsertRowBelow');
      setTimeout(() => { focusTableCell(row + 1, 0); }, 40);
      return;
    }
    const text = this.readWordDomText(paragraph);
    const cellBase = Number(paragraph.getAttribute('data-cell-start') ?? 0) || 0;
    const localOffset = this.caretOffset(paragraph);
    const offset = cellBase + localOffset;
    const cellSel = this.wordCellSelection();
    if ((event.key === 'Delete' || event.key === 'Backspace') && cellSel) {
      const word = this.word();
      const tbl = word?.blocks[cellSel.block];
      if (word && tbl?.kind === 'table') {
        event.preventDefault();
        if (this.typingSyncTimer) this.flushPendingWordDomSync(false);
        this.pushWordHistory();
        const r0 = Math.min(cellSel.row, cellSel.row2);
        const r1 = Math.max(cellSel.row, cellSel.row2);
        const c0 = Math.min(cellSel.cell, cellSel.cell2);
        const c1 = Math.max(cellSel.cell, cellSel.cell2);
        for (let r = r0; r <= r1; r++) {
          for (let c = c0; c <= c1; c++) {
            const cellPs = tbl.rows[r]?.[c];
            if (!cellPs) continue;
            const tcNode = this.wordCellNode(tbl, r, c);
            for (let idx = 1; idx < cellPs.length; idx++) {
              const pXml = cellPs[idx].xmlNode;
              if (tcNode && pXml) tcNode.children = tcNode.children.filter((ch) => ch !== pXml);
            }
            if (cellPs[0]) {
              cellPs[0].runs = [{ text: '' }];
              if (cellPs[0].xmlNode) this.patchParagraphText(cellPs[0].xmlNode, '');
            } else {
              cellPs[0] = { runs: [{ text: '' }] };
            }
            cellPs.length = 1;
          }
        }
        this.wordTypingUndoPushed = false;
        this.wordDomDirty = false;
        this.wordStructureEdit = true;
        this.wordDomVersion.update((value) => value + 1);
        this.afterWordTextChange();
        requestAnimationFrame(() => { this.wordStructureEdit = false; });
        return;
      }
    }
    if ((event.key === 'ArrowUp' || event.key === 'ArrowDown') && !event.shiftKey) {
      const blockIndex = Number(paragraph.getAttribute('data-cell-block'));
      const row = Number(paragraph.getAttribute('data-cell-row'));
      const cell = Number(paragraph.getAttribute('data-cell-col'));
      const pIdx = Number(paragraph.getAttribute('data-cell-p')) || 0;
      const dir: -1 | 1 = event.key === 'ArrowUp' ? -1 : 1;
      const block = this.word()?.blocks[blockIndex];
      const onBoundary = this.isCaretOnBoundaryVisualLine(paragraph, dir)
        || (dir < 0 ? localOffset === 0 : localOffset >= text.length);
      if (onBoundary) {
        const siblingP = this.hostRef.nativeElement.querySelector<HTMLElement>(
          `[data-cell-block="${blockIndex}"][data-cell-row="${row}"][data-cell-col="${cell}"][data-cell-p="${pIdx + dir}"]`);
        if (siblingP) {
          event.preventDefault();
          const sibLen = dir < 0 ? this.readWordDomText(siblingP).length : 0;
          this.placeCaret(siblingP, sibLen);
          return;
        }
        const nextRow = row + dir;
        if (block?.kind === 'table' && nextRow >= 0 && nextRow < block.rows.length) {
          const rowSpans = block.cellSpans?.[row] ?? [];
          let targetGridCol = 0;
          for (let c = 0; c < cell; c++) targetGridCol += Math.max(1, rowSpans[c]?.colSpan ?? 1);
          const nextRowSpans = block.cellSpans?.[nextRow] ?? [];
          const nextCols = block.rows[nextRow]?.length ?? 0;
          let targetCell = Math.min(cell, Math.max(0, nextCols - 1));
          let colCursor = 0;
          for (let c = 0; c < nextCols; c++) {
            const w = Math.max(1, nextRowSpans[c]?.colSpan ?? 1);
            if (colCursor <= targetGridCol && targetGridCol < colCursor + w) {
              targetCell = c;
              break;
            }
            colCursor += w;
          }
          const cellPList = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>(
            `[data-cell-block="${blockIndex}"][data-cell-row="${nextRow}"][data-cell-col="${targetCell}"][data-cell-p]`)];
          const targetCellEl = dir < 0 ? cellPList[cellPList.length - 1] : cellPList[0];
          if (targetCellEl) {
            event.preventDefault();
            this.activeWordTableRow.set(nextRow);
            this.activeWordTableCell.set(targetCell);
            this.placeCaret(targetCellEl, dir < 0 ? this.readWordDomText(targetCellEl).length : 0);
            return;
          }
        }
        if (block?.kind === 'table' && (nextRow < 0 || nextRow >= block.rows.length)) {
          event.preventDefault();
          this.moveWordCaretBoundary(blockIndex, dir);
          return;
        }
      }
    }
    if (event.key === 'Enter' && event.shiftKey) {
      event.preventDefault();
      const word = this.word();
      const blockIndex = Number(paragraph.getAttribute('data-cell-block'));
      const row = Number(paragraph.getAttribute('data-cell-row'));
      const cell = Number(paragraph.getAttribute('data-cell-col'));
      const pIdx = Number(paragraph.getAttribute('data-cell-p')) || 0;
      const tbl = word?.blocks[blockIndex];
      const cellP = tbl?.kind === 'table' ? tbl.rows[row]?.[cell]?.[pIdx] : undefined;
      if (word && cellP) {
        const hasSplit = paragraph.hasAttribute('data-cell-start');
        if (hasSplit) {
          const endAttr = paragraph.getAttribute('data-cell-end');
          const cellEnd = endAttr === null || endAttr === '' ? paragraphPlainText(cellP).length : (Number(endAttr) || 0);
          applyParagraphFragmentTexts(word, cellP, [{ start: cellBase, end: cellEnd, text }]);
        } else {
          this.syncParagraphRunsFromDom(paragraph, cellP, word);
        }
        const selObj = window.getSelection();
        let from = offset;
        let to = offset;
        if (selObj && selObj.rangeCount && !selObj.isCollapsed) {
          const rng = selObj.getRangeAt(0);
          if (paragraph.contains(rng.startContainer) && paragraph.contains(rng.endContainer)) {
            const a = cellBase + this.domOffsetAt(paragraph, rng.startContainer, rng.startOffset);
            const b = cellBase + this.domOffsetAt(paragraph, rng.endContainer, rng.endOffset);
            from = Math.min(a, b);
            to = Math.max(a, b);
          }
        }
        this.pushWordHistory();
        replaceRangeInParagraph(word, cellP, from, to, '\n');
        this.afterWordTextChange();
        this.syncDomSelectionCaret('cell', blockIndex, from + 1, row, cell, pIdx);
      }
      return;
    }
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      const selObj = window.getSelection();
      const word = this.word();
      const blockIndex = Number(paragraph.getAttribute('data-cell-block'));
      const row = Number(paragraph.getAttribute('data-cell-row'));
      const cell = Number(paragraph.getAttribute('data-cell-col'));
      const pIdx = Number(paragraph.getAttribute('data-cell-p')) || 0;
      const tbl = word?.blocks[blockIndex];
      const cellP = tbl?.kind === 'table' ? tbl.rows[row]?.[cell]?.[pIdx] : undefined;
      const hasSplit = paragraph.hasAttribute('data-cell-start');
      let splitText = hasSplit && cellP ? paragraphPlainText(cellP) : text;
      let splitAt = offset;
      if (selObj && selObj.rangeCount && !selObj.isCollapsed) {
        const rng = selObj.getRangeAt(0);
        if (paragraph.contains(rng.startContainer) && paragraph.contains(rng.endContainer)) {
          const a = cellBase + this.domOffsetAt(paragraph, rng.startContainer, rng.startOffset);
          const b = cellBase + this.domOffsetAt(paragraph, rng.endContainer, rng.endOffset);
          const from = Math.min(a, b);
          const to = Math.max(a, b);
          if (to > from && word && cellP) {
            if (hasSplit) {
              const endAttr = paragraph.getAttribute('data-cell-end');
              const cellEnd = endAttr === null || endAttr === '' ? paragraphPlainText(cellP).length : (Number(endAttr) || 0);
              applyParagraphFragmentTexts(word, cellP, [{ start: cellBase, end: cellEnd, text }]);
            } else {
              this.syncParagraphRunsFromDom(paragraph, cellP, word);
            }
            replaceRangeInParagraph(word, cellP, from, to, '');
            splitText = paragraphPlainText(cellP);
            splitAt = from;
          }
        }
      }
      this.splitWordCellParagraph(paragraph, splitText, splitAt);
      return;
    }
    const sel = window.getSelection();
    if (event.key === 'Backspace' && offset === 0 && (sel?.isCollapsed ?? true)) {
      event.preventDefault();
      this.mergeWordCellParagraph(paragraph);
    }
  }

  private mergeWordCellParagraph(element: HTMLElement): void {
    const word = this.word();
    const blockIndex = Number(element.getAttribute('data-cell-block'));
    const row = Number(element.getAttribute('data-cell-row'));
    const cell = Number(element.getAttribute('data-cell-col'));
    const paragraphIndex = Number(element.getAttribute('data-cell-p'));
    const block = word?.blocks[blockIndex];
    if (!word || block?.kind !== 'table' || !Number.isFinite(paragraphIndex) || paragraphIndex <= 0) return;
    const paragraphs = block.rows[row]?.[cell];
    const current = paragraphs?.[paragraphIndex];
    const previous = paragraphs?.[paragraphIndex - 1];
    if (!paragraphs || !current || !previous) return;
    const prevEl = this.hostRef.nativeElement.querySelector<HTMLElement>(
      `[data-cell-block="${blockIndex}"][data-cell-row="${row}"][data-cell-col="${cell}"][data-cell-p="${paragraphIndex - 1}"]`,
    );
    if (prevEl) {
      if (prevEl.hasAttribute('data-cell-start')) {
        const base = Number(prevEl.getAttribute('data-cell-start') ?? 0) || 0;
        const endAttr = prevEl.getAttribute('data-cell-end');
        const end = endAttr === null || endAttr === '' ? paragraphPlainText(previous).length : (Number(endAttr) || 0);
        applyParagraphFragmentTexts(word, previous, [{ start: base, end, text: this.readWordDomText(prevEl) }]);
      } else {
        this.syncParagraphRunsFromDom(prevEl, previous, word);
      }
    }
    if (element.hasAttribute('data-cell-start')) {
      const base = Number(element.getAttribute('data-cell-start') ?? 0) || 0;
      const endAttr = element.getAttribute('data-cell-end');
      const end = endAttr === null || endAttr === '' ? paragraphPlainText(current).length : (Number(endAttr) || 0);
      applyParagraphFragmentTexts(word, current, [{ start: base, end, text: this.readWordDomText(element) }]);
    } else {
      this.syncParagraphRunsFromDom(element, current, word);
    }
    const prevLen = paragraphPlainText(previous).length;
    this.pushWordHistory();
    const tailRuns = current.runs.filter((r) => (r.text && r.text.length > 0) || this.isPreservedNonTextRun(r));
    previous.runs = mergeRuns([...previous.runs.filter((r) => (r.text && r.text.length > 0) || this.isPreservedNonTextRun(r)), ...tailRuns]);
    if (!previous.runs.length) previous.runs = [{ text: '' }];
    if (previous.xmlNode) rewriteParagraphRuns(previous, word);
    if (current.xmlNode) {
      const tcNode = this.wordCellNode(block, row, cell);
      if (tcNode) tcNode.children = tcNode.children.filter((c) => c !== current.xmlNode);
    }
    paragraphs.splice(paragraphIndex, 1);
    this.afterWordStructureChange();
    this.syncDomSelectionCaret('cell', blockIndex, prevLen, row, cell, paragraphIndex - 1);
  }

  private splitWordCellParagraph(element: HTMLElement, text: string, offset: number): void {
    const word = this.word();
    const blockIndex = Number(element.getAttribute('data-cell-block'));
    const row = Number(element.getAttribute('data-cell-row'));
    const cell = Number(element.getAttribute('data-cell-col'));
    const paragraphIndex = Number(element.getAttribute('data-cell-p'));
    const block = word?.blocks[blockIndex];
    if (!word || block?.kind !== 'table') return;
    const paragraphs = block.rows[row]?.[cell];
    const paragraph = paragraphs?.[paragraphIndex];
    if (!paragraphs || !paragraph) return;
    if (element.hasAttribute('data-cell-start')) {
      const base = Number(element.getAttribute('data-cell-start') ?? 0) || 0;
      const endAttr = element.getAttribute('data-cell-end');
      const end = endAttr === null || endAttr === '' ? paragraphPlainText(paragraph).length : (Number(endAttr) || 0);
      applyParagraphFragmentTexts(word, paragraph, [{ start: base, end, text: this.readWordDomText(element) }]);
    } else {
      this.syncParagraphRunsFromDom(element, paragraph, word);
    }
    const fullText = paragraphPlainText(paragraph);
    const cut = Math.max(0, Math.min(offset, fullText.length));
    const [headRuns, tailRuns] = splitRunsAtOffset(paragraph.runs, cut);
    this.pushWordHistory();
    paragraph.runs = headRuns.length ? headRuns : [{ text: '' }];
    const next: WordParagraph = {
      ...paragraph,
      runs: tailRuns.length ? tailRuns : [{ ...(headRuns[headRuns.length - 1] ?? {}), text: '' }],
      xmlNode: undefined,
    };
    paragraphs.splice(paragraphIndex + 1, 0, next);
    if (paragraph.xmlNode) {
      rewriteParagraphRuns(paragraph, word);
      const parent = this.wordCellNode(block, row, cell);
      if (parent && paragraph.xmlNode) {
        const clone = structuredClone(paragraph.xmlNode);
        next.xmlNode = clone;
        rewriteParagraphRuns(next, word);
        const at = parent.children.indexOf(paragraph.xmlNode);
        parent.children.splice(at >= 0 ? at + 1 : parent.children.length, 0, clone);
      }
    }
    this.afterWordStructureChange();
    this.syncDomSelectionCaret('cell', blockIndex, 0, row, cell, paragraphIndex + 1);
  }

  private wordCellNode(block: Extract<WordBlock, { kind: 'table' }>, row: number, cell: number): XmlNode | null {
    const table = block.xmlNode;
    if (!table) return null;
    const collectTag = (children: XmlNode[], tag: string): XmlNode[] => {
      const out: XmlNode[] = [];
      for (const child of children) {
        if (child.name === tag) out.push(child);
        else if (child.name === 'w:sdt') {
          const content = findChild(child, 'w:sdtContent');
          if (content) out.push(...collectTag(content.children, tag));
        }
      }
      return out;
    };
    const rows = collectTag(table.children, 'w:tr');
    const rowNode = rows[row];
    if (!rowNode) return null;
    const cells = collectTag(rowNode.children, 'w:tc');
    return cells[cell] ?? null;
  }

  private isCaretOnBoundaryVisualLine(element: HTMLElement, direction: -1 | 1): boolean {
    const selection = window.getSelection();
    if (!selection || !selection.rangeCount || !selection.isCollapsed) return false;
    const range = selection.getRangeAt(0);
    if (!element.contains(range.startContainer)) return false;
    const rects = range.getClientRects();
    const caretRect = rects[0];
    if (!caretRect || (caretRect.width === 0 && caretRect.height === 0)) {
      const off = this.caretOffset(element);
      const len = this.readWordDomText(element).length;
      return direction < 0 ? off === 0 : off >= len;
    }
    const elRect = element.getBoundingClientRect();
    const lineH = Math.max(12, Number.parseFloat(getComputedStyle(element).lineHeight || '') || caretRect.height || 18);
    if (direction < 0) return caretRect.top - elRect.top <= lineH * 0.75;
    return elRect.bottom - caretRect.bottom <= lineH * 0.75;
  }

  private findWordParagraphElementForOffset(blockIndex: number, offset: number): HTMLElement | null {
    const list = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>(`.op-word-p[data-paragraph="${blockIndex}"]`)];
    if (!list.length) return null;
    if (list.length === 1) return list[0];
    if (offset === Number.MAX_SAFE_INTEGER) return list[list.length - 1];
    let best = list[0];
    for (const el of list) {
      const base = Number(el.getAttribute('data-char-start') ?? 0) || 0;
      const len = this.readWordDomText(el).length;
      if (offset >= base && offset <= base + len) return el;
      if (offset >= base) best = el;
    }
    return best;
  }

  private findWordCellElementForOffset(
    blockIndex: number,
    row: number,
    cell: number,
    paragraphIndex: number,
    offset: number,
  ): HTMLElement | null {
    const list = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>(
      `[data-cell-block="${blockIndex}"][data-cell-row="${row}"][data-cell-col="${cell}"][data-cell-p="${paragraphIndex}"]`,
    )];
    if (!list.length) return null;
    if (list.length === 1) return list[0];
    let best = list[0];
    for (const el of list) {
      if (!el.hasAttribute('data-cell-start')) continue;
      const base = Number(el.getAttribute('data-cell-start') ?? 0) || 0;
      const len = this.readWordDomText(el).length;
      if (offset >= base && offset <= base + len) return el;
      if (offset >= base) best = el;
    }
    return best;
  }

  private syncDomSelectionCaret(
    kind: 'paragraph' | 'cell',
    blockIndex: number,
    offset: number,
    row = 0,
    cell = 0,
    paragraphIndex = 0,
  ): void {
    const scroller = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-scroll')
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-workspace');
    const savedScroll = scroller?.scrollTop ?? null;
    this.cdr.markForCheck();
    this.cdr.detectChanges();
    if (scroller && savedScroll !== null) scroller.scrollTop = savedScroll;
    const el = kind === 'cell'
      ? this.findWordCellElementForOffset(blockIndex, row, cell, paragraphIndex, offset)
      : this.findWordParagraphElementForOffset(blockIndex, offset);
    if (!el) {
      this.wordStructureEdit = false;
      return;
    }
    const article = el.closest<HTMLElement>('.op-word-page');
    article?.focus({ preventScroll: true });
    el.scrollIntoView({ block: 'nearest' });
    if (kind === 'cell') {
      const len = this.readWordDomText(el).length;
      const base = Number(el.getAttribute('data-cell-start') ?? 0) || 0;
      const totalTarget = offset === Number.MAX_SAFE_INTEGER ? base + len : offset;
      const local = Math.max(0, totalTarget - base);
      this.activeWordTable.set(blockIndex);
      this.activeWordTableRow.set(row);
      this.activeWordTableCell.set(cell);
      this.activeWordCellParagraph.set({ blockIndex, row, cell, paragraphIndex });
      this.activeWordCellSelection.set({ blockIndex, row, cell, paragraphIndex, start: totalTarget, end: totalTarget });
      this.placeCaret(el, local);
    } else {
      const len = this.readWordDomText(el).length;
      const base = Number(el.getAttribute('data-char-start') ?? 0) || 0;
      const totalTarget = offset === Number.MAX_SAFE_INTEGER ? base + len : offset;
      const local = Math.max(0, totalTarget - base);
      this.selectedParagraph.set(blockIndex);
      this.wordCaretOffset.set({ paragraphIndex: blockIndex, offset: totalTarget });
      this.wordSelection.set(null);
      this.placeCaret(el, local);
    }
    this.wordStructureEdit = false;
  }

  private moveWordCaretBoundary(index: number, direction: -1 | 1): boolean {
    const word = this.word();
    if (!word) return false;
    for (let cursor = index + direction; cursor >= 0 && cursor < word.blocks.length; cursor += direction) {
      const candidate = word.blocks[cursor];
      if (candidate.kind === 'paragraph') {
        const targetOffset = direction < 0 ? paragraphPlainText(candidate.paragraph).length : 0;
        this.syncDomSelectionCaret('paragraph', cursor, targetOffset);
        return true;
      }
      if (candidate.kind === 'table' && candidate.rows.length) {
        const r = direction > 0 ? 0 : candidate.rows.length - 1;
        const rowCells = candidate.rows[r] ?? [];
        if (!rowCells.length) continue;
        const c = direction > 0 ? 0 : rowCells.length - 1;
        const cellPs = rowCells[c] ?? [];
        const pIdx = direction > 0 ? 0 : Math.max(0, cellPs.length - 1);
        const targetOffset = direction > 0 ? 0 : paragraphPlainText(cellPs[pIdx] ?? { runs: [] }).length;
        this.syncDomSelectionCaret('cell', cursor, targetOffset, r, c, pIdx);
        return true;
      }
    }
    return false;
  }

  private placeCaret(element: HTMLElement, offset: number): void {
    const selection = window.getSelection();
    if (!selection) return;
    const pt = this.domPointAtOffset(element, offset);
    const range = document.createRange();
    if (pt) {
      range.setStart(pt.node, pt.offset);
      range.collapse(true);
    } else {
      range.selectNodeContents(element);
      range.collapse(false);
    }
    selection.removeAllRanges();
    selection.addRange(range);
  }

  onWordComposition(composing: boolean, event?: Event): void {
    this.wordComposing = composing;
    if (!composing && event?.currentTarget) {
      this.onWordPageInput(event);
      const article = this.activeWordPageEl(event) ?? (event.currentTarget as HTMLElement);
      this.syncWordPageFromDom(article, false);
    }
  }

  onWordNativeCopy(event: ClipboardEvent): void {
    const text = this.selectedWordText();
    if (!text) return;
    event.preventDefault();
    const html = this.selectionHtml();
    event.clipboardData?.setData('text/plain', text);
    event.clipboardData?.setData('text/html', html);
    this.pushClipboardHistory(text, html);
  }

  onWordNativeCut(event: ClipboardEvent): void {
    if (this.wordLocked()) { event.preventDefault(); return; }
    const word = this.word();
    if (!word) return;
    const cellSel = this.activeWordCellSelection();
    if (cellSel) {
      const cellBlock = word.blocks[cellSel.blockIndex];
      const cellParagraph = cellBlock?.kind === 'table'
        ? cellBlock.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex]
        : undefined;
      if (!cellParagraph) return;
      const text = paragraphPlainText(cellParagraph).slice(cellSel.start, cellSel.end);
      if (!text) return;
      event.preventDefault();
      const html = `<span>${this.escapeHtml(text)}</span>`;
      event.clipboardData?.setData('text/plain', text);
      event.clipboardData?.setData('text/html', html);
      this.pushClipboardHistory(text, html);
      this.pushWordHistory();
      replaceRangeInParagraph(word, cellParagraph, cellSel.start, cellSel.end, '');
      this.activeWordCellSelection.set(null);
      this.afterWordFormatChange();
      return;
    }
    const text = this.selectedWordText();
    if (!text) return;
    event.preventDefault();
    const html = this.selectionHtml();
    event.clipboardData?.setData('text/plain', text);
    event.clipboardData?.setData('text/html', html);
    this.pushClipboardHistory(text, html);
    if (this.wordMultiSelection()) {
      this.deleteWordMultiSelection();
      return;
    }
    const index = this.selectedParagraph();
    if (index === null) return;
    const range = this.wordRangeFor(index);
    this.pushWordHistory();
    replaceParagraphRange(word, index, range.start, range.end, '');
    this.wordSelection.set(null);
    this.afterWordFormatChange();
  }

  onWordNativePaste(event: ClipboardEvent): void {
    if (this.wordLocked()) { event.preventDefault(); return; }
    const html = event.clipboardData?.getData('text/html') ?? '';
    const text = event.clipboardData?.getData('text/plain') ?? '';
    if (!html && !text) return;
    event.preventDefault();
    void this.pastePayloadIntoWord(html, text);
  }

  private async pastePayloadIntoWord(html: string, plainText: string): Promise<void> {
    const word = this.word();
    if (!word) return;
    const cellSel = this.activeWordCellParagraph();
    const index = this.selectedParagraph() ?? 0;
    const block = word.blocks[index];
    if (this.wordMultiSelection()) this.deleteWordMultiSelection();
    const pasteBlocks = html ? this.parseHtmlPasteBlocks(html) : [];
    const runs = html ? this.runsFromHtml(html) : [];
    const normalizedPlain = plainText.replace(/\r\n/g, '\n');
    const lines = normalizedPlain.split('\n');
    if (pasteBlocks.length && !cellSel && block?.kind === 'paragraph' && (pasteBlocks.length > 1 || pasteBlocks[0]?.kind === 'table')) {
      this.pushWordHistory();
      const sel = this.wordSelection();
      const caret = this.wordCaretOffset();
      const len = paragraphPlainText(block.paragraph).length;
      const start = sel?.paragraphIndex === index ? sel.start : (caret?.paragraphIndex === index ? caret.offset : len);
      const end = sel?.paragraphIndex === index ? sel.end : start;
      const tailRuns = splitRunsAtOffset(block.paragraph.runs, end)[1];
      if (end > start) replaceParagraphRange(word, index, start, end, '');
      const baseNode = block.paragraph.xmlNode;
      const parent = baseNode && word.xmlRoot ? this.findXmlParent(word.xmlRoot, baseNode) : null;
      let insertAt = index;
      let cursorBlock = index;
      let cursorOffset = start;
      const firstBlock = pasteBlocks[0];
      if (firstBlock?.kind === 'paragraph') {
        const beforeRuns = splitRunsAtOffset(block.paragraph.runs, start)[0];
        const appendTail = pasteBlocks.length === 1 ? tailRuns : [];
        block.paragraph.runs = mergeRuns([...beforeRuns, ...firstBlock.runs, ...appendTail]);
        if (!block.paragraph.runs.length) block.paragraph.runs = [{ text: '' }];
        if (firstBlock.headingLevel) {
          block.paragraph.headingLevel = firstBlock.headingLevel;
          block.paragraph.style = `Heading${firstBlock.headingLevel}`;
        }
        if (firstBlock.listType) block.paragraph.listType = firstBlock.listType;
        rewriteParagraphRuns(block.paragraph, word);
        cursorOffset = paragraphPlainText(block.paragraph).length - paragraphPlainText({ runs: appendTail }).length;
      }
      for (let bi = firstBlock?.kind === 'paragraph' ? 1 : 0; bi < pasteBlocks.length; bi++) {
        const pb = pasteBlocks[bi];
        if (pb.kind === 'table') {
          const cols = Math.max(1, ...pb.rows.map((r) => r.length));
          const created = insertWordTable(word, pb.rows.length, cols, insertAt);
          if (created?.kind === 'table') {
            pb.rows.forEach((row, rIdx) => row.forEach((cellRuns, cIdx) => {
              const cp = created.rows[rIdx]?.[cIdx]?.[0];
              if (cp) {
                cp.runs = cellRuns.length ? cellRuns : [{ text: '' }];
                rewriteParagraphRuns(cp, word);
              }
            }));
          }
          insertAt += 1;
          continue;
        }
        const isLast = bi === pasteBlocks.length - 1;
        const pRuns = mergeRuns([...pb.runs, ...(isLast ? tailRuns : [])]);
        const cloned = baseNode ? this.cloneXmlNode(baseNode) : undefined;
        const newP: WordParagraph = {
          ...block.paragraph,
          style: pb.headingLevel ? `Heading${pb.headingLevel}` : block.paragraph.style,
          headingLevel: pb.headingLevel ?? block.paragraph.headingLevel,
          listType: pb.listType ?? block.paragraph.listType,
          runs: pRuns.length ? pRuns : [{ text: '' }],
          xmlNode: cloned,
          sectionBreakAfter: undefined,
        };
        if (cloned) {
          rewriteParagraphRuns(newP, word);
          if (parent && baseNode) {
            const xmlIdx = parent.children.indexOf(baseNode);
            parent.children.splice(xmlIdx >= 0 ? xmlIdx + (insertAt - index + 1) : parent.children.length, 0, cloned);
          }
        }
        insertAt += 1;
        word.blocks.splice(insertAt, 0, { kind: 'paragraph', paragraph: newP, sectionIndex: block.sectionIndex });
        cursorBlock = insertAt;
        cursorOffset = paragraphPlainText({ runs: pb.runs }).length;
      }
      this.wordSelection.set(null);
      this.afterWordStructureChange();
      this.syncDomSelectionCaret('paragraph', cursorBlock, cursorOffset);
      return;
    }
    if (lines.length > 1 && !cellSel && block?.kind === 'paragraph') {
      this.pushWordHistory();
      const sel = this.wordSelection();
      const caret = this.wordCaretOffset();
      const len = paragraphPlainText(block.paragraph).length;
      const start = sel?.paragraphIndex === index ? sel.start : (caret?.paragraphIndex === index ? caret.offset : len);
      const end = sel?.paragraphIndex === index ? sel.end : start;
      const before = paragraphPlainText(block.paragraph).slice(0, start);
      const after = paragraphPlainText(block.paragraph).slice(end);
      replaceParagraphRange(word, index, start, len, lines[0]);
      const baseNode = block.paragraph.xmlNode;
      const parent = baseNode && word.xmlRoot ? this.findXmlParent(word.xmlRoot, baseNode) : null;
      let insertAt = index + 1;
      for (let i = 1; i < lines.length; i++) {
        const lineText = i === lines.length - 1 ? lines[i] + after : lines[i];
        const cloned = baseNode ? this.cloneXmlNode(baseNode) : undefined;
        if (cloned) {
          this.patchParagraphText(cloned, lineText);
          if (parent && baseNode) {
            const xmlIdx = parent.children.indexOf(baseNode);
            parent.children.splice(xmlIdx >= 0 ? xmlIdx + i : parent.children.length, 0, cloned);
          }
        }
        const newP: WordParagraph = { ...block.paragraph, runs: [{ text: lineText }], xmlNode: cloned, sectionBreakAfter: undefined };
        word.blocks.splice(insertAt++, 0, { kind: 'paragraph', paragraph: newP, sectionIndex: block.sectionIndex });
      }
      if (!lines[lines.length - 1] && !after && before && lines.length > 1) {
        this.wordKeepTrailingBlock = true;
      }
      this.wordSelection.set(null);
      this.afterWordStructureChange();
      this.syncDomSelectionCaret('paragraph', insertAt - 1, lines[lines.length - 1].length);
      return;
    }
    if (cellSel) {
      const tbl = word.blocks[cellSel.blockIndex];
      const cellP = tbl?.kind === 'table' ? tbl.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (!cellP) return;
      this.pushWordHistory();
      const sel = this.activeWordCellSelection();
      const len = paragraphPlainText(cellP).length;
      const start = sel ? sel.start : len;
      const end = sel ? sel.end : start;
      if (end > start) replaceRangeInParagraph(word, cellP, start, end, '');
      if (runs.length) insertFormattedRunsInParagraph(word, cellP, start, runs);
      else replaceRangeInParagraph(word, cellP, start, start, normalizedPlain);
      const pastedLen = runs.length ? runs.reduce((sum, r) => sum + (r.text?.length ?? 0), 0) : normalizedPlain.length;
      this.afterWordTextChange();
      this.syncDomSelectionCaret('cell', cellSel.blockIndex, start + pastedLen, cellSel.row, cellSel.cell, cellSel.paragraphIndex);
      return;
    }
    if (block?.kind !== 'paragraph') return;
    const sel = this.wordSelection();
    const caret = this.wordCaretOffset();
    const len = paragraphPlainText(block.paragraph).length;
    const start = sel?.paragraphIndex === index ? sel.start : (caret?.paragraphIndex === index ? caret.offset : len);
    const end = sel?.paragraphIndex === index ? sel.end : start;
    this.pushWordHistory();
    if (end > start) replaceParagraphRange(word, index, start, end, '');
    if (runs.length) insertFormattedRuns(word, index, start, runs);
    else replaceParagraphRange(word, index, start, start, normalizedPlain);
    const pastedLen = runs.length ? runs.reduce((sum, r) => sum + (r.text?.length ?? 0), 0) : normalizedPlain.length;
    this.wordSelection.set(null);
    this.afterWordFormatChange();
    this.syncDomSelectionCaret('paragraph', index, start + pastedLen);
  }

  private activeWordPageEl(event?: Event): HTMLElement | null {
    const sel = window.getSelection();
    const selNode = sel?.rangeCount ? sel.getRangeAt(0).startContainer : null;
    const selEl = selNode ? (selNode.nodeType === 1 ? selNode as HTMLElement : selNode.parentElement) : null;
    const targetEl = event?.target instanceof HTMLElement
      ? event.target
      : (event?.target as Node | null)?.parentElement ?? null;
    const paraIdx = this.selectedParagraph();
    return selEl?.closest<HTMLElement>('.op-word-page')
      ?? targetEl?.closest<HTMLElement>('.op-word-page')
      ?? (paraIdx !== null
        ? this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${paraIdx}"]`)?.closest<HTMLElement>('.op-word-page') ?? null
        : null);
  }

  onWordPageInput(event: Event): void {
    if (this.wordComposing) return;
    this.wordDomDirty = true;
    // Typing replaces whatever range was highlighted, so a multi-selection left
    // over from Ctrl+A would otherwise hijack the next Enter (BUG-242).
    if (this.wordMultiSelection()) this.wordMultiSelection.set(null);
    // Capture the caret while the browser still has it: the debounced sync
    // re-renders the page, and typing must continue where the user left it.
    this.rememberWordCaretFromDom();
    this.dirty.set(true);
    const pending = this.pendingRunFormat();
    const word = this.word();
    const article = this.activeWordPageEl(event) ?? (event.currentTarget as HTMLElement | null);
    if (pending && word && article) {
      const sel = window.getSelection();
      const anchor = sel?.rangeCount ? sel.getRangeAt(0).startContainer : null;
      const anchorEl = anchor ? (anchor.nodeType === 1 ? anchor as HTMLElement : anchor.parentElement) : null;
      const cellEl = anchorEl?.closest<HTMLElement>('p[data-cell-block]');
      if (cellEl) {
        const b = Number(cellEl.getAttribute('data-cell-block'));
        const r = Number(cellEl.getAttribute('data-cell-row'));
        const c = Number(cellEl.getAttribute('data-cell-col'));
        const pIdx = Number(cellEl.getAttribute('data-cell-p'));
        const blk = word.blocks[b];
        const cellP = blk?.kind === 'table' ? blk.rows[r]?.[c]?.[pIdx] : undefined;
        if (cellP) {
          const oldText = paragraphPlainText(cellP);
          const newText = this.readWordDomText(cellEl);
          const cellBase = Number(cellEl.getAttribute('data-cell-start') ?? 0) || 0;
          const cellEndAttr = cellEl.getAttribute('data-cell-end');
          const splitCell = cellEl.hasAttribute('data-cell-start');
          const cellEnd = splitCell && cellEndAttr !== null && cellEndAttr !== ''
            ? Math.min(oldText.length, Number(cellEndAttr))
            : oldText.length;
          const oldSlice = splitCell ? oldText.slice(cellBase, cellEnd) : oldText;
          if (newText.length > oldSlice.length) {
            const insertedLen = newText.length - oldSlice.length;
            const localAfter = this.caretOffset(cellEl);
            const from = cellBase + Math.max(0, localAfter - insertedLen);
            const to = cellBase + localAfter;
            this.pendingRunFormat.set(null);
            const synced = splitCell
              ? applyParagraphFragmentTexts(word, cellP, [{ start: cellBase, end: cellEnd, text: newText }])
              : this.syncParagraphRunsFromDom(cellEl, cellP, word);
            if (synced) {
              if (pending.clear) applyFormatToParagraph(word, cellP, from, to, { clear: true });
              else applyFormatToParagraph(word, cellP, from, to, pending);
              this.wordDomDirty = false;
              this.cleanupWordPageTextNodes();
              this.recomputeWordCount();
              this.wordDomVersion.update((v) => v + 1);
              this.wordRenderKey.update((v) => v + 1);
              this.syncDomSelectionCaret('cell', b, to, r, c, pIdx);
              return;
            }
          }
        }
      }
      const caret = this.wordCaretOffset();
      const pEl = anchorEl?.closest<HTMLElement>('.op-word-p[data-paragraph]')
        ?? (caret ? article.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${caret.paragraphIndex}"]`) : null);
      const pIndex = pEl ? Number(pEl.getAttribute('data-paragraph')) : (caret?.paragraphIndex ?? NaN);
      const block = Number.isFinite(pIndex) ? word.blocks[pIndex] : undefined;
      if (pEl && block?.kind === 'paragraph') {
        const oldText = paragraphPlainText(block.paragraph);
        const newText = this.readWordDomText(pEl);
        const fragmentBase = Number(pEl.getAttribute('data-char-start') ?? 0) || 0;
        const fragmentEndAttr = pEl.getAttribute('data-char-end');
        const splitFragment = fragmentEndAttr !== null && fragmentEndAttr !== ''
          && (Number(fragmentEndAttr) || 0) < oldText.length;
        const fragmentEnd = splitFragment ? Math.min(oldText.length, Number(fragmentEndAttr)) : oldText.length;
        const oldSlice = splitFragment ? oldText.slice(fragmentBase, fragmentEnd) : oldText;
        if (newText.length > oldSlice.length) {
          const insertedLen = newText.length - oldSlice.length;
          const localAfter = this.caretOffset(pEl);
          this.pendingRunFormat.set(null);
          const synced = splitFragment
            ? applyParagraphFragmentTexts(word, block.paragraph, [{ start: fragmentBase, end: fragmentEnd, text: newText }])
            : this.syncParagraphRunsFromDom(pEl, block.paragraph, word);
          if (synced) {
            // Typing format is applied in paragraph offsets: the fragment's own base plus
            // the caret's local offset.
            const from = fragmentBase + Math.max(0, localAfter - insertedLen);
            const to = fragmentBase + localAfter;
            if (pending.clear) clearRunFormat(word, pIndex, from, to);
            else applyFormatToParagraph(word, block.paragraph, from, to, pending);
            this.wordDomDirty = false;
            this.cleanupWordPageTextNodes();
            this.recomputeWordCount();
            this.wordDomVersion.update((v) => v + 1);
            this.wordRenderKey.update((v) => v + 1);
            this.syncDomSelectionCaret('paragraph', pIndex, localAfter);
            return;
          }
        }
      }
    }
    if (this.typingSyncTimer) clearTimeout(this.typingSyncTimer);
    this.typingSyncTimer = setTimeout(() => {
      this.typingSyncTimer = null;
      if (this.wordComposing) return;
      this.rememberWordCaretFromDom();
      // Cleanup + re-render, so the page is rebuilt from the model and the bare
      // text node the browser created is dropped instead of read twice (BUG-241).
      if (article?.classList.contains('op-word-page')) this.syncWordPageFromDom(article, true);
      else this.flushPendingWordDomSync(false);
    }, 250);
  }

  /**
   * Typing happens in the DOM, so the tracked caret must follow it before the
   * model sync re-renders the page (BUG-242). Absolute offsets also account for
   * split fragments, whose element only covers part of the paragraph.
   */
  private rememberWordCaretFromDom(): void {
    const sel = window.getSelection();
    if (!sel || !sel.rangeCount) return;
    const range = sel.getRangeAt(0);
    // Typing over a selection leaves the caret at the end of the range, so the
    // range end is the only safe anchor for both collapsed and extended cases.
    const anchorNode = range.endContainer;
    const host = anchorNode.nodeType === Node.ELEMENT_NODE ? anchorNode as HTMLElement : anchorNode.parentElement;
    const el = host?.closest<HTMLElement>('.op-word-p[data-paragraph]');
    if (!el) return;
    const index = Number(el.getAttribute('data-paragraph'));
    if (!Number.isFinite(index)) return;
    const base = Number(el.getAttribute('data-char-start') ?? 0) || 0;
    this.wordCaretOffset.set({
      paragraphIndex: index,
      offset: base + this.domOffsetAt(el, range.endContainer, range.endOffset),
    });
  }

  flushPendingWordDomSync(cleanupDom = false): void {
    if (this.typingSyncTimer) {
      clearTimeout(this.typingSyncTimer);
      this.typingSyncTimer = null;
    }
    for (const article of this.hostRef.nativeElement.querySelectorAll<HTMLElement>('.op-word-page')) {
      this.syncWordPageFromDom(article, cleanupDom);
    }
  }

  /**
   * Marks the model as authoritative. Called by every command that mutates the
   * document directly (insert picture/table/page break, format, paste, history
   * restore) so a pending DOM to model sync cannot write the previous layout
   * back over the new model.
   */
  private markWordModelFirst(): void {
    this.wordModelEpoch += 1;
    this.wordDomDirty = false;
    if (this.typingSyncTimer) {
      clearTimeout(this.typingSyncTimer);
      this.typingSyncTimer = null;
    }
  }

  onWordEditorFocusIn(): void {
    this.wordEditorFocused = true;
  }

  /**
   * Runs once Angular has rebuilt the pages. Records that the DOM now matches
   * the model and puts the caret back: a re-render replaces the page element,
   * which drops the browser selection and swallows the next Enter or keystroke
   * (BUG-242).
   */
  private afterWordDomRender(): void {
    this.wordDomEpoch = this.wordModelEpoch;
    this.syncWordPageFit();
    // Typing into an empty paragraph leaves a bare text node in the DOM next to
    // the run spans Angular renders. Reading it again would duplicate the text
    // (BUG-241), so the rendered page always wins.
    if (!this.wordComposing) this.cleanupWordPageTextNodes();
    const pendingCaret = this.pendingWordCaret;
    if (pendingCaret) {
      const target = this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${pendingCaret.paragraphIndex}"]`);
      if (target) {
        this.pendingWordCaret = null;
        this.syncDomSelectionCaret('paragraph', pendingCaret.paragraphIndex, pendingCaret.offset);
        return;
      }
    }
    if (!this.wordEditorFocused || this.app() !== 'word') return;
    if (this.wordLocked() || this.wordComposing || this.wordStructureEdit) return;
    const sel = window.getSelection();
    if (sel && sel.rangeCount && !sel.isCollapsed) return;
    const caret = this.wordCaretOffset()
      ?? (this.selectedParagraph() !== null ? { paragraphIndex: this.selectedParagraph()!, offset: 0 } : null);
    if (!caret) return;
    // The stage itself is contenteditable, so `activeElement` being the stage
    // proves nothing. Only leave the selection alone when the caret really is
    // inside a paragraph; otherwise Enter lands on the stage and is lost.
    const anchor = sel && sel.rangeCount ? sel.anchorNode : null;
    const anchorEl = anchor ? (anchor.nodeType === Node.ELEMENT_NODE ? anchor as Element : anchor.parentElement) : null;
    if (anchorEl?.closest('.op-word-p[data-paragraph]')) return;
    this.syncDomSelectionCaret('paragraph', caret.paragraphIndex, caret.offset);
  }

  onWordPageFocusOut(event: FocusEvent): void {
    if (this.wordStructureEdit || this.wordComposing || !this.wordDomDirty) return;
    const container = event.currentTarget as HTMLElement | null;
    const next = event.relatedTarget as Node | null;
    if (!container || !container.isConnected || (next && container.contains(next))) return;
    if (this.typingSyncTimer) {
      clearTimeout(this.typingSyncTimer);
      this.typingSyncTimer = null;
    }
    this.wordTypingUndoPushed = false;
    this.flushPendingWordDomSync(true);
  }

  private isIgnoredDomEl(el: HTMLElement): boolean {
    return el.classList.contains('op-note-ref') || el.classList.contains('op-equation')
      || el.classList.contains('op-rev-del')
      || el.classList.contains('op-word-pagebreak') || el.classList.contains('op-word-unsupported-img')
      || el.classList.contains('op-word-chart') || el.classList.contains('op-word-smartart')
      || el.classList.contains('op-word-textbox') || el.classList.contains('op-word-image-frame')
      || el.classList.contains('op-word-float-inline') || el.classList.contains('op-word-video');
  }

  private readWordDomText(element: HTMLElement): string {
    let out = '';
    const walk = (node: Node): void => {
      if (node.nodeType === Node.TEXT_NODE) {
        out += (node.textContent ?? '').replace(/\u00a0/g, ' ');
        return;
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const el = node as HTMLElement;
      if (this.isIgnoredDomEl(el)) return;
      if (el.tagName === 'BR') {
        if (!el.classList.contains('op-word-empty-br')) out += '\n';
        return;
      }
      if ((el.tagName === 'DIV' || el.tagName === 'P') && el !== element && out.length > 0 && !out.endsWith('\n')) {
        out += '\n';
      }
      for (const child of el.childNodes) walk(child);
    };
    walk(element);
    return out;
  }

  private syncWordPageFromDom(article: HTMLElement, cleanupDom = true): void {
    const word = this.word();
    if (!word) return;
    // The page element records the render key it was built from. If the model
    // has been rendered again since (insert, break, format), this DOM is stale
    // and syncing it would overwrite the new model with the old text.
    const renderedKey = article.getAttribute('data-render-key');
    if (renderedKey !== null && renderedKey !== String(this.wordRenderKey())) return;
    const fragmentsMap = new Map<number, Array<{ element: HTMLElement; text: string }>>();
    for (const element of article.querySelectorAll<HTMLElement>('.op-word-p[data-paragraph]')) {
      const index = Number(element.getAttribute('data-paragraph'));
      if (!Number.isFinite(index)) continue;
      const list = fragmentsMap.get(index) ?? [];
      list.push({ element, text: this.readWordDomText(element) });
      fragmentsMap.set(index, list);
    }
    let anyChanged = false;
    let trackedChanged = false;
    const ensureHistory = (): void => {
      if (!this.wordTypingUndoPushed) {
        this.pushWordHistory();
        this.wordTypingUndoPushed = true;
      }
    };
    for (const [index, fragments] of fragmentsMap) {
      const block = word.blocks[index];
      if (block?.kind !== 'paragraph') continue;
      const paragraph = block.paragraph;
      const totalFragments = this.hostRef.nativeElement.querySelectorAll(`.op-word-p[data-paragraph="${index}"]`).length;
      if (totalFragments === 1 && fragments.length === 1 && !paragraphHasPageBreak(paragraph) && !this.isTocParagraph(paragraph)) {
        const text = fragments[0].text;
        const current = this.tracking() && paragraph.xmlNode
          ? acceptedText(paragraph)
          : paragraph.runs.filter((run) => !run.imagePath && !run.videoUrl && !run.textBox && !run.pageBreak).map((run) => run.text).join('');
        if (text !== current) {
          ensureHistory();
          if (this.tracking() && paragraph.xmlNode) {
            trackWordDiffEdit(paragraph.xmlNode, text, this.authorName());
            syncParagraphModel(paragraph, word);
            this.refreshRevisions();
            trackedChanged = true;
            anyChanged = true;
          } else if (this.syncParagraphRunsFromDom(fragments[0].element, paragraph, word)) {
            anyChanged = true;
          }
          if (text.trim()) this.wordKeepTrailingBlock = false;
        }
        continue;
      }
      const text = fragments.map((f) => f.text).join('');
      const current = paragraph.runs.filter((run) => !run.imagePath).map((run) => run.text).join('');
      if (text !== current) {
        ensureHistory();
        const slices = fragments.map((fragment) => {
          const start = Number(fragment.element.getAttribute('data-char-start') ?? 0) || 0;
          const endAttr = fragment.element.getAttribute('data-char-end');
          const end = endAttr === null || endAttr === '' ? paragraphPlainText(paragraph).length : Number(endAttr) || 0;
          return { start, end, text: fragment.text };
        });
        if (applyParagraphFragmentTexts(word, paragraph, slices)) anyChanged = true;
      }
    }
    const cellChanges: Array<{ paragraph: WordParagraph; element: HTMLElement; text: string }> = [];
    const cellFragmentsMap = new Map<string, {
      paragraph: WordParagraph;
      fragments: Array<{ element: HTMLElement; text: string }>;
    }>();
    for (const element of article.querySelectorAll<HTMLElement>('p[data-cell-block]')) {
      const blockIndex = Number(element.getAttribute('data-cell-block'));
      const row = Number(element.getAttribute('data-cell-row'));
      const cell = Number(element.getAttribute('data-cell-col'));
      const index = Number(element.getAttribute('data-cell-p'));
      const block = word.blocks[blockIndex];
      if (block?.kind !== 'table') continue;
      const paragraph = block.rows[row]?.[cell]?.[index];
      if (!paragraph) continue;
      const text = this.readWordDomText(element);
      if (element.hasAttribute('data-cell-start')) {
        const key = `${blockIndex}:${row}:${cell}:${index}`;
        const entry = cellFragmentsMap.get(key) ?? { paragraph, fragments: [] };
        entry.fragments.push({ element, text });
        cellFragmentsMap.set(key, entry);
      } else {
        const current = paragraph.runs.filter((run) => !run.imagePath).map((run) => run.text).join('');
        if (text !== current) cellChanges.push({ paragraph, element, text });
      }
    }
    for (const { paragraph, fragments } of cellFragmentsMap.values()) {
      const slices = fragments.map((fragment) => {
        const start = Number(fragment.element.getAttribute('data-cell-start') ?? 0) || 0;
        const endAttr = fragment.element.getAttribute('data-cell-end');
        const end = endAttr === null || endAttr === '' ? paragraphPlainText(paragraph).length : Number(endAttr) || 0;
        return { start, end, text: fragment.text };
      });
      const current = paragraphPlainText(paragraph);
      const needsSync = slices.some((s) => current.slice(s.start, Math.min(current.length, s.end)) !== s.text);
      if (needsSync) {
        ensureHistory();
        if (applyParagraphFragmentTexts(word, paragraph, slices)) anyChanged = true;
      }
    }
    for (const element of article.querySelectorAll<HTMLElement>('p[data-nested-path]')) {
      const path = element.getAttribute('data-nested-path') ?? '';
      const row = Number(element.getAttribute('data-cell-row'));
      const cell = Number(element.getAttribute('data-cell-col'));
      const index = Number(element.getAttribute('data-cell-p'));
      const nested = this.resolveNestedTable(word, path);
      const paragraph = nested?.rows[row]?.[cell]?.[index];
      if (!paragraph) continue;
      const text = this.readWordDomText(element);
      const current = paragraph.runs.filter((run) => !run.imagePath).map((run) => run.text).join('');
      if (text !== current) cellChanges.push({ paragraph, element, text });
    }
    if (cellChanges.length) {
      ensureHistory();
      for (const change of cellChanges) {
        this.syncParagraphRunsFromDom(change.element, change.paragraph, word);
      }
      anyChanged = true;
    }
    if (!anyChanged) {
      if (cleanupDom && this.wordDomDirty) {
        this.wordDomDirty = false;
        this.cleanupWordPageTextNodes();
        this.wordDomVersion.update((value) => value + 1);
        this.wordRenderKey.update((value) => value + 1);
      }
      return;
    }
    this.recomputeWordCount();
    this.dirty.set(true);
    if (cleanupDom) {
      this.wordDomDirty = false;
      this.cleanupWordPageTextNodes();
      this.refreshWordSignal();
      if (trackedChanged) this.revisionTick.update((v) => v + 1);
      this.wordDomVersion.update((value) => value + 1);
      this.wordRenderKey.update((value) => value + 1);
      this.scheduleWordMeasure(100);
    }
  }

  private isPreservedNonTextRun(r: WordRun): boolean {
    return Boolean(
      r.imagePath || r.videoUrl || r.textBox || r.pageBreak || r.columnBreak
      || r.equation || r.chart || r.smartArt || r.noteRef || r.group || r.mergeField || r.mergeRule,
    );
  }

  private sameRunStyle(a: WordRun, b: WordRun): boolean {
    return a.bold === b.bold && a.italic === b.italic && a.underline === b.underline
      && a.underlineStyle === b.underlineStyle && a.strike === b.strike && a.dstrike === b.dstrike
      && a.caps === b.caps && a.smallCaps === b.smallCaps && a.vertAlign === b.vertAlign
      && a.color === b.color && a.sizePt === b.sizePt && a.font === b.font
      && a.highlight === b.highlight && a.shading === b.shading && a.charSpacingPx === b.charSpacingPx
      && a.rStyle === b.rStyle && a.link === b.link;
  }

  private syncParagraphRunsFromDom(element: HTMLElement, paragraph: WordParagraph, word: WordDocument): boolean {
    const existing = paragraph.runs;
    const isNonText = (r: WordRun): boolean => this.isPreservedNonTextRun(r);
    const preservedNonText = existing.filter(isNonText);
    const rebuilt: WordRun[] = [];
    let lastTemplate: WordRun | null = existing.find((r) => !isNonText(r)) ?? null;
    const collect = (node: Node, activeStyle: WordRun | null = null): void => {
      if (node.nodeType === Node.TEXT_NODE) {
        const txt = (node.textContent ?? '').replace(/\u00a0/g, ' ');
        if (txt) rebuilt.push({ ...(activeStyle ?? lastTemplate ?? {}), text: txt });
        return;
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const el = node as HTMLElement;
      if (el.classList.contains('op-rev-del')) return;
      if (el.tagName === 'BR') {
        if (!el.classList.contains('op-word-empty-br')) {
          rebuilt.push({ ...(activeStyle ?? lastTemplate ?? {}), text: '\n' });
        }
        return;
      }
      const rawIdx = el.getAttribute('data-run-index');
      if (rawIdx !== null && (el.tagName === 'SPAN' || el.tagName === 'A')
        && !el.classList.contains('op-word-pagebreak') && !el.classList.contains('op-equation')) {
        const idx = Number(rawIdx);
        const orig = Number.isFinite(idx) ? existing[idx] : undefined;
        if (orig && !isNonText(orig)) {
          lastTemplate = orig;
          for (const child of el.childNodes) collect(child, orig);
          return;
        }
      }
      if (el.hasAttribute('data-run-index') || el.classList.contains('op-word-float-inline')) {
        const idx = Number(el.getAttribute('data-run-index'));
        const orig = Number.isFinite(idx) ? existing[idx] : undefined;
        if (orig) rebuilt.push(orig);
        return;
      }
      for (const child of el.childNodes) collect(child, activeStyle);
    };
    for (const child of element.childNodes) collect(child);
    const merged: WordRun[] = [];
    for (const run of rebuilt) {
      if (preservedNonText.includes(run)) {
        merged.push(run);
        continue;
      }
      const prev = merged[merged.length - 1];
      if (prev && !preservedNonText.includes(prev) && this.sameRunStyle(prev, run)) {
        prev.text += run.text;
      } else {
        merged.push({ ...run });
      }
    }
    for (const extra of preservedNonText) {
      if (!merged.includes(extra)) merged.push(extra);
    }
    paragraph.runs = merged.length ? merged : [{ ...(lastTemplate ?? {}), text: '' }];
    rewriteParagraphRuns(paragraph, word);
    return true;
  }

  private cleanupWordPageTextNodes(): void {
    for (const paragraph of this.hostRef.nativeElement.querySelectorAll<HTMLElement>('.op-word-p')) {
      for (const node of [...paragraph.childNodes]) {
        if (node.nodeType === Node.TEXT_NODE && (node.textContent ?? '').trim()) paragraph.removeChild(node);
      }
    }
  }

  private handleWordParagraphKey(index: number, paragraph: HTMLElement | null, event: KeyboardEvent): void {
    if (!paragraph?.isContentEditable || this.wordComposing || (event as KeyboardEvent).isComposing) return;
    if (!event.ctrlKey && !event.metaKey && !event.altKey
      && (event.key.length === 1 || event.key === 'Backspace' || event.key === 'Delete')) {
      if (!this.wordTypingUndoPushed) {
        this.flushPendingWordDomSync(false);
        this.pushWordHistory();
        this.wordTypingUndoPushed = true;
      }
      if (this.typingUndoTimer) clearTimeout(this.typingUndoTimer);
      this.typingUndoTimer = setTimeout(() => {
        this.typingUndoTimer = null;
        this.wordTypingUndoPushed = false;
      }, 800);
    }
    if (this.wordMultiSelection()) {
      const multi = this.wordMultiSelection()!;
      if (event.key === 'Backspace' || event.key === 'Delete') {
        event.preventDefault();
        this.deleteWordMultiSelection();
        return;
      }
      if (event.key === 'Enter' && !event.shiftKey) {
        event.preventDefault();
        const afterBlock = this.word()?.blocks[multi.startParagraph];
        const lenAfter = afterBlock?.kind === 'paragraph' ? paragraphPlainText(afterBlock.paragraph).length : 0;
        this.deleteWordMultiSelection();
        const curBlock = this.word()?.blocks[multi.startParagraph];
        if (curBlock?.kind === 'paragraph') {
          const curText = paragraphPlainText(curBlock.paragraph);
          this.splitWordParagraph(multi.startParagraph, curText, Math.min(multi.startOffset, Math.max(lenAfter, curText.length)));
        }
        return;
      }
      if (event.key.length === 1 && !event.ctrlKey && !event.metaKey && !event.altKey) {
        event.preventDefault();
        this.deleteWordMultiSelection();
        const word = this.word();
        if (word && word.blocks[multi.startParagraph]?.kind === 'paragraph') {
          replaceParagraphRange(word, multi.startParagraph, multi.startOffset, multi.startOffset, event.key);
          this.afterWordTextChange();
          this.syncDomSelectionCaret('paragraph', multi.startParagraph, multi.startOffset + event.key.length);
        }
        return;
      }
    }
    const block = this.word()?.blocks[index];
    const base = Number(paragraph.getAttribute('data-char-start') ?? 0) || 0;
    const domText = this.readWordDomText(paragraph);
    const fragments = this.hostRef.nativeElement.querySelectorAll(`.op-word-p[data-paragraph="${index}"]`).length;
    const text = base === 0 && fragments <= 1
      ? domText
      : (block?.kind === 'paragraph' ? block.paragraph.runs.map((run) => run.text ?? '').join('') : domText);
    const offset = base + this.caretOffset(paragraph);
    if (event.key === 'Tab') {
      event.preventDefault();
      if (event.shiftKey) {
        if (block?.kind === 'paragraph' && block.paragraph.listType) {
          this.adjustWordListLevel(index, -1);
        } else {
          this.indentWordParagraph(-720);
        }
      } else if (block?.kind === 'paragraph' && (block.paragraph.listType || offset === 0)) {
        if (block.paragraph.listType) this.adjustWordListLevel(index, 1);
        else this.indentWordParagraph(720);
      } else {
        const word = this.word();
        if (word && block?.kind === 'paragraph') {
          this.pushWordHistory();
          replaceParagraphRange(word, index, offset, offset, '\t');
          this.afterWordTextChange();
          this.syncDomSelectionCaret('paragraph', index, offset + 1);
        }
      }
      return;
    }
    if (event.key === 'Enter' && event.shiftKey) {
      event.preventDefault();
      const word = this.word();
      if (word && block?.kind === 'paragraph') {
        if (base === 0 && fragments <= 1) this.syncParagraphRunsFromDom(paragraph, block.paragraph, word);
        const selRange = this.wordSelection();
        const from = selRange?.paragraphIndex === index && selRange.end > selRange.start ? selRange.start : offset;
        const to = selRange?.paragraphIndex === index && selRange.end > selRange.start ? selRange.end : offset;
        this.pushWordHistory();
        replaceParagraphRange(word, index, from, to, '\n');
        this.wordSelection.set(null);
        this.afterWordTextChange();
        this.syncDomSelectionCaret('paragraph', index, from + 1);
      }
      return;
    }
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      if (block?.kind === 'paragraph' && text.trim() === '' && block.paragraph.listType) {
        this.toggleWordList(block.paragraph.listType);
        return;
      }
      const selRange = this.wordSelection();
      if (selRange?.paragraphIndex === index && selRange.end > selRange.start) {
        this.wordSelection.set(null);
        this.splitWordParagraph(index, text, selRange.start, selRange.end);
      } else {
        this.splitWordParagraph(index, text, offset);
      }
      return;
    }
    const sel = window.getSelection();
    if (event.key === 'Backspace' && offset === 0 && (sel?.isCollapsed ?? true)) {
      event.preventDefault();
      if (block?.kind === 'paragraph' && block.paragraph.listType) {
        this.toggleWordList(block.paragraph.listType);
        return;
      }
      if (block?.kind === 'paragraph' && (block.paragraph.indent ?? 0) > 0) {
        this.indentWordParagraph(-720);
        return;
      }
      this.mergeWordParagraph(index, text);
      return;
    }
    if (event.key === 'Delete' && offset >= text.length && (sel?.isCollapsed ?? true)) {
      const nextBlock = this.word()?.blocks[index + 1];
      if (nextBlock?.kind === 'paragraph') {
        event.preventDefault();
        const word = this.word();
        if (word && block?.kind === 'paragraph' && base === 0 && fragments <= 1) {
          this.syncParagraphRunsFromDom(paragraph, block.paragraph, word);
        }
        const nextText = nextBlock.paragraph.runs.map((run) => run.text ?? '').join('');
        this.mergeWordParagraph(index + 1, nextText, offset);
        return;
      }
    }
    if ((event.key === 'ArrowLeft' || event.key === 'ArrowUp') && !event.shiftKey && (sel?.isCollapsed ?? true)) {
      const atStart = offset === 0;
      const crossLineUp = event.key === 'ArrowUp' && this.isCaretOnBoundaryVisualLine(paragraph, -1);
      if (atStart || crossLineUp) {
        if (event.key === 'ArrowUp' && !atStart) {
          const allFrags = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>(`.op-word-p[data-paragraph="${index}"]`)];
          const fragIdx = allFrags.indexOf(paragraph);
          if (fragIdx > 0) {
            event.preventDefault();
            const prevFrag = allFrags[fragIdx - 1];
            this.placeCaret(prevFrag, this.readWordDomText(prevFrag).length);
            return;
          }
          if (this.moveWordCaretBoundary(index, -1)) event.preventDefault();
          return;
        }
        if (atStart && this.moveWordCaretBoundary(index, -1)) event.preventDefault();
      }
      return;
    }
    if ((event.key === 'ArrowRight' || event.key === 'ArrowDown') && !event.shiftKey && (sel?.isCollapsed ?? true)) {
      const atEnd = offset >= text.length;
      const crossLineDown = event.key === 'ArrowDown' && this.isCaretOnBoundaryVisualLine(paragraph, 1);
      if (atEnd || crossLineDown) {
        if (event.key === 'ArrowDown' && !atEnd) {
          const allFrags = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>(`.op-word-p[data-paragraph="${index}"]`)];
          const fragIdx = allFrags.indexOf(paragraph);
          if (fragIdx >= 0 && fragIdx < allFrags.length - 1) {
            event.preventDefault();
            this.placeCaret(allFrags[fragIdx + 1], 0);
            return;
          }
          if (this.moveWordCaretBoundary(index, 1)) event.preventDefault();
          return;
        }
        if (atEnd && this.moveWordCaretBoundary(index, 1)) event.preventDefault();
      }
    }
  }

  private domOffsetAt(element: HTMLElement, targetNode: Node, targetOffset: number): number {
    if (!element.contains(targetNode)) return 0;
    let total = 0;
    let done = false;
    const walk = (node: Node): void => {
      if (done) return;
      if (node === targetNode) {
        if (node.nodeType === Node.TEXT_NODE) {
          total += targetOffset;
          done = true;
          return;
        }
        const limit = Math.min(targetOffset, node.childNodes.length);
        for (let i = 0; i < limit && !done; i++) walk(node.childNodes[i]);
        done = true;
        return;
      }
      if (node.nodeType === Node.TEXT_NODE) {
        total += (node.textContent ?? '').length;
        return;
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const el = node as HTMLElement;
      if (this.isIgnoredDomEl(el)) return;
      if (el.tagName === 'BR') {
        if (!el.classList.contains('op-word-empty-br')) total += 1;
        return;
      }
      for (const child of el.childNodes) {
        if (done) break;
        walk(child);
      }
    };
    walk(element);
    return total;
  }

  private caretOffset(element: HTMLElement): number {
    const selection = window.getSelection();
    if (!selection?.rangeCount) return 0;
    const range = selection.getRangeAt(0);
    return this.domOffsetAt(element, range.startContainer, range.startOffset);
  }

  private adjacentWordParagraph(index: number, direction: -1 | 1): number | null {
    const word = this.word();
    if (!word) return null;
    const next = index + direction;
    if (next < 0 || next >= word.blocks.length) return null;
    return word.blocks[next].kind === 'paragraph' ? next : null;
  }

  private focusWordParagraph(index: number, offset: number): void {
    this.syncDomSelectionCaret('paragraph', index, offset);
  }

  private adjustWordListLevel(index: number, delta: -1 | 1): void {
    const word = this.word();
    const block = word?.blocks[index];
    if (!word || block?.kind !== 'paragraph') return;
    const p = block.paragraph;
    const current = p.listLevel ?? 0;
    const next = Math.max(0, Math.min(8, current + delta));
    if (next === current) return;
    this.pushWordHistory();
    p.listLevel = next;
    p.indent = next > 0 ? next * 720 : undefined;
    if (p.xmlNode) {
      const pPr = findChild(p.xmlNode, 'w:pPr');
      const numPr = findChild(pPr, 'w:numPr');
      const ilvl = findChild(numPr, 'w:ilvl');
      if (ilvl) ilvl.attrs['w:val'] = String(next);
    }
    applyParagraphFormat(word, index, { indent: p.indent ?? 0 });
    this.afterWordFormatChange();
  }

  private deleteWordMultiSelection(): void {
    const word = this.word();
    const multi = this.wordMultiSelection();
    if (!word || !multi) return;
    this.wordStructureEdit = true;
    this.pushWordHistory();
    const startBlock = word.blocks[multi.startParagraph];
    const endBlock = word.blocks[multi.endParagraph];
    if (startBlock?.kind === 'paragraph') {
      const [headRuns] = splitRunsAtOffset(startBlock.paragraph.runs, multi.startOffset);
      const tailRuns = endBlock?.kind === 'paragraph'
        ? splitRunsAtOffset(endBlock.paragraph.runs, multi.endOffset)[1]
        : [];
      startBlock.paragraph.runs = mergeRuns([...headRuns, ...tailRuns]);
      if (!startBlock.paragraph.runs.length) startBlock.paragraph.runs = [{ text: '' }];
      if (startBlock.paragraph.xmlNode) rewriteParagraphRuns(startBlock.paragraph, word);
    }
    for (let i = multi.endParagraph; i > multi.startParagraph; i--) {
      const blk = word.blocks[i];
      if (blk?.kind === 'paragraph' && blk.paragraph.xmlNode && word.xmlRoot) {
        const parent = this.findXmlParent(word.xmlRoot, blk.paragraph.xmlNode);
        if (parent) parent.children = parent.children.filter((c) => c !== blk.paragraph.xmlNode);
      } else if (blk?.kind === 'table' && blk.xmlNode && word.xmlRoot) {
        const parent = this.findXmlParent(word.xmlRoot, blk.xmlNode);
        if (parent) parent.children = parent.children.filter((c) => c !== blk.xmlNode);
      }
      word.blocks.splice(i, 1);
    }
    if (!word.blocks.length) word.blocks.push({ kind: 'paragraph', paragraph: { runs: [{ text: '' }] } });
    this.wordMultiSelection.set(null);
    this.wordSelection.set(null);
    this.selectedParagraph.set(multi.startParagraph);
    this.afterWordStructureChange();
    this.syncDomSelectionCaret('paragraph', multi.startParagraph, multi.startOffset);
  }

  private splitWordParagraph(index: number, text: string, offset: number, deleteEndOffset?: number): void {
    const word = this.word();
    const block = word?.blocks[index];
    if (!word || block?.kind !== 'paragraph') return;
    const pEl = this.findWordParagraphElementForOffset(index, offset);
    if (pEl && this.readWordDomText(pEl).replace(/\r?\n$/, '') === text) {
      this.syncParagraphRunsFromDom(pEl, block.paragraph, word);
    }
    this.wordStructureEdit = true;
    this.pushWordHistory();
    if (deleteEndOffset !== undefined && deleteEndOffset > offset) {
      replaceParagraphRange(word, index, offset, deleteEndOffset, '');
    }
    const updatedText = paragraphPlainText(block.paragraph);
    const splitPos = Math.max(0, Math.min(offset, updatedText.length));
    const after = updatedText.slice(splitPos);
    const isHeadingEnd = after === '' && /^(Heading[1-6]|Title|Subtitle)$/i.test(block.paragraph.style ?? '');
    const [headRuns, tailRuns] = splitRunsAtOffset(block.paragraph.runs, splitPos);
    const templateRun = headRuns[headRuns.length - 1] ?? tailRuns[0] ?? { text: '' };
    block.paragraph.runs = headRuns.length ? headRuns : [{ ...templateRun, text: '' }];
    const node = block.paragraph.xmlNode;
    const parent = node && word.xmlRoot ? this.findXmlParent(word.xmlRoot, node) : null;
    if (node) rewriteParagraphRuns(block.paragraph, word);
    let clone: XmlNode | undefined;
    if (node) {
      clone = this.cloneXmlNode(node);
      const clonePPr = clone.children.find((child) => child.name === 'w:pPr');
      if (clonePPr) {
        clonePPr.children = clonePPr.children.filter((child) =>
          child.name !== 'w:sectPr' && (!isHeadingEnd || child.name !== 'w:pStyle'));
      }
      clone.children = clone.children.filter((child) =>
        child.name !== 'w:bookmarkStart'
        && child.name !== 'w:bookmarkEnd'
        && child.name !== 'w:commentRangeStart'
        && child.name !== 'w:commentRangeEnd'
        && !(child.name === 'w:r' && child.children.some((c) => c.name === 'w:commentReference')
          && !child.children.some((c) => c.name === 'w:t' || c.name === 'w:drawing' || c.name === 'w:pict')));
      if (parent) {
        const position = parent.children.indexOf(node);
        parent.children.splice(position >= 0 ? position + 1 : parent.children.length, 0, clone);
      }
    }
    const paragraph: WordParagraph = {
      ...block.paragraph,
      style: isHeadingEnd ? undefined : block.paragraph.style,
      headingLevel: isHeadingEnd ? undefined : block.paragraph.headingLevel,
      runs: tailRuns.length ? tailRuns : [{ ...templateRun, text: '' }],
      xmlNode: clone,
      sectionBreakAfter: undefined,
      keepNext: undefined,
    };
    if (clone) rewriteParagraphRuns(paragraph, word);
    word.blocks.splice(index + 1, 0, { kind: 'paragraph', paragraph, sectionIndex: block.sectionIndex });
    this.wordKeepTrailingBlock = true;
    this.cleanupWordPageTextNodes();
    this.refreshWordSignal();
    this.wordDomVersion.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.recomputeWordCount();
    this.scheduleWordMeasure(60);
    this.dirty.set(true);
    this.wordCaretOffset.set({ paragraphIndex: index + 1, offset: 0 });
    this.pendingWordCaret = { paragraphIndex: index + 1, offset: 0 };
    this.selectedParagraph.set(index + 1);
    this.syncDomSelectionCaret('paragraph', index + 1, 0);
  }

  private mergeWordParagraph(index: number, text: string, caretOffsetOverride?: number): void {
    const word = this.word();
    const block = word?.blocks[index];
    const previousIndex = index - 1;
    const previous = word?.blocks[previousIndex];
    if (!word || block?.kind !== 'paragraph' || previous?.kind !== 'paragraph') return;
    const prevEl = this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${previousIndex}"]`);
    const prevFragments = this.hostRef.nativeElement.querySelectorAll(`.op-word-p[data-paragraph="${previousIndex}"]`).length;
    if (prevEl && prevFragments <= 1) this.syncParagraphRunsFromDom(prevEl, previous.paragraph, word);
    const currEl = this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${index}"]`);
    const currFragments = this.hostRef.nativeElement.querySelectorAll(`.op-word-p[data-paragraph="${index}"]`).length;
    if (currEl && currFragments <= 1) this.syncParagraphRunsFromDom(currEl, block.paragraph, word);
    const previousText = paragraphPlainText(previous.paragraph);
    this.wordStructureEdit = true;
    this.pushWordHistory();
    const tailRuns = block.paragraph.runs.filter((r) => (r.text && r.text.length > 0) || this.isPreservedNonTextRun(r));
    previous.paragraph.runs = mergeRuns([
      ...previous.paragraph.runs.filter((r) => (r.text && r.text.length > 0) || this.isPreservedNonTextRun(r)),
      ...(tailRuns.length ? tailRuns : (text ? [{ text }] : [])),
    ]);
    if (!previous.paragraph.runs.length) previous.paragraph.runs = [{ text: '' }];
    if (previous.paragraph.xmlNode) rewriteParagraphRuns(previous.paragraph, word);
    if (block.paragraph.xmlNode) {
      const parent = word.xmlRoot ? this.findXmlParent(word.xmlRoot, block.paragraph.xmlNode) : null;
      if (parent) parent.children = parent.children.filter((child) => child !== block.paragraph.xmlNode);
    }
    word.blocks.splice(index, 1);
    this.cleanupWordPageTextNodes();
    this.refreshWordSignal();
    this.wordDomVersion.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.recomputeWordCount();
    this.scheduleWordMeasure(60);
    this.dirty.set(true);
    this.syncDomSelectionCaret('paragraph', previousIndex, caretOffsetOverride ?? previousText.length);
  }

  private findXmlParent(node: XmlNode, target: XmlNode): XmlNode | null {
    for (const child of node.children) {
      if (child === target) return node;
      const parent = this.findXmlParent(child, target);
      if (parent) return parent;
    }
    return null;
  }

  private cloneXmlNode(node: XmlNode): XmlNode {
    return { name: node.name, attrs: { ...node.attrs }, text: node.text, children: node.children.map((child) => this.cloneXmlNode(child)) };
  }

  onMarkupBlur(index: number, block: WordBlock, event: Event): void {
    if (this.wordComposing || block.kind !== 'paragraph') return;
    const text = this.readWordDomText(event.target as HTMLElement);
    if (text === acceptedText(block.paragraph)) return;
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (this.tracking()) {
      if (block.paragraph.xmlNode) {
        trackWordDiffEdit(block.paragraph.xmlNode, text, this.authorName());
        syncParagraphModel(block.paragraph, word);
      } else {
        setAcceptedText(block.paragraph, text, word);
      }
      this.refreshRevisions();
    } else {
      setAcceptedText(block.paragraph, text, word);
      this.refreshRevisions();
    }
    this.recomputeWordCount();
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }

  toggleHeaderFooter(): void {
    if (this.headerFooterOpen()) {
      this.headerFooterOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('headerFooter');
    this.loadHeaderFooter();
    this.headerFooterOpen.set(true);
  }

  updateHeaderText(value: string, sectionIndex = 0): void {
    this.headerText.set(value);
    const ref = this.ensureHeaderFooter('header', sectionIndex);
    if (!ref) return;
    setHeaderFooterText(ref, value);
    this.wordRenderKey.update((tick) => tick + 1);
    this.dirty.set(true);
  }

  /** Double-clicking the page header/footer edits that section in place, like Word 365. */
  beginHeaderFooterEdit(kind: 'header' | 'footer', sectionIndex = 0, pageIndex = 0): void {
    if (!this.doc() || this.wordLocked()) return;
    this.headerFooterEditSection.set(sectionIndex);
    this.headerFooterEditPageIndex = pageIndex;
    this.loadHeaderFooter(sectionIndex);
    const word = this.word();
    const ref = word?.sections?.[sectionIndex]?.[kind === 'header' ? 'headers' : 'footers']?.find((item) => item.type === 'default')
      ?? word?.sections?.[sectionIndex]?.[kind === 'header' ? 'headers' : 'footers']?.[0];
    const firstLine = ref?.lines?.[0];
    this.headerRichBold.set(Boolean(firstLine?.bold));
    this.headerRichItalic.set(Boolean(firstLine?.italic));
    this.headerRichAlign.set(firstLine?.align ?? 'left');
    this.headerFooterEdit.set(kind);
    setTimeout(() => {
      const page = this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-page[data-page="${pageIndex}"]`);
      const element = page?.querySelector<HTMLElement>(`.op-word-${kind}-edit`)
        ?? this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-${kind}-edit`);
      if (!element) return;
      this.activeHeaderFooterEl = element;
      element.focus();
      const range = document.createRange();
      range.selectNodeContents(element);
      range.collapse(false);
      const selection = window.getSelection();
      selection?.removeAllRanges();
      selection?.addRange(range);
    }, 0);
  }

  setActiveHeaderFooterEl(event: Event): void {
    this.activeHeaderFooterEl = event.target as HTMLElement | null;
  }

  commitHeaderFooterEdit(kind: 'header' | 'footer', event: Event): void {
    this.commitHeaderFooterText(kind, event.target as HTMLElement | null);
  }

  private commitHeaderFooterText(kind: 'header' | 'footer', element: HTMLElement | null): void {
    if (this.headerFooterEdit() !== kind) return;
    const text = (element?.innerText ?? '')
      .replace(/\u00a0/g, ' ').replace(/\r\n/g, '\n').trimEnd();
    const sectionIndex = this.headerFooterEditSection();
    this.pushWordHistory();
    const lines: HeaderFooterLine[] = text.split('\n').map((line) => ({
      text: line,
      ...(this.headerRichBold() ? { bold: true } : {}),
      ...(this.headerRichItalic() ? { italic: true } : {}),
      ...(this.headerRichAlign() !== 'left' ? { align: this.headerRichAlign() } : {}),
    }));
    const ref = this.ensureHeaderFooter(kind, sectionIndex);
    if (ref) {
      if (this.headerRichBold() || this.headerRichItalic() || this.headerRichAlign() !== 'left') {
        setHeaderFooterRichText(ref, lines);
        if (kind === 'header') this.headerText.set(ref.text);
        else this.footerText.set(ref.text);
        this.wordRenderKey.update((tick) => tick + 1);
        this.dirty.set(true);
      } else if (kind === 'header') {
        this.updateHeaderText(text, sectionIndex);
      } else {
        this.updateFooterText(text, sectionIndex);
      }
    }
    this.activeHeaderFooterEl = null;
    this.headerFooterEdit.set(null);
  }

  applyHeaderFooterRichTool(action: 'bold' | 'italic' | 'left' | 'center' | 'right'): void {
    if (action === 'bold') this.headerRichBold.update((v) => !v);
    else if (action === 'italic') this.headerRichItalic.update((v) => !v);
    else this.headerRichAlign.set(action);
  }

  onHeaderFooterKeydown(event: KeyboardEvent, kind: 'header' | 'footer'): void {
    event.stopPropagation();
    if (this.wordComposing || event.isComposing) return;
    if (event.key === 'Escape') {
      event.preventDefault();
      this.activeHeaderFooterEl = null;
      this.headerFooterEdit.set(null);
      return;
    }
    if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) {
      event.preventDefault();
      this.commitHeaderFooterText(kind, event.target as HTMLElement | null);
    }
  }

  finishHeaderFooterEdit(): void {
    const kind = this.headerFooterEdit();
    if (!kind) return;
    const active = document.activeElement as HTMLElement | null;
    const element = active?.closest<HTMLElement>('.op-word-header-edit, .op-word-footer-edit')
      ?? (this.activeHeaderFooterEl?.isConnected ? this.activeHeaderFooterEl : null)
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-page[data-page="${this.headerFooterEditPageIndex}"] .op-word-${kind}-edit`)
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-word-${kind}-edit`);
    if (element) this.commitHeaderFooterText(kind, element);
    else {
      this.activeHeaderFooterEl = null;
      this.headerFooterEdit.set(null);
    }
  }

  updateFooterText(value: string, sectionIndex = 0): void {
    this.footerText.set(value);
    const ref = this.ensureHeaderFooter('footer', sectionIndex);
    if (!ref) return;
    setHeaderFooterText(ref, value);
    this.wordRenderKey.update((tick) => tick + 1);
    this.dirty.set(true);
  }

  private activeSectionIndex(): number {
    const idx = this.selectedParagraph();
    const blk = idx !== null ? this.word()?.blocks[idx] : undefined;
    return blk?.sectionIndex ?? 0;
  }

  insertFooterPageNumber(): void {
    const secIdx = this.activeSectionIndex();
    const ref = this.ensureHeaderFooter('footer', secIdx);
    if (!ref) return;
    this.pushWordHistory();
    insertPageNumberField(ref);
    this.footerPageNumber.set(true);
    this.wordRenderKey.update((v) => v + 1);
    this.dirty.set(true);
  }

  applyPageNumberingSettings(): void {
    const word = this.word();
    const section = word ? (sectionAt(word, this.activeSectionIndex()) ?? this.currentSection()) : null;
    if (!section) return;
    this.pushWordHistory();
    setPageNumbering(section, this.pageNumberFormat(), this.pageNumberStart() ?? undefined);
    this.wordRenderKey.update((v) => v + 1);
    this.dirty.set(true);
  }

  updateDifferentFirstPage(value: boolean): void {
    this.differentFirstPage.set(value);
    const word = this.word();
    const section = word ? (sectionAt(word, this.activeSectionIndex()) ?? this.currentSection()) : null;
    if (!section) return;
    this.pushWordHistory();
    setTitlePage(section, value);
    this.wordRenderKey.update((v) => v + 1);
    this.dirty.set(true);
  }

  toggleNotes(): void {
    if (this.notesPanelOpen()) {
      this.notesPanelOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('notes');
    const word = this.word();
    this.wordNotes.set(word?.notes ?? null);
    this.notesTick.update((value) => value + 1);
    this.notesPanelOpen.set(true);
  }

  addWordNote(): void {
    const word = this.word();
    const notes = this.wordNotes();
    const index = this.selectedParagraph();
    const text = this.wordNoteDraft().trim();
    if (!word || !notes || index === null || !text) return;
    this.pushWordHistory();
    const offset = this.wordCaretOffset()?.paragraphIndex === index ? this.wordCaretOffset()!.offset : undefined;
    ensureNote(word, notes, this.noteKind(), text, index, offset);
    this.wordNoteDraft.set('');
    this.notesTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  removeNoteItem(note: WordNote): void {
    const word = this.word();
    const notes = this.wordNotes();
    if (!word || !notes) return;
    this.pushWordHistory();
    deleteNote(word, notes, note.kind, note.id);
    this.notesTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  updateWordNoteText(note: WordNote, nextText: string): void {
    const notes = this.wordNotes();
    if (!notes) return;
    const cleaned = nextText.replace(/\u00a0/g, ' ').trim();
    if (cleaned === note.text) return;
    this.pushWordHistory();
    if (!updateNoteText(notes, note.kind, note.id, cleaned)) return;
    this.notesTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  jumpToNoteFromRef(ref: { kind: 'footnote' | 'endnote'; id: number }, event: Event): void {
    event.stopPropagation();
    const el = this.hostRef.nativeElement.querySelector<HTMLElement>(
      `.op-word-notes p[data-note-kind="${ref.kind}"][data-note-id="${ref.id}"]`);
    el?.scrollIntoView({ block: 'center', behavior: 'smooth' });
  }

  formattedNoteNumber(note: WordNote): string {
    const fmt = note.kind === 'footnote'
      ? (this.wordNotes()?.footnoteFormat ?? 'decimal')
      : (this.wordNotes()?.endnoteFormat ?? 'lowerRoman');
    return this.formatSequenceNumeral(note.numbering, fmt);
  }

  formattedPageNumber(pageIndex: number, sectionIndex = 0): string {
    const sec = this.word()?.sections?.[sectionIndex];
    const fmt = sec?.pageNumberFormat ?? 'decimal';
    const start = sec?.pageNumberStart ?? 1;
    let withinSection = 0;
    const pages = this.wordPages();
    for (let i = pageIndex; i >= 0 && (pages[i]?.sectionIndex ?? 0) === sectionIndex; i--) {
      withinSection++;
    }
    const num = Math.max(1, start + withinSection - 1);
    return this.formatSequenceNumeral(num, fmt);
  }

  formattedNumPages(sectionIndex = 0): string {
    const sec = this.word()?.sections?.[sectionIndex];
    return this.formatSequenceNumeral(this.wordPageCount(), sec?.pageNumberFormat ?? 'decimal');
  }

  private formatSequenceNumeral(n: number, fmt: string): string {
    if (fmt === 'lowerRoman' || fmt === 'upperRoman') {
      const vals: Array<[number, string]> = [
        [1000, 'm'], [900, 'cm'], [500, 'd'], [400, 'cd'], [100, 'c'], [90, 'xc'],
        [50, 'l'], [40, 'xl'], [10, 'x'], [9, 'ix'], [5, 'v'], [4, 'iv'], [1, 'i'],
      ];
      let v = Math.max(1, n);
      let out = '';
      for (const [k, s] of vals) { while (v >= k) { out += s; v -= k; } }
      return fmt === 'upperRoman' ? out.toUpperCase() : out;
    }
    if (fmt === 'lowerLetter' || fmt === 'upperLetter') {
      const idx = Math.max(0, n - 1);
      const letter = String.fromCharCode(97 + (idx % 26)).repeat(Math.floor(idx / 26) + 1);
      return fmt === 'upperLetter' ? letter.toUpperCase() : letter;
    }
    return String(n);
  }

  wordParagraphTabSize(paragraph: WordParagraph): string | null {
    const firstPx = paragraph.tabs?.[0]?.posPx;
    if (!firstPx) return null;
    const px = Math.max(16, Math.round(firstPx));
    return `${px}px`;
  }

  wordTabParts(run: WordRun): string[] {
    return run.text ? run.text.split('\t') : [];
  }

  wordTabLeaderClass(run: WordRun, tabIndex: number): string {
    const p = this.findRunContext(run)?.paragraph;
    const leader = p?.tabs?.[tabIndex]?.leader;
    if (leader === 'dot') return 'op-word-tab-dot';
    if (leader === 'hyphen') return 'op-word-tab-hyphen';
    if (leader === 'underscore') return 'op-word-tab-underscore';
    return '';
  }

  wordTabWidthPx(run: WordRun, tabIndex: number): number {
    const p = this.findRunContext(run)?.paragraph;
    const tabs = p?.tabs ?? [];
    if (!tabs.length) return 48;
    const cur = tabs[tabIndex]?.posPx;
    const prev = tabIndex > 0 ? (tabs[tabIndex - 1]?.posPx ?? 0) : 0;
    if (cur && cur > prev) return Math.max(16, Math.round(cur - prev));
    return Math.max(24, Math.round(tabs[0]?.posPx ?? 48));
  }

  wordParagraphLineNumber(blockIndex: number, page: WordPageModel): number | null {
    const sec = this.word()?.sections?.[page.sectionIndex ?? 0];
    const cfg = sec?.lineNumbering;
    if (!cfg || cfg.countBy < 1) return null;
    let count = 0;
    if (cfg.restart === 'newPage') {
      for (const item of page.items) {
        if (item.block.kind !== 'paragraph') continue;
        count++;
        if (item.blockIndex === blockIndex) break;
      }
    } else {
      const blocks = this.word()?.blocks ?? [];
      for (let i = 0; i <= blockIndex && i < blocks.length; i++) {
        const blk = blocks[i];
        if (blk.kind !== 'paragraph') continue;
        if (cfg.restart === 'newSection' && (blk.sectionIndex ?? 0) !== (page.sectionIndex ?? 0)) continue;
        count++;
      }
    }
    return count > 0 && count % cfg.countBy === 0 ? count : null;
  }

  focusCommentAnchor(blockIndex: number): void {
    const thread = this.commentThreads().find((t) => t.root.paragraphIndex === blockIndex);
    if (!thread) {
      this.activeCommentThreadId.set(null);
      return;
    }
    this.activeCommentThreadId.set(thread.root.id);
    if (this.commentsOpen()) {
      setTimeout(() => {
        const card = this.hostRef.nativeElement.querySelector<HTMLElement>(`.op-comment-card[data-comment-id="${thread.root.id}"]`);
        card?.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
      }, 0);
    }
  }

  gotoNote(note: WordNote): void {
    if (note.refParagraph < 0) return;
    this.selectParagraph(note.refParagraph);
    const element = this.hostRef.nativeElement.querySelector(`[data-paragraph="${note.refParagraph}"]`) as HTMLElement | null;
    element?.scrollIntoView({ block: 'center', behavior: 'smooth' });
  }

  updateNoteNumbering(kind: NoteKind, format: string, restart?: string): void {
    const word = this.word();
    const notes = this.wordNotes();
    if (!word || !notes) return;
    this.pushWordHistory();
    const currentRestart = kind === 'footnote' ? notes.footnoteRestart : notes.endnoteRestart;
    setNoteNumbering(
      sectionAt(word, 0), notes, kind,
      format as NoteNumberFormat,
      (restart ?? currentRestart) as NoteRestart,
    );
    this.notesTick.update((value) => value + 1);
    this.dirty.set(true);
  }

  notesFor(paragraphIndex: number): WordNote[] {
    this.notesTick();
    const block = this.word()?.blocks[paragraphIndex];
    const inlineKeys = new Set<string>();
    if (block?.kind === 'paragraph') {
      for (const run of block.paragraph.runs) {
        if (run.noteRef) inlineKeys.add(`${run.noteRef.kind}:${run.noteRef.id}`);
      }
    }
    return [...(this.wordNotes()?.footnotes ?? []), ...(this.wordNotes()?.endnotes ?? [])]
      .filter((note) => note.refParagraph === paragraphIndex && !inlineKeys.has(`${note.kind}:${note.id}`));
  }

  toggleCitations(): void {
    if (this.citationsOpen()) {
      this.citationsOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('citations');
    const word = this.word();
    this.sources.set([...(word?.sources ?? [])]);
    this.citationsOpen.set(true);
  }

  addCitation(): void {
    const word = this.word();
    if (!word || !this.citationAuthor().trim() || !this.citationTitle().trim()) return;
    this.pushWordHistory();
    const sources = this.sources();
    addCitationSource(word, sources, {
      type: this.citationType(),
      author: this.citationAuthor(),
      title: this.citationTitle(),
      year: this.citationYear(),
      publisher: this.citationPublisher().trim() || undefined,
    });
    this.sources.set([...sources]);
    word.sources = sources;
    this.citationAuthor.set('');
    this.citationTitle.set('');
    this.citationYear.set('');
    this.citationPublisher.set('');
    this.dirty.set(true);
  }

  citeSource(source: CitationSource): void {
    const word = this.word();
    const index = this.selectedParagraph() ?? 0;
    if (!word) return;
    this.pushWordHistory();
    if (insertCitation(word, this.sources(), [source.tag], index)) {
      this.refreshWordDocument();
      this.dirty.set(true);
    }
  }

  removeSource(source: CitationSource): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const sources = this.sources();
    removeCitationSource(word, sources, source.tag);
    this.sources.set([...sources]);
    this.dirty.set(true);
  }

  insertBibliography(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    insertBibliography(word, this.sources());
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  sourcePreview(source: CitationSource): string {
    return apaBibliography(source);
  }

  toggleMailMerge(): void {
    if (this.mailMergeOpen()) {
      this.mailMergeOpen.set(false);
      return;
    }
    this.mailMergeOpen.set(true);
    this.mergeStep.set(1);
    this.citationsOpen.set(false);
    this.tocOpen.set(false);
    this.mergePanelMode.set('main');
    this.mergeMessage.set(null);
  }

  pickMergeData(): void {
    this.mergeFileInput?.nativeElement.click();
  }

  async loadMergeData(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    try {
      const buffer = await file.arrayBuffer();
      const lower = file.name.toLowerCase();
      const document = lower.endsWith('.csv') || lower.endsWith('.txt')
        ? parseCsv(buffer)
        : await parseXlsx(buffer);
      const sheet = document.sheets[0];
      const parsed = sheet ? parseMergeRows(this.sheetToMergeRows(sheet)) : { fields: [], recipients: [] };
      if (!parsed.fields.length) {
        this.mergeMessage.set('office.mailMerge.noData');
        return;
      }
      this.mailMerge.set({
        ...this.mailMerge(),
        sourceName: file.name,
        fields: parsed.fields,
        recipients: parsed.recipients,
        selected: parsed.recipients.map((_, index) => index),
        previewIndex: null,
        errors: [],
      });
      if (!parsed.fields.includes(this.mergeFieldDraft())) this.mergeFieldDraft.set(parsed.fields[0]);
      if (!this.mergeRuleField()) this.mergeRuleField.set(parsed.fields[0]);
      this.mergeMessage.set(null);
    } catch {
      this.mergeMessage.set('office.mailMerge.invalidData');
    } finally {
      input.value = '';
    }
  }

  private sheetToMergeRows(sheet: ExcelSheet): string[][] {
    const rows: string[][] = [];
    for (let row = 1; row <= sheet.maxRow; row++) {
      const cells: string[] = [];
      for (let col = 1; col <= sheet.maxCol; col++) {
        cells.push(sheet.cells.get(`${numberToColumn(col)}${row}`)?.value ?? '');
      }
      rows.push(cells);
    }
    return rows;
  }

  toggleMergeRecipient(index: number): void {
    const state = this.mailMerge();
    const selected = state.selected.includes(index)
      ? state.selected.filter((item) => item !== index)
      : [...state.selected, index].sort((left, right) => left - right);
    this.mailMerge.set({ ...state, selected, previewIndex: null });
  }

  setMergeRecipients(all: boolean): void {
    const state = this.mailMerge();
    this.mailMerge.set({
      ...state,
      selected: all ? state.recipients.map((_, index) => index) : [],
      previewIndex: null,
    });
  }

  toggleMergeHighlight(): void {
    this.mailMerge.update((state) => ({ ...state, highlight: !state.highlight }));
  }

  toggleMergePreview(): void {
    const state = this.mailMerge();
    if (!state.recipients.length) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.mailMerge.set({
      ...state,
      previewIndex: state.previewIndex === null ? (state.selected[0] ?? 0) : null,
    });
  }

  stepMergePreview(delta: number): void {
    const state = this.mailMerge();
    if (!state.recipients.length) return;
    const current = state.previewIndex ?? (delta > 0 ? -1 : 0);
    const next = current + delta;
    if (next < 0 || next >= state.recipients.length) return;
    this.mailMerge.set({ ...state, previewIndex: next });
  }

  mergeStepNext(): void {
    const next = Math.min(4, this.mergeStep() + 1) as 1 | 2 | 3 | 4;
    this.mergeStep.set(next);
  }

  mergeStepPrev(): void {
    const prev = Math.max(1, this.mergeStep() - 1) as 1 | 2 | 3 | 4;
    this.mergeStep.set(prev);
  }

  private mergeInsertIndex(): number {
    const blocks = this.word()?.blocks ?? [];
    const selected = this.selectedParagraph();
    if (selected !== null && blocks[selected]?.kind === 'paragraph') return selected;
    for (let index = blocks.length - 1; index >= 0; index--) {
      if (blocks[index].kind === 'paragraph') return index;
    }
    return 0;
  }

  private afterWordInsert(): void {
    this.recomputeWordCount();
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }

  insertMergeFieldNow(): void {
    const word = this.word();
    if (!word) return;
    const field = this.mergeFieldDraft() || this.mailMerge().fields[0];
    if (!field) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.pushWordHistory();
    if (!insertMergeField(word, this.mergeInsertIndex(), field)) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.afterWordInsert();
  }

  insertAddressBlockNow(): void {
    const word = this.word();
    if (!word) return;
    const state = this.mailMerge();
    const pick = (...candidates: string[]): string => {
      const needles = candidates.map((candidate) => candidate.toLowerCase());
      return state.fields.find((field) => needles.some((needle) => field.toLowerCase().includes(needle))) ?? '';
    };
    const next: MailMergeState = {
      ...state,
      addressBlock: {
        name: pick('name', 'họ tên', 'ho ten'),
        company: pick('company', 'công ty', 'cong ty'),
        address: pick('address', 'địa chỉ', 'dia chi'),
        city: pick('city', 'thành phố', 'thanh pho'),
        state: pick('state', 'tỉnh', 'tinh'),
        postal: pick('postal', 'zip', 'bưu chính', 'buu chinh'),
        country: pick('country', 'quốc gia', 'quoc gia'),
      },
    };
    this.pushWordHistory();
    if (!insertAddressBlock(word, this.mergeInsertIndex(), next)) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.mailMerge.set(next);
    this.afterWordInsert();
  }

  insertGreetingLineNow(): void {
    const word = this.word();
    if (!word) return;
    const state = this.mailMerge();
    this.pushWordHistory();
    if (!insertGreetingLine(word, this.mergeInsertIndex(), state)) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.afterWordInsert();
  }

  insertMergeRuleNow(): void {
    const word = this.word();
    if (!word) return;
    const rule = this.mergeRuleKind() === 'next'
      ? { kind: 'next' as const }
      : {
        kind: 'if' as const,
        field: this.mergeRuleField() || this.mailMerge().fields[0],
        operator: this.mergeRuleOperator(),
        value: this.mergeRuleValue(),
        trueText: this.mergeRuleTrue(),
        falseText: this.mergeRuleFalse(),
      };
    this.pushWordHistory();
    if (!insertMergeRule(word, this.mergeInsertIndex(), rule)) return;
    this.afterWordInsert();
    this.mergePanelMode.set('main');
  }

  insertLabelsNow(): void {
    const word = this.word();
    if (!word) return;
    const state = this.mailMerge();
    const field = this.mergeFieldDraft() || state.fields[0] || 'Name';
    this.pushWordHistory();
    if (!insertLabels(word, 3, 8, field)) return;
    this.afterWordInsert();
  }

  finishMergeNow(): void {
    const word = this.word();
    const state = this.mailMerge();
    if (!word || !state.recipients.length) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.pushWordHistory();
    const count = finishMerge(word, { ...state, previewIndex: null });
    if (!count) {
      this.mergeMessage.set('office.mailMerge.noData');
      return;
    }
    this.mailMerge.set({ ...state, previewIndex: null, errors: [] });
    this.afterWordInsert();
    this.mergeMessage.set('office.mailMerge.done');
  }

  checkMergeErrorsNow(): void {
    const word = this.word();
    if (!word) return;
    const errors = checkMergeErrors(word, this.mailMerge());
    this.mailMerge.set({ ...this.mailMerge(), errors });
    this.mergeMessage.set(errors.length ? null : 'office.mailMerge.noErrors');
  }

  setMergeTarget(target: MailMergeState['target']): void {
    this.mailMerge.update((state) => ({ ...state, target }));
  }

  wordRunText(run: WordRun): string {
    const state = this.mailMerge();
    if (run.mergeField) return mergeFieldValue(state, run.mergeField, state.previewIndex);
    if (run.mergeRule) return ruleResult(run.mergeRule, state, state.previewIndex);
    return run.text;
  }

  wordRunHighlighted(run: WordRun): boolean {
    return Boolean(run.mergeField && this.mailMerge().highlight);
  }

  nestedTablesFor(block: WordBlock, rowIndex: number, cellIndex: number): WordNestedTable[] {
    if (block.kind !== 'table') return [];
    return (block.nested ?? [])
      .filter((item) => item.row === rowIndex && item.cell === cellIndex)
      .sort((left, right) => left.afterParagraph - right.afterParagraph);
  }

  mergeRecipientLabel(record: Record<string, string>, index: number): string {
    const state = this.mailMerge();
    const values = state.fields.slice(0, 2).map((field) => record[field]).filter(Boolean);
    return values.length ? `${index + 1}. ${values.join(' — ')}` : `${index + 1}`;
  }

  toggleIndex(): void {
    if (this.indexOpen()) {
      this.indexOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('index');
    const selection = this.wordSelection();
    if (selection?.text.trim()) this.indexTerm.set(selection.text.trim());
    this.indexOpen.set(true);
  }

  markIndexEntryNow(): void {
    const word = this.word();
    if (!word) return;
    const paragraphIndex = this.wordSelection()?.paragraphIndex
      ?? this.selectedParagraph()
      ?? this.mergeInsertIndex();
    if (!this.indexTerm().trim()) return;
    this.pushWordHistory();
    if (!markIndexEntry(word, paragraphIndex, this.indexTerm())) return;
    this.indexTerm.set('');
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  insertIndexNow(): void {
    const word = this.word();
    if (!word) return;
    const entries = this.indexDisplay();
    if (!entries.length) return;
    this.pushWordHistory();
    insertIndex(word, entries);
    this.afterWordInsert();
  }

  updateIndexNow(): void {
    const word = this.word();
    if (!word) return;
    if (!hasGeneratedIndex(word)) {
      this.insertIndexNow();
      return;
    }
    const entries = this.indexDisplay();
    if (!entries.length) return;
    this.pushWordHistory();
    insertIndex(word, entries);
    this.afterWordInsert();
  }

  toggleChecklist(): void {
    const word = this.word();
    const index = this.selectedParagraph();
    const paragraph = this.selectedWordParagraph();
    if (!word || index === null || !paragraph) return;
    const text = paragraphPlainText(paragraph);
    const hasBox = text.startsWith('☑') || text.startsWith('☐');
    const nextPrefix = text.startsWith('☑') ? '☐' : text.startsWith('☐') ? '☑' : '☐ ';
    this.pushWordHistory();
    replaceParagraphRange(word, index, 0, hasBox ? 1 : 0, nextPrefix);
    this.afterWordTextChange();
  }

  hasChecklistPrefix(run: WordRun, index: number): boolean {
    if (index !== 0 || !run.text) return false;
    return run.text.startsWith('☐') || run.text.startsWith('☑');
  }

  toggleChecklistRun(run: WordRun, event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    if (this.wordLocked()) return;
    const ctx = this.findRunContext(run);
    const word = this.word();
    if (!word || !ctx) return;
    const text = paragraphPlainText(ctx.paragraph);
    const hasBox = text.startsWith('☑') || text.startsWith('☐');
    if (!hasBox) return;
    const nextBox = text.startsWith('☑') ? '☐' : '☑';
    this.pushWordHistory();
    replaceRangeInParagraph(word, ctx.paragraph, 0, 1, nextBox);
    this.afterWordTextChange();
  }

  private findRunContext(run: WordRun): { paragraph: WordParagraph; blockIndex: number } | null {
    const word = this.word();
    if (!word) return null;
    for (let i = 0; i < word.blocks.length; i++) {
      const b = word.blocks[i];
      if (b.kind === 'paragraph' && b.paragraph.runs.includes(run)) {
        return { paragraph: b.paragraph, blockIndex: i };
      }
      if (b.kind === 'table') {
        for (const row of b.rows) {
          for (const cell of row) {
            for (const p of cell) if (p.runs.includes(run)) return { paragraph: p, blockIndex: i };
          }
        }
        const walkNested = (items: WordNestedTable[] | undefined): WordParagraph | null => {
          for (const item of items ?? []) {
            for (const row of item.rows) for (const cell of row) for (const p of cell) if (p.runs.includes(run)) return p;
            const deep = walkNested(item.nested);
            if (deep) return deep;
          }
          return null;
        };
        const found = walkNested(b.nested);
        if (found) return { paragraph: found, blockIndex: i };
      }
    }
    return null;
  }

  toggleParagraphBordersNow(): void {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    this.pushWordHistory();
    if (!toggleParagraphBorders(word, index)) return;
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }

  applyParagraphBorders(mode: ParagraphBorderMode): void {
    this.flushPendingWordDomSync(false);
    const word = this.word();
    if (!word) return;
    const multi = this.wordMultiSelection();
    if (multi) {
      this.pushWordHistory();
      let changed = false;
      for (let i = multi.startParagraph; i <= multi.endParagraph; i++) {
        if (setParagraphBorders(word, i, mode)) changed = true;
      }
      if (!changed) return;
      this.afterWordFormatChange();
      this.restoreWordMultiDomSelection(multi);
      this.scheduleWordMeasure(150);
      return;
    }
    const prevSel = this.wordSelection();
    const index = this.selectedParagraph();
    if (index === null) return;
    this.pushWordHistory();
    if (!setParagraphBorders(word, index, mode)) return;
    this.wordRenderKey.update((value) => value + 1);
    if (prevSel) this.restoreWordDomSelection(prevSel);
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }

  toggleParagraphOptions(): void {
    const open = !this.paragraphOptionsOpen();
    if (open) this.closeRightWordPanels('paragraphOptions');
    this.paragraphOptionsOpen.set(open);
    this.scheduleRulerAlign();
  }

  toggleEmoji(): void {
    const open = !this.emojiOpen();
    if (open) this.closeRightWordPanels('emoji');
    this.emojiOpen.set(open);
    this.scheduleRulerAlign();
  }

  insertEmoji(char: string): void {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    const selection = this.wordSelection();
    const hasRange = selection?.paragraphIndex === index;
    const caret = this.wordCaretOffset();
    const block = word.blocks[index];
    const paragraph = block?.kind === 'paragraph' ? block.paragraph : null;
    if (!paragraph) return;
    this.pushWordHistory();
    if (hasRange && selection) {
      replaceParagraphRange(word, index, selection.start, selection.end, char);
    } else {
      const pos = caret?.paragraphIndex === index ? caret.offset : paragraphPlainText(paragraph).length;
      replaceParagraphRange(word, index, pos, pos, char);
    }
    this.recomputeWordCount();
    this.scheduleWordMeasure(150);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  markAllCommentsRead(): void {
    this.commentsRead.set(new Set(this.commentThreads().map((thread) => thread.root.id)));
  }

  isCommentRead(id: number): boolean {
    return this.commentsRead().has(id);
  }

  openViewHeaderFooter(): void {
    this.closeRightWordPanels('headerFooter');
    this.headerFooterOpen.set(true);
    this.loadHeaderFooter();
  }

  openViewNotes(kind: 'footnote' | 'endnote'): void {
    this.closeRightWordPanels('notes');
    this.noteKind.set(kind);
    this.wordNotes.set(this.word()?.notes ?? null);
    this.notesTick.update((value) => value + 1);
    this.notesPanelOpen.set(true);
  }

  toggleArrangePanel(panel: 'position' | 'wrap' | 'align' | 'rotate' | 'selection'): void {
    const next = this.arrangePanel() === panel ? null : panel;
    if (next) this.closeRightWordPanels('arrange');
    this.arrangePanel.set(next);
    this.scheduleRulerAlign();
  }

  wordPageFloats(page: WordPageModel): Array<{ key: string; run: WordRun; blockIndex: number }> {
    const result: Array<{ key: string; run: WordRun; blockIndex: number }> = [];
    for (const item of page.items) {
      if (item.block.kind === 'paragraph') {
        item.block.paragraph.runs.forEach((run, runIndex) => {
          if (run.float) result.push({ key: `${item.blockIndex}:${runIndex}`, run, blockIndex: item.blockIndex });
        });
      } else {
        item.block.rows.slice(item.rowStart ?? 0, item.rowEnd ?? item.block.rows.length)
          .forEach((row, rowIndex) => {
            row.forEach((cell, cellIndex) => {
              cell.forEach((paragraph, paragraphIndex) => {
                paragraph.runs.forEach((run, runIndex) => {
                  if (run.float) {
                    result.push({
                      key: `${item.blockIndex}:${rowIndex}:${cellIndex}:${paragraphIndex}:${runIndex}`,
                      run,
                      blockIndex: item.blockIndex,
                    });
                  }
                });
              });
            });
          });
      }
    }
    return result;
  }

  isWrapFloat(run: WordRun): boolean {
    const wrap = run.float?.wrap;
    return wrap === 'square' || wrap === 'tight' || wrap === 'through';
  }

  isBlockFloat(run: WordRun): boolean {
    return run.float?.wrap === 'topAndBottom';
  }

  wordPageOverlayFloats(page: WordPageModel): Array<{ key: string; run: WordRun; blockIndex: number }> {
    return this.wordPageFloats(page).filter((item) => !this.isWrapFloat(item.run) && !this.isBlockFloat(item.run));
  }

  wrapFloatsForBlock(page: WordPageModel, blockIndex: number): Array<{ key: string; run: WordRun; blockIndex: number }> {
    return this.wordPageFloats(page)
      .filter((item) => item.blockIndex === blockIndex && this.isWrapFloat(item.run));
  }

  wordPageWrapFloats(page: WordPageModel): Array<{ key: string; run: WordRun; blockIndex: number }> {
    return this.wordPageFloats(page)
      .filter((item) => this.isWrapFloat(item.run))
      .sort((left, right) => (left.run.float?.y ?? 0) - (right.run.float?.y ?? 0));
  }

  pageWrapTop(run: WordRun): number {
    return Math.max(0, Math.min(864 - this.floatHeight(run), run.float?.y ?? 0));
  }

  blockFloatsForBlock(page: WordPageModel, blockIndex: number): Array<{ key: string; run: WordRun; blockIndex: number }> {
    return this.wordPageFloats(page)
      .filter((item) => item.blockIndex === blockIndex && this.isBlockFloat(item.run));
  }

  itemFlowHeight(item: WordPageItem): number {
    if (item.block.kind === 'paragraph') return this.paragraphHeights.get(item.blockIndex) ?? 20;
    const start = item.rowStart ?? 0;
    const end = item.rowEnd ?? item.block.rows.length;
    const measured = this.tableRowHeights.get(item.blockIndex);
    if (measured?.length) return measured.slice(start, end).reduce((sum, height) => sum + height, 0);
    return Math.max(1, end - start) * 22;
  }

  wrapTopMargin(page: WordPageModel, current: WordPageItem, run: WordRun): number {
    const target = run.float?.y ?? 0;
    let flow = 0;
    for (const item of page.items) {
      if (item === current) break;
      flow += this.itemFlowHeight(item);
    }
    return Math.round(target - flow);
  }

  blockMarginLeft(run: WordRun): number {
    return Math.max(0, Math.min(624 - this.floatWidth(run), run.float?.x ?? 0));
  }

  private blockFloatPlan(page: WordPageModel): Array<{
    itemIndex: number;
    entry: { key: string; run: WordRun; blockIndex: number };
    margin: number;
  }> {
    const inlineRuns = new Set([...this.inlineFloatSplits().values()].map((entry) => entry.run));
    const floats = this.wordPageFloats(page)
      .filter((item) => this.isBlockFloat(item.run) && !inlineRuns.has(item.run));
    const items = page.items;
    const planned = floats.map((float) => {
      const target = float.run.float?.y ?? 0;
      let flow = 0;
      let insertion = items.length;
      for (let index = 0; index < items.length; index++) {
        const height = this.itemFlowHeight(items[index]);
        if (target < flow + height) {
          insertion = index;
          break;
        }
        flow += height;
      }
      return { float, target, insertion };
    }).sort((left, right) => left.insertion - right.insertion || left.target - right.target);

    const plan: Array<{ itemIndex: number; entry: { key: string; run: WordRun; blockIndex: number }; margin: number }> = [];
    let flow = 0;
    let cursor = 0;
    items.forEach((item, index) => {
      while (cursor < planned.length && planned[cursor].insertion <= index) {
        const entry = planned[cursor];
        const margin = Math.round(entry.target - flow);
        plan.push({ itemIndex: index, entry: entry.float, margin });
        flow += margin + this.floatHeight(entry.float.run);
        cursor++;
      }
      flow += this.itemFlowHeight(item);
    });
    while (cursor < planned.length) {
      const entry = planned[cursor];
      const margin = Math.round(entry.target - flow);
      plan.push({ itemIndex: items.length, entry: entry.float, margin });
      flow += margin + this.floatHeight(entry.float.run);
      cursor++;
    }
    return plan;
  }

  blockFloatsBefore(page: WordPageModel, itemIndex: number): Array<{ key: string; run: WordRun; margin: number }> {
    return this.blockFloatPlan(page)
      .filter((entry) => entry.itemIndex === itemIndex)
      .map((entry) => ({ key: entry.entry.key, run: entry.entry.run, margin: entry.margin }));
  }

  blockFloatsAfter(page: WordPageModel): Array<{ key: string; run: WordRun; margin: number }> {
    return this.blockFloatPlan(page)
      .filter((entry) => entry.itemIndex === page.items.length)
      .map((entry) => ({ key: entry.entry.key, run: entry.entry.run, margin: entry.margin }));
  }

  inlineSplitFor(blockIndex: number): { run: WordRun; runIndex: number; offset: number } | null {
    return this.inlineFloatSplits().get(blockIndex) ?? null;
  }

  splitRunsFor(block: WordBlock, blockIndex: number, part: 'before' | 'after'): WordRun[] {
    if (block.kind !== 'paragraph') return [];
    const split = this.inlineSplitFor(blockIndex);
    if (!split) return block.paragraph.runs;
    const { before, after } = this.splitRunsAt(block.paragraph.runs, split);
    return part === 'before' ? before : after;
  }

  private splitRunsAt(
    runs: WordRun[],
    split: { runIndex: number; offset: number },
  ): { before: WordRun[]; after: WordRun[] } {
    const index = Math.max(0, Math.min(split.runIndex, runs.length));
    const target = runs[index];
    if (!target) return { before: runs, after: [] };
    const before = runs.slice(0, index);
    const after = runs.slice(index + 1);
    if (split.offset <= 0) return { before, after: [target, ...after] };
    if (split.offset >= target.text.length) return { before: [...before, target], after };
    before.push({ ...target, text: target.text.slice(0, split.offset) });
    return { before, after: [{ ...target, text: target.text.slice(split.offset) }, ...after] };
  }

  private findRunSplitAt(element: Element, target: number): { runIndex: number; offset: number } | null {
    const nodes = [...element.querySelectorAll<HTMLElement>('[data-run-index]')]
      .filter((node) => !node.closest('.op-word-float-inline'));
    for (const node of nodes) {
      const runIndex = Number(node.getAttribute('data-run-index'));
      if (!Number.isFinite(runIndex)) continue;
      const rect = node.getBoundingClientRect();
      if (rect.height === 0) continue;
      if (rect.top >= target - 1) return { runIndex, offset: 0 };
      if (rect.bottom <= target - 1) continue;
      if (node.tagName === 'IMG' || node.classList.contains('op-word-textbox')) continue;
      const walker = document.createTreeWalker(node, NodeFilter.SHOW_TEXT);
      let offset = 0;
      let textNode = walker.nextNode();
      while (textNode) {
        const value = textNode.textContent ?? '';
        for (let index = 0; index < value.length; index++) {
          const range = document.createRange();
          range.setStart(textNode, index);
          range.setEnd(textNode, index + 1);
          const charRect = range.getBoundingClientRect();
          if (charRect.height > 0 && charRect.top >= target - 1) return { runIndex, offset: offset + index };
        }
        offset += value.length;
        textNode = walker.nextNode();
      }
    }
    return null;
  }

  private measureInlineFloatSplits(): void {
    if (this.inlineSplitPasses >= 3) return;
    const stage = this.hostRef.nativeElement.querySelector('.op-word-stage');
    const word = this.word();
    if (!stage || !word) return;
    const next = new Map<number, { run: WordRun; runIndex: number; offset: number }>();
    for (const page of this.wordPages()) {
      const pageElement = stage.querySelector<HTMLElement>(`.op-word-page[data-page="${page.index}"]`);
      if (!pageElement) continue;
      const flow: Array<{ item: WordPageItem; top: number; height: number }> = [];
      let cursor = 0;
      for (const item of page.items) {
        const height = this.itemFlowHeight(item);
        flow.push({ item, top: cursor, height });
        cursor += height;
      }
      for (const float of this.wordPageFloats(page)) {
        if (!this.isBlockFloat(float.run)) continue;
        if ([...next.values()].some((entry) => entry.run === float.run)) continue;
        const y = float.run.float?.y ?? 0;
        const slot = flow.find((entry) => entry.item.block.kind === 'paragraph'
          && y >= entry.top - 0.5 && y < entry.top + entry.height);
        if (!slot) continue;
        const blockIndex = slot.item.blockIndex;
        const block = word.blocks[blockIndex];
        if (!block || block.kind !== 'paragraph') continue;
        if (block.paragraph.runs.includes(float.run)) continue;
        const element = pageElement.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${blockIndex}"]`);
        if (!element) continue;
        const target = element.getBoundingClientRect().top + (y - slot.top);
        const split = this.findRunSplitAt(element, target);
        if (!split) continue;
        next.set(blockIndex, { run: float.run, runIndex: split.runIndex, offset: split.offset });
      }
    }
    const current = this.inlineFloatSplits();
    const same = next.size === current.size
      && [...next].every(([key, value]) => {
        const previous = current.get(key);
        return previous?.run === value.run
          && previous.runIndex === value.runIndex
          && previous.offset === value.offset;
      });
    if (same) return;
    this.inlineSplitPasses += 1;
    this.inlineFloatSplits.set(next);
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
  }

  wrapSide(run: WordRun): 'left' | 'right' {
    const x = run.float?.x ?? 0;
    return x + this.floatWidth(run) / 2 < 312 ? 'left' : 'right';
  }

  wrapMarginLeft(run: WordRun): number {
    return this.wrapSide(run) === 'left' ? Math.max(0, Math.min(312, run.float?.x ?? 0)) : 0;
  }

  wrapMarginRight(run: WordRun): number {
    return this.wrapSide(run) === 'right'
      ? Math.max(0, 624 - ((run.float?.x ?? 0) + this.floatWidth(run)))
      : 0;
  }

  wrapShapeOutside(run: WordRun): string | null {
    if (run.float?.wrap === 'square') return 'inset(0)';
    if (run.float?.wrap === 'tight' || run.float?.wrap === 'through') {
      if (run.textBox?.shape === 'ellipse') return 'circle(50%)';
      if (run.textBox?.shape === 'roundRect') return 'inset(0 round 12px)';
      return 'inset(0)';
    }
    return null;
  }

  nestedTablesIn(
    nested: WordNestedTable[] | undefined,
    rowIndex: number,
    cellIndex: number,
  ): WordNestedTable[] {
    return (nested ?? [])
      .filter((item) => item.row === rowIndex && item.cell === cellIndex)
      .sort((left, right) => left.afterParagraph - right.afterParagraph);
  }

  /**
   * Word stores a nested table between the cell paragraphs it followed
   * (`afterParagraph`), not at the end of the cell. Rendering it after every
   * paragraph moves signatures/tables to the wrong place and changes the row
   * height, so the template walks the cell in document order.
   */
  nestedTablesBeforeParagraph(
    nested: WordNestedTable[] | undefined,
    rowIndex: number,
    cellIndex: number,
    paragraph: WordParagraph | undefined,
  ): WordNestedTable[] {
    if (paragraph?.sourceIndex !== undefined && paragraph.sourceIndex > 0) return [];
    return this.nestedTablesIn(nested, rowIndex, cellIndex)
      .filter((item) => item.afterParagraph === 0);
  }

  nestedTablesAfterParagraph(
    nested: WordNestedTable[] | undefined,
    rowIndex: number,
    cellIndex: number,
    paragraph: WordParagraph,
    paragraphIndex: number,
  ): WordNestedTable[] {
    const source = paragraph.sourceIndex ?? paragraphIndex;
    return this.nestedTablesIn(nested, rowIndex, cellIndex)
      .filter((item) => item.afterParagraph === source + 1);
  }

  nestedTablesAfterCell(
    nested: WordNestedTable[] | undefined,
    rowIndex: number,
    cellIndex: number,
    cell: WordParagraph[],
  ): WordNestedTable[] {
    if (cell.some((paragraph) => paragraph.sourceIndex !== undefined)) return [];
    return this.nestedTablesIn(nested, rowIndex, cellIndex)
      .filter((item) => item.afterParagraph > cell.length);
  }

  nestedTableContext(
    blockIndex: number | null,
    parentPath: string | null | undefined,
    list: WordNestedTable[] | undefined,
    item: WordNestedTable,
    depth: number,
  ): Record<string, unknown> {
    return {
      rows: item.rows,
      nested: item.nested,
      depth: depth + 1,
      rowOffset: 0,
      blockIndex: null,
      nestedPath: this.nestedTablePath(blockIndex, parentPath, list, item),
      grid: item.grid,
      rowHeights: item.rowHeights,
      cellStyles: item.cellStyles,
      cellSpans: item.cellSpans,
      splitRow: false,
      tableWidthPx: item.tableWidthPx,
      colWidthsPx: item.colWidthsPx,
      borderless: item.borderless,
      tableBorders: item.tableBorders,
    };
  }

  nestedTablePath(
    blockIndex: number | null,
    parentPath: string | null | undefined,
    list: WordNestedTable[] | undefined,
    item: WordNestedTable,
  ): string {
    const idx = list ? list.indexOf(item) : -1;
    if (idx < 0) return '';
    if (parentPath) return `${parentPath}/${idx}`;
    return blockIndex !== null ? `${blockIndex}:${idx}` : '';
  }

  private resolveNestedTable(word: WordDocument, path: string): WordNestedTable | null {
    const colon = path.indexOf(':');
    if (colon <= 0) return null;
    const blockIdx = Number(path.slice(0, colon));
    const block = Number.isFinite(blockIdx) ? word.blocks[blockIdx] : undefined;
    if (block?.kind !== 'table') return null;
    const parts = path.slice(colon + 1).split('/').map((p) => Number(p));
    let currentList = block.nested ?? [];
    let current: WordNestedTable | undefined;
    for (const idx of parts) {
      if (!Number.isFinite(idx) || idx < 0 || idx >= currentList.length) return null;
      current = currentList[idx];
      currentList = current.nested ?? [];
    }
    return current ?? null;
  }

  isWordFloatSelected(run: WordRun): boolean {
    return this.selectedWordFloats().includes(run);
  }

  selectWordFloat(event: Event, run: WordRun): void {
    event.stopPropagation();
    const mouse = event as MouseEvent;
    const multi = mouse.ctrlKey || mouse.metaKey || mouse.shiftKey;
    const current = this.selectedWordFloats();
    this.selectedWordFloats.set(multi
      ? (current.includes(run) ? current.filter((item) => item !== run) : [...current, run])
      : [run]);
    this.selectedWordInline.set(null);
    if (run.float) {
      this.floatX.set(run.float.x);
      this.floatY.set(run.float.y);
    }
  }

  /** Selects an inline picture or shape so the contextual Picture/Shape tab can open. */
  selectWordObject(event: Event, run: WordRun): void {
    event.stopPropagation();
    this.selectedWordInline.set(run);
    this.selectedWordFloats.set([]);
  }

  /** Markup view renders pictures through innerHTML, so resolve the click back to its run. */
  onWordStageClick(event: MouseEvent): void {
    const image = (event.target as HTMLElement | null)?.closest<HTMLImageElement>('img.op-word-image');
    if (!image) return;
    const src = image.getAttribute('src');
    const word = this.word();
    if (!src || !word) return;
    for (const block of word.blocks) {
      if (block.kind !== 'paragraph') continue;
      const run = block.paragraph.runs.find((item) => item.imagePath && this.wordImageUrl(item.imagePath) === src);
      if (run) {
        this.selectedWordInline.set(run);
        this.selectedWordFloats.set([]);
        return;
      }
    }
  }

  clearWordObjectSelection(): void {
    const had = Boolean(this.selectedWordInline()) || this.selectedWordFloats().length > 0;
    this.selectedWordInline.set(null);
    this.selectedWordFloats.set([]);
    if (had && (this.activeTab() === 'picture' || this.activeTab() === 'shape')) this.setTab('home');
  }

  openAltText(): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.closeRightWordPanels('altText');
    this.altTextDraft.set(run.alt ?? '');
    this.altTextOpen.set(true);
  }

  applyAltText(): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.pushWordHistory();
    setRunAlt(run, this.altTextDraft());
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
    this.altTextOpen.set(false);
  }

  openObjectSize(): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.closeRightWordPanels('objectSize');
    this.objectWidthDraft.set(Math.round(run.textBox?.width ?? run.imageWidth ?? 0));
    this.objectHeightDraft.set(Math.round(run.textBox?.height ?? run.imageHeight ?? 0));
    this.objectSizeOpen.set(true);
  }

  applyObjectSize(): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.pushWordHistory();
    resizeRunObject(run, this.objectWidthDraft(), this.objectHeightDraft());
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
    this.objectSizeOpen.set(false);
  }

  applyWordPictureStyle(style: PictureStyleId | null): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.pushWordHistory();
    if (!setPictureStyle(run, style)) return;
    this.afterWordFormatChange();
  }

  applyWordPictureBorder(hex: string | null): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.pushWordHistory();
    if (!setPictureBorder(run, hex)) return;
    this.afterWordFormatChange();
  }

  currentWordPictureBorder(): string {
    return this.selectedWordObject()?.pictureBorder?.color ?? '#000000';
  }

  /** Rounded/oval geometry for the rendered picture, from the gallery preset. */
  pictureRadius(run: WordRun): string | null {
    const preset = PICTURE_STYLE_CATALOG.find((item) => item.id === run.pictureStyle);
    if (preset?.geom === 'ellipse') return '50%';
    if (preset?.geom === 'roundRect') return '8px';
    return null;
  }

  /** Word's own Picture Styles artwork (Microsoft SVG), rendered inline so currentColor follows the theme. */
  private readonly swatchCache = new Map<string, SafeHtml | null>();
  pictureSwatch(id: string): SafeHtml | null {
    if (this.swatchCache.has(id)) return this.swatchCache.get(id) ?? null;
    const svg = WORD_MS_PICTURE_SWATCH[id];
    // Word stretches the square viewBox into its 32x20 art box instead of letterboxing it.
    const html = svg ? this.sanitizer.bypassSecurityTrustHtml(svg.replace('<svg ', '<svg preserveAspectRatio="none" ')) : null;
    this.swatchCache.set(id, html);
    return html;
  }

  /** Word's Format Picture crop fields (Top/Bottom/Left/Right) are pixels. */
  private wordPictureCropPx(): { width: number; height: number } {
    const run = this.selectedWordObject();
    return { width: run?.imageWidth ?? 1, height: run?.imageHeight ?? 1 };
  }

  /** Opens the crop panel seeded from the image's a:srcRect, in pixels like Word. */
  openPictureCrop(): void {
    const run = this.selectedWordObject();
    const { width, height } = this.wordPictureCropPx();
    const px = cropToPixels(width, height, run?.pictureCrop ?? null);
    this.pictureCropLeft.set(px.left);
    this.pictureCropTop.set(px.top);
    this.pictureCropRight.set(px.right);
    this.pictureCropBottom.set(px.bottom);
  }

  /** Crop caret menu → "Crop Options..." opens Word's docked Format Picture pane. */
  openPictureCropPanel(): void {
    const run = this.selectedWordObject();
    this.openPictureCrop();
    this.formatPictureTransparency.set(run?.transparency ?? 0);
    this.formatPictureRotation.set(run?.rotate ?? 0);
    this.altTextDraft.set(run?.alt ?? '');
    this.activePopover.set(null);
    this.closeRightWordPanels('formatPicture');
    this.formatPictureOpen.set(true);
  }

  /** Word's Format Picture pane applies Transparency, Crop, Rotation and Alt Text together. */
  applyFormatPicture(): void {
    const run = this.selectedWordObject();
    if (!run) return;
    this.pushWordHistory();
    let changed = false;
    const { width, height } = this.wordPictureCropPx();
    const crop = cropFromPixels(width, height, {
      top: this.pictureCropTop(),
      bottom: this.pictureCropBottom(),
      left: this.pictureCropLeft(),
      right: this.pictureCropRight(),
    });
    if (setPictureCrop(run, crop)) changed = true;
    if (setPictureTransparency(run, this.formatPictureTransparency())) changed = true;
    if (setPictureRotation(run, this.formatPictureRotation())) changed = true;
    setRunAlt(run, this.altTextDraft());
    if (changed) this.afterWordFormatChange();
  }

  /** Word's crop/rotation boxes are free text ("12 px", "45°"); apply live on commit. */
  setPictureMetric(kind: 'top' | 'bottom' | 'left' | 'right' | 'degree', raw: string): void {
    const value = Math.max(0, Math.min(kind === 'degree' ? 359 : 9999, parseInt(raw, 10) || 0));
    if (kind === 'degree') this.formatPictureRotation.set(value);
    else if (kind === 'top') this.pictureCropTop.set(value);
    else if (kind === 'bottom') this.pictureCropBottom.set(value);
    else if (kind === 'left') this.pictureCropLeft.set(value);
    else this.pictureCropRight.set(value);
    this.applyFormatPicture();
  }

  /** Word's 58x22 boxes carry up/down spinners that step the value by one. */
  stepPictureMetric(kind: 'top' | 'bottom' | 'left' | 'right' | 'degree', delta: number): void {
    const current = kind === 'degree' ? this.formatPictureRotation()
      : kind === 'top' ? this.pictureCropTop()
      : kind === 'bottom' ? this.pictureCropBottom()
      : kind === 'left' ? this.pictureCropLeft()
      : this.pictureCropRight();
    this.setPictureMetric(kind, String(Math.max(0, current + delta)));
  }

  applyPictureCrop(): void {
    const run = this.selectedWordObject();
    if (!run) return;
    const { width, height } = this.wordPictureCropPx();
    const crop = cropFromPixels(width, height, {
      top: this.pictureCropTop(),
      bottom: this.pictureCropBottom(),
      left: this.pictureCropLeft(),
      right: this.pictureCropRight(),
    });
    this.pushWordHistory();
    if (!setPictureCrop(run, crop)) return;
    this.afterWordFormatChange();
  }

  resetPictureCrop(): void {
    this.pictureCropLeft.set(0);
    this.pictureCropTop.set(0);
    this.pictureCropRight.set(0);
    this.pictureCropBottom.set(0);
    this.applyPictureCrop();
  }

  /** Word's Crop button turns the picture into a crop frame; dragging an edge writes a:srcRect. */
  togglePictureCropMode(): void {
    const run = this.selectedWordObject();
    if (!run?.imagePath) return;
    this.pictureCropMode.update((on) => !on);
    if (this.pictureCropMode()) {
      const { width, height } = this.wordPictureCropPx();
      const px = cropToPixels(width, height, run.pictureCrop ?? null);
      this.pictureCropLeft.set(px.left);
      this.pictureCropTop.set(px.top);
      this.pictureCropRight.set(px.right);
      this.pictureCropBottom.set(px.bottom);
    } else {
      this.pictureCropDraft.set(null);
    }
  }

  startPictureCropDrag(event: PointerEvent, run: WordRun, handle: PictureCropHandle): void {
    event.preventDefault();
    event.stopPropagation();
    const frame = (event.currentTarget as HTMLElement).closest<HTMLElement>('.op-word-image-frame, .op-word-float, .op-word-float-wrap, .op-word-float-block');
    const rect = frame?.getBoundingClientRect();
    if (!rect?.width || !rect.height) return;
    this.pushWordHistory();
    this.pictureCropDrag = {
      run, handle,
      startX: event.clientX, startY: event.clientY,
      width: rect.width, height: rect.height,
      crop: run.pictureCrop ?? { left: 0, top: 0, right: 0, bottom: 0 },
    };
    this.pictureCropDraft.set(this.pictureCropDrag.crop);
    try { (event.currentTarget as HTMLElement).setPointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
  }

  movePictureCropDrag(event: PointerEvent): void {
    const drag = this.pictureCropDrag;
    if (!drag) return;
    const dxPct = ((event.clientX - drag.startX) / drag.width) * 100;
    const dyPct = ((event.clientY - drag.startY) / drag.height) * 100;
    this.pictureCropDraft.set(cropFromDrag(drag.crop, drag.handle, dxPct, dyPct));
  }

  /** Commits the dragged a:srcRect once, so undo gets one history entry per drag. */
  endPictureCropDrag(): void {
    const drag = this.pictureCropDrag;
    const crop = this.pictureCropDraft();
    this.pictureCropDrag = null;
    this.pictureCropDraft.set(null);
    if (!drag || !crop) return;
    if (!setPictureCrop(drag.run, crop)) return;
    const { width, height } = {
      width: drag.run.imageWidth ?? 1,
      height: drag.run.imageHeight ?? 1,
    };
    const px = cropToPixels(width, height, crop);
    this.pictureCropLeft.set(px.left);
    this.pictureCropTop.set(px.top);
    this.pictureCropRight.set(px.right);
    this.pictureCropBottom.set(px.bottom);
    this.afterWordFormatChange();
  }

  async resetWordObjectSize(): Promise<void> {
    const run = this.selectedWordObject();
    if (!run) return;
    if (run.textBox) {
      this.objectWidthDraft.set(220);
      this.objectHeightDraft.set(120);
      this.applyObjectSize();
      return;
    }
    const url = run.imagePath ? this.wordImageUrl(run.imagePath) : null;
    if (!url) return;
    const natural = await new Promise<{ width: number; height: number } | null>((resolve) => {
      const image = new Image();
      image.onload = () => resolve({ width: image.naturalWidth, height: image.naturalHeight });
      image.onerror = () => resolve(null);
      image.src = url;
    });
    if (!natural || !natural.width || !natural.height) return;
    const scale = Math.min(1, 624 / natural.width);
    this.objectWidthDraft.set(Math.max(8, Math.round(natural.width * scale)));
    this.objectHeightDraft.set(Math.max(8, Math.round(natural.height * scale)));
    this.applyObjectSize();
  }

  deleteWordObject(): void {
    const word = this.word();
    const run = this.selectedWordObject();
    if (!word || !run) return;
    this.pushWordHistory();
    if (!this.removeWordRunFromBlock(run)) return;
    this.clearWordObjectSelection();
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  private removeWordRunFromBlock(run: WordRun): boolean {
    const word = this.word();
    if (!word) return false;
    const removeRunXml = (): void => {
      if (run.xmlNode && word.xmlRoot) {
        const parent = this.findXmlParent(word.xmlRoot, run.xmlNode);
        if (parent) parent.children = parent.children.filter((c) => c !== run.xmlNode);
      }
    };
    const removeFromParagraphs = (paragraphs: WordParagraph[]): boolean => {
      for (const paragraph of paragraphs) {
        const index = paragraph.runs.indexOf(run);
        if (index >= 0) {
          paragraph.runs.splice(index, 1);
          removeRunXml();
          return true;
        }
      }
      return false;
    };
    const removeFromRows = (rows: WordParagraph[][][]): boolean => {
      for (const row of rows) for (const cell of row) if (removeFromParagraphs(cell)) return true;
      return false;
    };
    const removeFromNested = (tables: WordNestedTable[] | undefined): boolean => {
      for (const table of tables ?? []) {
        if (removeFromRows(table.rows)) return true;
        if (removeFromNested(table.nested)) return true;
      }
      return false;
    };
    for (const block of word.blocks) {
      if (block.kind === 'paragraph') {
        if (removeFromParagraphs([block.paragraph])) return true;
      } else if (removeFromRows(block.rows) || removeFromNested(block.nested)) {
        return true;
      }
    }
    return false;
  }

  openShapeFill(): void {
    const run = this.selectedWordObject();
    if (!run?.textBox) return;
    this.closeRightWordPanels('shapeFill');
    this.shapeFillDraft.set(run.textBox.fill ?? '#EAF1FB');
    this.shapeFillOpen.set(true);
  }

  applyShapeFill(color: string): void {
    const run = this.selectedWordObject();
    if (!run?.textBox) return;
    this.pushWordHistory();
    setShapeColor(run, 'fill', color);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  openShapeOutline(): void {
    const run = this.selectedWordObject();
    if (!run?.textBox) return;
    this.closeRightWordPanels('shapeOutline');
    this.shapeOutlineDraft.set(run.textBox.outline ?? '#8EAADB');
    this.shapeOutlineOpen.set(true);
  }

  applyShapeOutline(color: string): void {
    const run = this.selectedWordObject();
    if (!run?.textBox) return;
    this.pushWordHistory();
    setShapeColor(run, 'outline', color);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  private applyToFloats(mutate: (run: WordRun) => void): void {
    if (!this.ensureSelectedFloat()) return;
    const selected = this.selectedWordFloats();
    for (const run of selected) mutate(run);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  /** Inline pictures become floating anchors the first time Wrap/Position is used, like Word. */
  private ensureSelectedFloat(): boolean {
    if (this.selectedWordFloats().length) return true;
    const inline = this.selectedWordInline();
    if (!inline || !ensureFloating(inline)) return false;
    this.selectedWordFloats.set([inline]);
    this.selectedWordInline.set(null);
    return true;
  }

  applyFloatPosition(x: number, y: number): void {
    if (!this.ensureSelectedFloat()) return;
    const run = this.selectedWordFloats()[0];
    if (!run) return;
    const deltaX = x - (run.float?.x ?? 0);
    const deltaY = y - (run.float?.y ?? 0);
    this.applyToFloats((item) => {
      setFloatPosition(item, (item.float?.x ?? 0) + deltaX, (item.float?.y ?? 0) + deltaY);
    });
    this.floatX.set(x);
    this.floatY.set(y);
  }

  applyFloatAlign(horizontal: 'left' | 'center' | 'right', vertical: 'top' | 'middle' | 'bottom'): void {
    if (!this.ensureSelectedFloat()) return;
    const run = this.selectedWordFloats()[0];
    if (!run) return;
    this.pushWordHistory();
    const width = this.floatWidth(run);
    const height = this.floatHeight(run);
    const x = horizontal === 'left' ? 0 : horizontal === 'center' ? Math.round((624 - width) / 2) : 624 - width;
    const y = vertical === 'top' ? 0 : vertical === 'middle' ? Math.round((864 - height) / 2) : 864 - height;
    this.applyFloatPosition(x, y);
  }

  applyFloatWrap(wrap: 'square' | 'tight' | 'through' | 'none' | 'topAndBottom' | 'behind' | 'front'): void {
    if (!this.ensureSelectedFloat()) return;
    this.pushWordHistory();
    this.applyToFloats((run) => { setFloatWrap(run, wrap); });
  }

  applyFloatRotate(degrees: number): void {
    if (!this.ensureSelectedFloat()) return;
    this.pushWordHistory();
    this.applyToFloats((run) => { setFloatRotation(run, degrees); });
  }

  bringFloatForward(): void {
    const word = this.word();
    if (!word || !this.ensureSelectedFloat()) return;
    const z = Math.max(...runFloats(word).map((item) => item.run.float?.z ?? 0)) + 1;
    this.applyToFloats((run) => { setFloatZ(run, z); });
  }

  sendFloatBackward(): void {
    const word = this.word();
    if (!word || !this.ensureSelectedFloat()) return;
    const z = Math.min(...runFloats(word).map((item) => item.run.float?.z ?? 0)) - 1;
    this.applyToFloats((run) => { setFloatZ(run, z); });
  }

  toggleFloatVisibility(run: WordRun): void {
    setFloatHidden(run, !run.float?.hidden);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  groupSelectedFloats(): void {
    const word = this.word();
    const selected = this.selectedWordFloats().filter((run) => run.float && !run.group);
    if (!word || selected.length < 2) return;
    const groupRun = groupFloatingRuns(word, selected);
    if (!groupRun) return;
    this.selectedWordFloats.set([groupRun]);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  ungroupSelectedFloats(): void {
    const word = this.word();
    if (!word) return;
    const groups = this.selectedWordFloats().filter((run) => run.group);
    if (!groups.length) return;
    const children = groups.flatMap((run) => ungroupFloatingRun(word, run));
    if (!children.length) return;
    this.selectedWordFloats.set(children);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  floatWidth(run: WordRun): number {
    return run.group?.width ?? run.textBox?.width ?? run.imageWidth ?? 160;
  }

  floatHeight(run: WordRun): number {
    return run.group?.height ?? run.textBox?.height ?? run.imageHeight ?? 80;
  }

  floatZ(run: WordRun): number {
    const wrap = run.float?.wrap;
    if (wrap === 'behind') return 0;
    if (wrap === 'front' || wrap === 'none') return 3;
    return 1;
  }

  wordFloatList(): Array<{ run: WordRun; page: number }> {
    const word = this.word();
    if (!word) return [];
    const pages = this.wordPages();
    return runFloats(word).map(({ run, paragraphIndex }) => ({
      run,
      page: Math.max(1, pageOfBlock(pages, paragraphIndex) + 1),
    }));
  }

  arrangeTitleKey(): string {
    switch (this.arrangePanel()) {
      case 'position': return 'office.arrange.position';
      case 'wrap': return 'office.arrange.wrap';
      case 'align': return 'office.arrange.align';
      case 'rotate': return 'office.arrange.rotate';
      case 'selection': return 'office.arrange.selection';
      default: return 'office.arrange.title';
    }
  }

  wordFloatLabel(run: WordRun): string {
    if (run.group) return '';
    if (run.textBox) return run.textBox.text.trim().slice(0, 30);
    if (run.imagePath) return (run.alt ?? '').trim().slice(0, 30);
    return '';
  }

  wordFloatKindKey(run: WordRun): string {
    if (run.group) return 'office.arrange.group';
    if (run.textBox) return 'office.arrange.shape';
    if (run.imagePath) return 'office.arrange.image';
    return 'office.arrange.object';
  }

  hasNestedTables(): boolean {
    const root = this.word()?.xmlRoot;
    if (!root) return false;
    let nested = false;
    const walk = (node: XmlNode, insideTable: boolean): void => {
      for (const child of node.children) {
        if (nested) return;
        if (child.name === 'w:tbl' && insideTable) {
          nested = true;
          return;
        }
        walk(child, insideTable || child.name === 'w:tbl');
      }
    };
    walk(root, false);
    return nested;
  }

  toggleToc(): void {
    if (this.tocOpen()) {
      this.tocOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('toc');
    const word = this.word();
    this.bookmarks.set(word ? parseBookmarks(word) : []);
    this.tocList.set(word ? tocEntries(word) : []);
    this.tocOpen.set(true);
  }

  addNewBookmark(): void {
    const word = this.word();
    const index = this.selectedParagraph();
    const name = this.bookmarkName().trim();
    if (!word || index === null || !name) return;
    const bookmark = addBookmark(word, name, index);
    if (!bookmark) return;
    this.bookmarks.set(parseBookmarks(word));
    this.bookmarkName.set('');
    this.dirty.set(true);
  }

  removeBookmarkItem(bookmark: WordBookmark): void {
    const word = this.word();
    if (!word) return;
    removeBookmark(word, bookmark.name);
    this.bookmarks.set(parseBookmarks(word));
    this.dirty.set(true);
  }

  insertReference(bookmark: WordBookmark): void {
    const word = this.word();
    const index = this.selectedParagraph() ?? 0;
    if (!word) return;
    if (insertCrossReference(word, bookmark, index)) {
      this.refreshWordDocument();
      this.dirty.set(true);
    }
  }

  buildToc(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const pages = this.wordPages();
    const pageMap = new Map<number, number>();
    for (const entry of tocEntries(word)) {
      pageMap.set(entry.paragraphIndex, Math.max(1, pageOfBlock(pages, entry.paragraphIndex) + 1));
    }
    removeToc(word);
    insertToc(word, 'Mục lục', pageMap, this.selectedParagraph() ?? undefined);
    this.tocList.set(tocEntries(word));
    this.refreshWordDocument();
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }

  /** Word's Remove Table of Contents: drop the field, keep the rest of the document. */
  removeWordToc(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const removed = removeToc(word);
    if (!removed) return;
    this.tocList.set(tocEntries(word));
    this.refreshWordDocument();
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure(150);
    this.dirty.set(true);
  }
  toggleEquation(): void {
    if (this.equationOpen()) {
      this.equationOpen.set(false);
      return;
    }
    const word = this.word();
    this.equations.set(word?.equations ?? []);
    this.equationOpen.set(true);
    this.citationsOpen.set(false);
    this.tocOpen.set(false);
  }

  insertEquationItem(): void {
    const word = this.word();
    const index = this.selectedParagraph() ?? 0;
    if (!word) return;
    const input: EquationInput = { kind: this.equationKind() };
    if (input.kind === 'fraction') {
      input.numerator = this.equationNumerator();
      input.denominator = this.equationDenominator();
    } else if (input.kind === 'sqrt' || input.kind === 'linear' || input.kind === 'matrix') {
      input.text = this.equationText();
    } else if (input.kind === 'sum' || input.kind === 'integral') {
      input.subscript = this.equationSubscript();
      input.exponent = this.equationExponent();
      input.text = this.equationText();
    } else if (input.kind === 'superscript') {
      input.base = this.equationBase();
      input.exponent = this.equationExponent();
    } else {
      input.base = this.equationBase();
      input.subscript = this.equationSubscript();
    }
    this.pushWordHistory();
    const targetEq = this.editingEquation();
    if (targetEq) {
      if (!updateEquation(word, targetEq.node, input)) return;
      this.editingEquation.set(null);
    } else {
      if (!insertEquation(word, input, index)) return;
    }
    word.equations = parseEquations(word);
    this.equations.set(word.equations);
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  editEquationItem(equation: WordEquation): void {
    this.editingEquation.set(equation);
    this.equationKind.set(equation.kind);
    if (equation.kind === 'linear' || equation.kind === 'sqrt' || equation.kind === 'matrix') {
      this.equationText.set(equation.label);
    }
  }

  cancelEquationEdit(): void {
    this.editingEquation.set(null);
  }

  appendEquationSymbol(symbol: string): void {
    if (this.equationKind() === 'fraction') {
      this.equationNumerator.update((v) => `${v}${symbol}`);
    } else if (this.equationKind() === 'superscript' || this.equationKind() === 'subscript') {
      this.equationBase.update((v) => `${v}${symbol}`);
    } else {
      this.equationText.update((v) => `${v}${symbol}`);
    }
  }

  removeEquationItem(equation: WordEquation): void {
    const word = this.word();
    if (!word) return;
    if (this.editingEquation()?.node === equation.node) this.editingEquation.set(null);
    this.pushWordHistory();
    deleteEquation(word, equation.node);
    word.equations = parseEquations(word);
    this.equations.set(word.equations);
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  equationsFor(paragraphIndex: number): WordEquation[] {
    const block = this.word()?.blocks[paragraphIndex];
    const inlineNodes = block?.kind === 'paragraph'
      ? new Set(block.paragraph.runs.filter((run) => run.equation && run.xmlNode).map((run) => run.xmlNode!))
      : new Set<XmlNode>();
    return this.equations().filter(
      (equation) => equation.paragraphIndex === paragraphIndex && !inlineNodes.has(equation.node),
    );
  }

  equationListLabel(equation: WordEquation): string {
    return equationLabel(equation.node);
  }

  toggleInk(): void {
    if (this.inkOpen()) {
      this.inkOpen.set(false);
      this.inkPreview.set(null);
      return;
    }
    const word = this.word();
    this.inkStrokes.set([...(word?.inkStrokes ?? [])]);
    this.inkOpen.set(true);
    this.equationOpen.set(false);
    this.citationsOpen.set(false);
    this.tocOpen.set(false);
  }

  onInkPointerDown(event: PointerEvent, page = 0): void {
    if (!this.acceptsInkPointer(event)) return;
    const point = this.inkPoint(event);
    if (!point) return;
    this.inkPage.set(page);
    this.selectedInkIds.set([]);
    if (this.inkTool() === 'eraser') {
      this.inkErasing = true;
      try { (event.currentTarget as Element).setPointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
      this.eraseInkAt(point, page, event);
      return;
    }
    if (this.inkTool() === 'lasso') {
      this.inkLassoStart = point;
      this.inkLassoCurrent = point;
      try { (event.currentTarget as Element).setPointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
      this.scheduleInkDraw();
      return;
    }
    this.inkPoints = [point];
    this.inkPreview.set({
      id: 'preview', color: this.inkColor(), width: this.inkWidth(), style: this.inkStyle(),
      lineStyle: this.inkLineStyle(), points: [point], page,
    });
    try { (event.currentTarget as Element).setPointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
  }

  onInkPointerMove(event: PointerEvent): void {
    if (this.inkErasing) {
      const point = this.inkPoint(event);
      if (point) this.eraseInkAt(point, this.inkPage(), event);
      return;
    }
    if (this.inkLassoStart) {
      const point = this.inkPoint(event);
      if (point) {
        this.inkLassoCurrent = point;
        this.scheduleInkDraw();
      }
      return;
    }
    if (!this.inkPoints.length) return;
    const point = this.inkPoint(event);
    if (!point) return;
    this.inkPoints = [...this.inkPoints, point];
    this.inkPreview.set({
      id: 'preview', color: this.inkColor(), width: this.inkWidth(), style: this.inkStyle(),
      lineStyle: this.inkLineStyle(), points: this.inkPoints, page: this.inkPage(),
    });
  }

  onInkPointerUp(event: PointerEvent): void {
    if (this.inkErasing) {
      this.inkErasing = false;
      try { (event.currentTarget as Element).releasePointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
      return;
    }
    const start = this.inkLassoStart;
    if (start) {
      this.inkLassoStart = null;
      this.inkLassoCurrent = null;
      try { (event.currentTarget as Element).releasePointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
      const end = this.inkPoint(event);
      if (end) this.selectInkLasso(start, end);
      this.scheduleInkDraw();
      return;
    }
    const points = this.inkPoints;
    this.inkPoints = [];
    this.inkPreview.set(null);
    try { (event.currentTarget as Element).releasePointerCapture?.(event.pointerId); } catch { /* synthetic pointer */ }
    const word = this.word();
    if (!word || points.length < 2) return;
    const strokes = this.inkStrokes();
    addInkStroke(word, strokes, {
      color: this.inkColor(),
      width: this.inkWidth(),
      style: this.inkStyle(),
      lineStyle: this.inkLineStyle(),
      points,
      paragraphIndex: this.selectedParagraph() ?? 0,
      page: this.inkPage(),
    });
    word.inkStrokes = strokes;
    this.inkStrokes.set([...strokes]);
    this.dirty.set(true);
  }

  private acceptsInkPointer(event: PointerEvent): boolean {
    const mode = this.inkInputMode();
    const pointer = event.pointerType || 'mouse';
    if (mode === 'touch' && pointer !== 'touch') return false;
    if (mode === 'mouse' && pointer === 'touch') return false;
    return true;
  }

  private eraseInkAt(point: InkPoint, page: number, event: PointerEvent): void {
    const word = this.word();
    if (!word) return;
    const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const radius = this.inkEraserSize();
    const strokes = this.inkStrokes();
    const hit = strokes.find((stroke) => (stroke.page ?? 0) === page && stroke.points.some((candidate, index) => {
      if (index === 0) return Math.hypot((candidate.x - point.x) * rect.width, (candidate.y - point.y) * rect.height) <= radius;
      const previous = stroke.points[index - 1];
      const ax = previous.x * rect.width;
      const ay = previous.y * rect.height;
      const bx = candidate.x * rect.width;
      const by = candidate.y * rect.height;
      const px = point.x * rect.width;
      const py = point.y * rect.height;
      const dx = bx - ax;
      const dy = by - ay;
      const length = dx * dx + dy * dy;
      const t = length ? Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / length)) : 0;
      return Math.hypot(px - (ax + t * dx), py - (ay + t * dy)) <= radius;
    }));
    if (!hit) return;
    removeInkStroke(word, strokes, hit.id);
    word.inkStrokes = strokes;
    this.inkStrokes.set([...strokes]);
    this.selectedInkIds.update((ids) => ids.filter((id) => id !== hit.id));
    this.dirty.set(true);
  }

  private selectInkLasso(start: InkPoint, end: InkPoint): void {
    const left = Math.min(start.x, end.x);
    const right = Math.max(start.x, end.x);
    const top = Math.min(start.y, end.y);
    const bottom = Math.max(start.y, end.y);
    const page = this.inkPage();
    const ids = this.inkStrokes()
      .filter((stroke) => (stroke.page ?? 0) === page)
      .filter((stroke) => stroke.points.some((point) => point.x >= left && point.x <= right && point.y >= top && point.y <= bottom))
      .map((stroke) => stroke.id);
    this.selectedInkIds.set(ids);
  }

  setInkTool(tool: 'pen' | 'eraser' | 'lasso'): void {
    this.inkTool.set(tool);
    this.inkHidden.set(false);
    this.inkOpen.set(true);
  }

  deleteSelectedInk(): void {
    const word = this.word();
    const ids = this.selectedInkIds();
    if (!word || !ids.length) return;
    const strokes = this.inkStrokes();
    for (const id of ids) removeInkStroke(word, strokes, id);
    word.inkStrokes = strokes;
    this.inkStrokes.set([...strokes]);
    this.selectedInkIds.set([]);
    this.dirty.set(true);
  }

  setInkInputMode(mode: 'any' | 'touch' | 'mouse'): void {
    this.inkInputMode.set(this.inkInputMode() === mode ? 'any' : mode);
  }

  savePenFavorite(): void {
    const favorite = {
      color: this.inkColor(), width: this.inkWidth(), style: this.inkStyle(), lineStyle: this.inkLineStyle(),
    };
    this.inkFavorite.set(favorite);
    try { localStorage.setItem('office.word.ink.favorite', JSON.stringify(favorite)); } catch { /* storage blocked */ }
  }

  applyPenFavorite(): void {
    const favorite = this.inkFavorite();
    if (!favorite) return;
    this.inkColor.set(favorite.color);
    this.inkWidth.set(favorite.width);
    this.inkStyle.set(favorite.style);
    this.inkLineStyle.set(favorite.lineStyle);
    this.setInkTool('pen');
  }

  undoInkStroke(): void {
    const word = this.word();
    const strokes = this.inkStrokes();
    const last = strokes[strokes.length - 1];
    if (!word || !last) return;
    removeInkStroke(word, strokes, last.id);
    word.inkStrokes = strokes;
    this.inkStrokes.set([...strokes]);
    this.dirty.set(true);
  }

  setInkStyle(style: 'pen' | 'highlighter'): void {
    if (this.inkStyle() !== style) {
      this.inkStyle.set(style);
      if (style === 'highlighter') {
        this.inkColor.set('#fde047');
        this.inkWidth.set(12);
      } else {
        this.inkColor.set('#dc2626');
        this.inkWidth.set(2);
      }
    }
    this.inkOpen.set(true);
    this.inkHidden.set(false);
  }

  toggleInkHidden(): void {
    const hidden = !this.inkHidden();
    this.inkHidden.set(hidden);
    if (hidden) this.inkOpen.set(false);
  }

  startInkReview(): void {
    this.setInkStyle('pen');
    if (!this.inkOpen()) this.toggleInk();
  }

  clearInkStrokes(): void {
    const word = this.word();
    const strokes = this.inkStrokes();
    if (!word) return;
    this.pushWordHistory();
    clearInk(word, strokes);
    word.inkStrokes = strokes;
    this.inkStrokes.set([]);
    this.inkHidden.set(false);
    this.dirty.set(true);
  }

  inkStrokesForPage(page: number): InkStroke[] {
    return this.inkStrokes().filter((stroke) => (stroke.page ?? 0) === page);
  }

  inkPreviewForPage(page: number): InkStroke | null {
    const preview = this.inkPreview();
    return preview && (preview.page ?? 0) === page ? preview : null;
  }

  inkStrokePoints(stroke: InkStroke): string {
    return inkPointsValue(stroke);
  }

  private inkPoint(event: PointerEvent): InkPoint | null {
    const target = event.currentTarget as HTMLElement | null;
    if (!target) return null;
    const rect = target.getBoundingClientRect();
    if (!rect.width || !rect.height) return null;
    const pressure = Number.isFinite(event.pressure) && event.pressure > 0
      ? Math.min(1, event.pressure)
      : 0.5;
    return {
      x: Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width)),
      y: Math.max(0, Math.min(1, (event.clientY - rect.top) / rect.height)),
      pressure,
    };
  }

  private refreshWordDocument(): void {
    const doc = this.doc();
    if (doc) this.doc.set({ ...doc });
  }

  toggleLayout(): void {
    if (this.layoutOpen()) {
      this.layoutOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('layout');
    this.loadLayout();
    this.layoutOpen.set(true);
  }

  applyColumns(): void {
    const word = this.word();
    const section = word ? sectionAt(word, 0) : null;
    if (!section) return;
    this.pushWordHistory();
    setColumns(section, this.columnCount(), this.columnSpace());
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  applyPageSetup(): void {
    const word = this.word();
    const section = word ? sectionAt(word, 0) : null;
    if (!section) return;
    const sizes = {
      A4: { width: 11906, height: 16838 },
      Letter: { width: 12240, height: 15840 },
    };
    const size = sizes[this.pageSize()];
    const landscape = this.pageOrientation() === 'landscape';
    const preset = this.pageMargin() === 'narrow' ? 720 : this.pageMargin() === 'wide' ? 2880 : 1440;
    const twips = (cm: number): number => Math.round(cm * 566.929);
    const margins = this.pageMargin() === 'custom'
      ? { top: twips(this.marginTop()), right: twips(this.marginRight()), bottom: twips(this.marginBottom()), left: twips(this.marginLeft()) }
      : { top: preset, right: preset, bottom: preset, left: preset };
    setPageSetup(section, {
      pageWidth: landscape ? size.height : size.width,
      pageHeight: landscape ? size.width : size.height,
      orientation: this.pageOrientation(),
      margins,
    });
    this.refreshWordDocument();
    this.dirty.set(true);
    this.scheduleRulerAlign();
  }

  togglePageSetup(): void {
    if (this.pageSetupOpen()) {
      this.pageSetupOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('pageSetup');
    this.loadLayout();
    this.pageSetupOpen.set(true);
  }

  /** Word's Table Properties dialog, docked instead of a modal. */
  toggleTableProperties(): void {
    if (this.tablePropsOpen()) {
      this.tablePropsOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    if (this.activeWordTable() === null) return;
    this.closeRightWordPanels('tableProps');
    this.loadTableProperties();
    this.tablePropsOpen.set(true);
  }

  private loadTableProperties(): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table') return;
    const props = readWordTableProperties(block);
    const fallbackWidth = Math.round((block.colWidthsPx ?? []).reduce((sum, value) => sum + value, 0)) || 600;
    this.tablePropsWidthMode.set(props.widthMode);
    this.tablePropsWidthPx.set(Math.max(60, Math.min(2000, Math.round(props.widthPx ?? fallbackWidth))));
    this.tablePropsAlign.set(props.align ?? 'left');
    this.tablePropsMarginTop.set(props.margins.top);
    this.tablePropsMarginBottom.set(props.margins.bottom);
    this.tablePropsMarginLeft.set(props.margins.left);
    this.tablePropsMarginRight.set(props.margins.right);
    const edges = props.borders;
    const preset = !edges || Object.values(edges).every((value) => !value || value === 'none')
      ? 'none'
      : edges.insideH === 'none' && edges.insideV === 'none' ? 'outside' : 'all';
    this.tablePropsBorderPreset.set(preset);
    const spec = edges?.top && edges.top !== 'none' ? edges.top : undefined;
    const match = spec ? /^(\d+(?:\.\d+)?)px\s+\S+\s+(#[0-9a-fA-F]{3,6})/.exec(spec) : null;
    this.tablePropsBorderWidth.set(match ? Number(match[1]) : 0.75);
    this.tablePropsBorderColor.set(match ? match[2] : '#000000');
    this.tablePropsAllowBreak.set(props.allowRowBreak);
  }

  applyTableProperties(): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table') return;
    const margins: WordTableMargins = {
      top: Math.max(0, Number(this.tablePropsMarginTop()) || 0),
      bottom: Math.max(0, Number(this.tablePropsMarginBottom()) || 0),
      left: Math.max(0, Number(this.tablePropsMarginLeft()) || 0),
      right: Math.max(0, Number(this.tablePropsMarginRight()) || 0),
    };
    this.pushWordHistory();
    let changed = false;
    changed = setTableWidth(word, blockIndex, this.tablePropsWidthMode(), this.tablePropsWidthPx()) || changed;
    changed = setTableAlignment(word, blockIndex, this.tablePropsAlign()) || changed;
    changed = setTableCellMargins(word, blockIndex, margins) || changed;
    changed = setTableBordersPreset(
      word, blockIndex, this.tablePropsBorderPreset(),
      this.tablePropsBorderWidth(), this.tablePropsBorderColor(),
    ) || changed;
    changed = setTableAllowRowBreak(word, blockIndex, this.tablePropsAllowBreak()) || changed;
    if (!changed) {
      this.wordUndoStack.pop();
      return;
    }
    this.tablePropsOpen.set(false);
    this.keepWordScroll();
    this.afterWordStructureChange();
    this.scheduleRulerAlign();
  }

  applyPageBorder(): void {
    const word = this.word();
    const section = word ? sectionAt(word, 0) : null;
    if (!section) return;
    setPageBorder(section, {
      style: this.pageBorderStyle(),
      size: this.pageBorderSize(),
      color: this.pageBorderColor(),
    });
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  clearPageBorder(): void {
    const word = this.word();
    const section = word ? sectionAt(word, 0) : null;
    if (!section) return;
    setPageBorder(section, null);
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  applyPageColor(): void {
    const word = this.word();
    if (!word) return;
    setPageColor(word, this.pageColor());
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  clearPageColor(): void {
    const word = this.word();
    if (!word) return;
    setPageColor(word, null);
    this.pageColor.set('#ffffff');
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  applyLineNumbering(): void {
    const word = this.word();
    const section = word ? sectionAt(word, 0) : null;
    if (!section) return;
    setLineNumbering(section, this.lineNumberingMode());
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  toggleReadingView(): void {
    this.readingView.update((value) => !value);
    if (this.readingView()) {
      this.stopImmersiveSpeech();
      this.immersive.set(false);
      this.rulerOpen.set(false);
    }
  }

  toggleImmersive(): void {
    this.immersive.update((value) => !value);
    if (this.immersive()) this.readingView.set(true);
    else this.stopImmersiveSpeech();
  }

  toggleImmersiveSpeech(): void {
    if (!this.immersiveSpeechSupported) return;
    if (this.immersiveSpeaking()) {
      this.stopImmersiveSpeech();
      return;
    }
    const word = this.word();
    if (!word) return;
    const text = word.blocks.map((block) => {
      if (block.kind === 'paragraph') return acceptedText(block.paragraph);
      return block.rows.flat().flat().map((p) => acceptedText(p)).join(' ');
    }).filter(Boolean).join('\n').trim();
    if (!text) return;
    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text.slice(0, 12000));
      utter.lang = this.documentLang() || 'vi-VN';
      utter.onend = () => this.immersiveSpeaking.set(false);
      utter.onerror = () => this.immersiveSpeaking.set(false);
      this.immersiveSpeaking.set(true);
      window.speechSynthesis.speak(utter);
    } catch {
      this.immersiveSpeaking.set(false);
    }
  }

  private stopImmersiveSpeech(): void {
    if (this.immersiveSpeechSupported) {
      try { window.speechSynthesis.cancel(); } catch { /* ignore */ }
    }
    this.immersiveSpeaking.set(false);
  }

  private domRangeInElement(el: HTMLElement, startOffset: number, endOffset: number): Range | null {
    if (endOffset <= startOffset) return null;
    const startPt = this.domPointAtOffset(el, startOffset);
    const endPt = this.domPointAtOffset(el, endOffset);
    if (!startPt || !endPt) return null;
    try {
      const range = document.createRange();
      range.setStart(startPt.node, startPt.offset);
      range.setEnd(endPt.node, endPt.offset);
      return range;
    } catch {
      return null;
    }
  }

  private syncWordHighlights(): void {
    if (typeof CSS === 'undefined') return;
    const highlights = (CSS as unknown as { highlights?: Map<string, unknown> }).highlights;
    const HighlightCtor = (globalThis as unknown as { Highlight?: new (...ranges: Range[]) => unknown }).Highlight;
    if (!highlights || typeof HighlightCtor !== 'function') return;
    const names = ['op-find-match', 'op-find-current', 'op-spell-error', 'op-grammar-error'] as const;
    if (this.app() !== 'word' || !this.doc()) {
      for (const n of names) highlights.delete(n);
      return;
    }
    const root = this.hostRef.nativeElement;
    const findAllRanges: Range[] = [];
    const findCurrentRanges: Range[] = [];
    const activeFindIdx = this.findIndex();
    const resolveFindHost = (m: WordFindMatch): { el: HTMLElement | null; base: number } => {
      if (m.scope === 'nestedTable' && m.nestedPath && m.rowIndex !== undefined && m.colIndex !== undefined) {
        return {
          el: root.querySelector<HTMLElement>(`p[data-nested-path="${m.nestedPath}"][data-cell-row="${m.rowIndex}"][data-cell-col="${m.colIndex}"][data-cell-p="${m.cellParagraphIndex ?? 0}"]`),
          base: 0,
        };
      }
      if (m.rowIndex !== undefined && m.colIndex !== undefined) {
        return {
          el: root.querySelector<HTMLElement>(`p[data-cell-block="${m.blockIndex}"][data-cell-row="${m.rowIndex}"][data-cell-col="${m.colIndex}"][data-cell-p="${m.cellParagraphIndex ?? 0}"]`),
          base: 0,
        };
      }
      const pEl = this.findWordParagraphElementForOffset(m.blockIndex, m.start);
      const base = Number(pEl?.getAttribute('data-char-start') ?? 0) || 0;
      return { el: pEl, base };
    };
    this.wordFindMatches().forEach((m, idx) => {
      const { el, base } = resolveFindHost(m);
      if (!el) return;
      const rng = this.domRangeInElement(el, Math.max(0, m.start - base), Math.max(0, m.end - base));
      if (!rng) return;
      if (idx === activeFindIdx) findCurrentRanges.push(rng);
      else findAllRanges.push(rng);
    });

    const spellRanges: Range[] = [];
    const grammarRanges: Range[] = [];
    for (const issue of this.spellIssues()) {
      let host: HTMLElement | null = null;
      let base = 0;
      if (issue.scope === 'table' && issue.rowIndex !== undefined && issue.colIndex !== undefined) {
        host = root.querySelector<HTMLElement>(`p[data-cell-block="${issue.paragraphIndex}"][data-cell-row="${issue.rowIndex}"][data-cell-col="${issue.colIndex}"][data-cell-p="${issue.cellParagraphIndex ?? 0}"]`);
      } else if ((issue.scope ?? 'body') === 'body') {
        host = this.findWordParagraphElementForOffset(issue.paragraphIndex, issue.start);
        base = Number(host?.getAttribute('data-char-start') ?? 0) || 0;
      }
      if (!host) continue;
      const rng = this.domRangeInElement(host, Math.max(0, issue.start - base), Math.max(0, issue.end - base));
      if (!rng) continue;
      if (issue.kind === 'grammar') grammarRanges.push(rng);
      else spellRanges.push(rng);
    }

    const setHighlight = (name: string, ranges: Range[]): void => {
      if (ranges.length) highlights.set(name, new HighlightCtor(...ranges));
      else highlights.delete(name);
    };
    setHighlight('op-find-match', findAllRanges);
    setHighlight('op-find-current', findCurrentRanges);
    setHighlight('op-spell-error', spellRanges);
    setHighlight('op-grammar-error', grammarRanges);
  }

  toggleWordDark(): void {
    const next = !this.wordChromeDark();
    this.wordChromeDark.set(next);
    this.wordDark.set(next);
  }

  toggleRuler(): void {
    this.rulerOpen.update((value) => !value);
    this.scheduleRulerAlign();
  }

  pageBorderPx(page?: WordPageModel): number {
    const secIdx = page?.sectionIndex ?? 0;
    const sec = this.word()?.sections?.[secIdx] ?? this.word()?.sections?.[0];
    return Math.max(0, (sec?.pageBorder?.size ?? 0) * 1.333);
  }

  pageBorderCss(page?: WordPageModel): string {
    const secIdx = page?.sectionIndex ?? 0;
    const sec = this.word()?.sections?.[secIdx] ?? this.word()?.sections?.[0];
    const style = sec?.pageBorder?.style;
    return style === 'double' ? 'double' : style === 'dashed' ? 'dashed' : style === 'none' ? 'none' : 'solid';
  }

  pageBorderColorCss(page?: WordPageModel): string {
    const secIdx = page?.sectionIndex ?? 0;
    const sec = this.word()?.sections?.[secIdx] ?? this.word()?.sections?.[0];
    const color = sec?.pageBorder?.color;
    if (!color) return '#e5e7eb';
    return color.startsWith('#') ? color : `#${color}`;
  }

  addSectionBreak(breakType: SectionBreakType = 'nextPage'): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    this.sectionCount.set(insertSectionBreak(word, this.selectedParagraph() ?? undefined, breakType));
    this.resetWordHeights();
    this.loadLayout();
    this.afterWordStructureChange();
  }

  insertWordColumnBreak(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (insertColumnBreak(word, this.selectedParagraph() ?? undefined) < 0) return;
    this.resetWordHeights();
    this.afterWordStructureChange();
  }

  toggleAccessibility(): void {
    if (this.accessOpen()) {
      this.accessOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('access');
    this.refreshAccessibility();
    this.accessOpen.set(true);
  }

  toggleFind(): void {
    if (this.navPaneOpen() && this.navTab() === 'find') {
      this.navPaneOpen.set(false);
      this.findOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.openNavTab('find');
  }

  openNavTab(tab: 'headings' | 'find' | 'replace' | 'pages'): void {
    this.navPaneOpen.set(true);
    this.navTab.set(tab);
    this.scheduleRulerAlign();
    if (tab === 'find' || tab === 'replace') {
      setTimeout(() => {
        const input = this.hostRef.nativeElement.querySelector<HTMLInputElement>('.op-nav-search-input');
        input?.focus();
        input?.select();
      }, 0);
    }
  }

  toggleInsertTable(): void {
    if (this.insertTableOpen()) {
      this.insertTableOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('insertTable');
    this.insertTableOpen.set(true);
  }

  toggleFormat(): void {
    if (this.formatOpen()) {
      this.formatOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('format');
    this.formatOpen.set(true);
  }

  toggleNavPane(): void {
    this.navPaneOpen.update((value) => !value);
    if (this.navPaneOpen() && this.findQuery() && this.navTab() === 'headings') this.navTab.set('find');
    this.scheduleRulerAlign();
  }

  jumpToParagraph(index: number): void {
    this.selectParagraph(index);
    this.focusCommentAnchor(index);
    this.scrolledWordPage.set(null);
    const element = this.hostRef.nativeElement.querySelector(`[data-paragraph="${index}"]`) as HTMLElement | null;
    element?.scrollIntoView({ block: 'center', behavior: 'smooth' });
    this.scheduleRulerAlign();
  }

  jumpToWordPage(page: number): void {
    this.scrolledWordPage.set(page);
    const element = this.hostRef.nativeElement.querySelectorAll<HTMLElement>('.op-word-page')[Math.max(0, page - 1)];
    element?.scrollIntoView({ block: 'start', behavior: 'smooth' });
    this.scheduleRulerAlign();
  }

  jumpToFindMatch(index: number): void {
    const match = this.wordFindMatches()[index];
    if (!match) return;
    this.findIndex.set(index);
    this.jumpToParagraph(match.blockIndex);
  }

  toggleLink(): void {
    const open = !this.linkOpen();
    if (open) this.closeRightWordPanels('link');
    this.linkOpen.set(open);
    this.scheduleRulerAlign();
  }

  applyHyperlink(): void {
    const word = this.word();
    const index = this.selectedParagraph() ?? 0;
    if (!word) return;
    this.pushWordHistory();
    const atOffset = this.wordCaretOffset()?.paragraphIndex === index ? this.wordCaretOffset()!.offset : undefined;
    if (insertHyperlink(word, index, this.linkText() || this.linkUrl(), this.linkUrl(), atOffset)) {
      this.afterWordTextChange();
      this.linkText.set('');
      this.linkOpen.set(false);
    }
  }

  toggleSymbol(): void {
    const open = !this.symbolOpen();
    if (open) this.closeRightWordPanels('symbol');
    this.symbolOpen.set(open);
    this.scheduleRulerAlign();
  }

  insertWordSymbol(symbol: string): void {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    const block = word.blocks[index];
    if (block?.kind !== 'paragraph') return;
    const length = paragraphPlainText(block.paragraph).length;
    const pos = this.wordCaretOffset()?.paragraphIndex === index ? Math.min(length, this.wordCaretOffset()!.offset) : length;
    this.pushWordHistory();
    if (replaceParagraphRange(word, index, pos, pos, symbol)) this.afterWordTextChange();
  }

  toggleVideo(): void {
    const open = !this.videoOpen();
    if (open) this.closeRightWordPanels('video');
    this.videoOpen.set(open);
    this.scheduleRulerAlign();
  }

  applyVideo(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (insertWordVideo(word, this.videoUrlDraft(), 'Video', this.selectedParagraph() ?? undefined)) {
      this.afterWordStructureChange();
      this.videoOpen.set(false);
    }
  }

  toggleSpell(): void {
    const open = !this.spellOpen();
    if (open) this.closeRightWordPanels('spell');
    this.spellOpen.set(open);
    this.spellIssueTick.update((value) => value + 1);
    this.scheduleRulerAlign();
  }

  fixSpell(issue: SpellIssue): void {
    this.fixSpellWith(issue, issue.suggestion);
  }

  fixSpellWith(issue: SpellIssue, suggestion: string): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (applySpellSuggestion(word, issue, suggestion)) {
      this.afterWordTextChange();
      this.spellIssueTick.update((value) => value + 1);
    }
  }

  ignoreSpell(issue: SpellIssue): void {
    this.spellIgnored.update((list) => [...list, issue.word.toLowerCase()]);
    this.spellIssueTick.update((value) => value + 1);
  }

  applyWordAlignment(align: ParagraphFormatInput['align']): void {
    this.applyWordParagraphFormat({ align });
  }

  indentWordParagraph(delta: number): void {
    this.applyWordParagraphFormat({ indentDelta: delta });
  }

  /** Value shown in Word's Layout spinners: inches for indents, points for spacing. */
  wordMetricValue(kind: string): number {
    const toDisplay = (inches: number) => Math.round((this.rulerUnit() === 'cm' ? inches * 2.54 : inches) * 100) / 100;
    if (kind === 'tableRowHeight') return toDisplay(this.tableRowHeightIn());
    if (kind === 'tableColWidth') return toDisplay(this.tableColumnWidthIn());
    if (kind === 'pictureHeight') return toDisplay(this.wordPictureHeightIn());
    if (kind === 'pictureWidth') return toDisplay(this.wordPictureWidthIn());
    const paragraph = this.selectedWordParagraph();
    if (!paragraph) return 0;
    const round = (value: number) => Math.round(value * 100) / 100;
    switch (kind) {
      case 'metricIndentLeft': return toDisplay((paragraph.indent ?? 0) / 1440);
      case 'metricIndentRight': return toDisplay((paragraph.indentRight ?? 0) / 1440);
      case 'metricSpaceBefore': return round((paragraph.spaceBeforePx ?? 0) * 0.75);
      case 'metricSpaceAfter': return round((paragraph.spaceAfterPx ?? 0) * 0.75);
      case 'tableRowHeight': return toDisplay(this.tableRowHeightIn());
      case 'tableColWidth': return toDisplay(this.tableColumnWidthIn());
      default: return 0;
    }
  }

  wordMetricUnit(kind: string): string {
    return kind.startsWith('metricIndent') || kind.startsWith('table') || kind.startsWith('picture')
      ? (this.rulerUnit() === 'cm' ? 'cm' : '"')
      : 'pt';
  }

  wordMetricStep(kind: string): number {
    return kind.startsWith('metricIndent') || kind.startsWith('table') || kind.startsWith('picture') ? 0.05 : 1;
  }

  stepWordMetric(kind: string, direction: number): void {
    const next = this.wordMetricValue(kind) + direction * this.wordMetricStep(kind);
    this.commitWordMetric(kind, String(Math.max(0, Math.round(next * 100) / 100)));
  }

  commitWordMetric(kind: string, raw: string): void {
    const value = Number(String(raw).replace(',', '.'));
    if (!Number.isFinite(value)) return;
    const clamped = Math.max(0, value);
    const inches = this.rulerUnit() === 'cm' ? clamped / 2.54 : clamped;
    switch (kind) {
      case 'metricIndentLeft': this.applyWordParagraphFormat({ indent: Math.round(inches * 1440) }); break;
      case 'metricIndentRight': this.applyWordParagraphFormat({ indentRight: Math.round(inches * 1440) }); break;
      case 'metricSpaceBefore': this.applyWordParagraphFormat({ spaceBeforePx: Math.round(clamped / 0.75 * 100) / 100 }); break;
      case 'metricSpaceAfter': this.applyWordParagraphFormat({ spaceAfterPx: Math.round(clamped / 0.75 * 100) / 100 }); break;
      case 'tableRowHeight': this.commitTableRowHeight(String(inches)); break;
      case 'tableColWidth': this.commitTableColumnWidth(String(inches)); break;
      case 'pictureHeight': this.commitWordPictureHeight(String(inches)); break;
      case 'pictureWidth': this.commitWordPictureWidth(String(inches)); break;
    }
  }

  /** Live crop (drag draft wins over the committed a:srcRect). */
  currentPictureCrop(run: WordRun): { left: number; top: number; right: number; bottom: number } | null {
    const draft = this.pictureCropDraft();
    if (draft && this.pictureCropDrag?.run === run) return draft;
    return run.pictureCrop ?? null;
  }

  /** CSS clip for a:srcRect crop; null when the picture is uncropped. */
  pictureCropClip(run: WordRun): string | null {
    const crop = this.currentPictureCrop(run);
    if (!crop || !(crop.left || crop.top || crop.right || crop.bottom)) return null;
    return `inset(${crop.top}% ${crop.right}% ${crop.bottom}% ${crop.left}%)`;
  }

  /** Word keeps the picture frame and scales the remaining image into it. */
  pictureFrameFor(run: WordRun): { widthPct: number; heightPct: number; leftPct: number; topPct: number } | null {
    const crop = this.currentPictureCrop(run);
    if (!crop || !(crop.left || crop.top || crop.right || crop.bottom)) return null;
    const width = Math.max(1, 100 - crop.left - crop.right);
    const height = Math.max(1, 100 - crop.top - crop.bottom);
    return {
      widthPct: (100 / width) * 100,
      heightPct: (100 / height) * 100,
      leftPct: -(crop.left / width) * 100,
      topPct: -(crop.top / height) * 100,
    };
  }

  /** Size/offset for the rendered image: 100% of the frame when uncropped, scaled up when cropped. */
  pictureImageStyle(run: WordRun, fill = false): Record<string, string> {
    const frame = this.pictureFrameFor(run);
    if (!frame) {
      return fill
        ? { width: '100%', height: '100%' }
        : { width: `${run.imageWidth ?? 0}px`, height: `${run.imageHeight ?? 0}px` };
    }
    return {
      width: `${frame.widthPct}%`,
      height: `${frame.heightPct}%`,
      'margin-left': `${frame.leftPct}%`,
      'margin-top': `${frame.topPct}%`,
      'max-width': 'none',
    };
  }

  wordPictureWidthIn(): number {
    const run = this.selectedWordObject();
    const width = run?.textBox?.width ?? run?.imageWidth ?? 0;
    return Math.round((width / 96) * 1000) / 1000;
  }

  wordPictureHeightIn(): number {
    const run = this.selectedWordObject();
    const height = run?.textBox?.height ?? run?.imageHeight ?? 0;
    return Math.round((height / 96) * 1000) / 1000;
  }

  commitWordPictureWidth(raw: string): void {
    const inches = Number(String(raw).replace(',', '.'));
    const run = this.selectedWordObject();
    if (!Number.isFinite(inches) || !run) return;
    const width = Math.max(8, Math.round(inches * 96));
    const currentWidth = run.textBox?.width ?? run.imageWidth ?? width;
    const currentHeight = run.textBox?.height ?? run.imageHeight ?? width;
    const height = this.wordLockAspect() && currentWidth > 0
      ? Math.round((currentHeight / currentWidth) * width)
      : currentHeight;
    this.pushWordHistory();
    resizeRunObject(run, width, height);
    this.afterWordFormatChange();
  }

  commitWordPictureHeight(raw: string): void {
    const inches = Number(String(raw).replace(',', '.'));
    const run = this.selectedWordObject();
    if (!Number.isFinite(inches) || !run) return;
    const height = Math.max(8, Math.round(inches * 96));
    const currentWidth = run.textBox?.width ?? run.imageWidth ?? height;
    const currentHeight = run.textBox?.height ?? run.imageHeight ?? height;
    const width = this.wordLockAspect() && currentHeight > 0
      ? Math.round((currentWidth / currentHeight) * height)
      : currentWidth;
    this.pushWordHistory();
    resizeRunObject(run, width, height);
    this.afterWordFormatChange();
  }

  setWordLineSpacing(value: number): void {
    this.applyWordParagraphFormat({ lineSpacing: value });
  }

  setWordStyle(style: WordStyle): void {
    this.applyWordParagraphFormat({ style });
  }

  /** Word's classic style gallery prints the style's own sample line, e.g. "Aptos, 12". */
  stylePreview(style: WordStyle): string {
    const sizes: Record<string, number> = {
      Normal: 11, NoSpacing: 11, Title: 28, Subtitle: 15, Quote: 11,
      Heading1: 16, Heading2: 13, Heading3: 12, Heading4: 11, Heading5: 11, Heading6: 11,
    };
    const themeFont = this.word()?.theme?.minorFont ?? this.word()?.theme?.font ?? 'Calibri';
    return `${themeFont}, ${sizes[style] ?? 11}`;
  }

  toggleWordList(type: 'bullet' | 'number'): void {
    const current = this.selectedWordParagraph()?.listType;
    this.applyWordParagraphFormat({ listType: current === type ? null : type });
  }

  /** Word's Multi-Level List split button: List Library with three presets. */
  applyWordMultilevelList(style: 'outline' | 'paren' | 'bullet' = 'outline'): void {
    const paragraph = this.selectedWordParagraph();
    const numId = { outline: '9003', paren: '9004', bullet: '9005' }[style];
    this.applyWordParagraphFormat(paragraph?.listNumId === numId ? { listType: null } : { multilevel: style });
  }

  /** Word's paragraph text direction buttons toggle w:bidi. */
  setWordParagraphDirection(rtl: boolean): void {
    this.applyWordParagraphFormat({ bidi: rtl });
  }

  applyWordSpecialIndent(kind: 'none' | 'firstLine' | 'hanging'): void {
    this.applyWordParagraphFormat({ specialIndent: kind });
  }

  currentWordSpecialIndent(): 'none' | 'firstLine' | 'hanging' {
    const paragraph = this.selectedWordParagraph();
    if (paragraph?.firstLineIndent) return 'firstLine';
    if (paragraph?.hangingIndent) return 'hanging';
    return 'none';
  }

  addPageBreak(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const afterIndex = this.selectedParagraph() ?? undefined;
    const insertedAt = insertPageBreak(word, afterIndex);
    this.afterWordStructureChange();
    if (insertedAt >= 0 && insertedAt + 1 < word.blocks.length && word.blocks[insertedAt + 1]?.kind === 'paragraph') {
      this.selectedParagraph.set(insertedAt + 1);
    }
  }

  hasWordPageBreak(block: WordBlock): boolean {
    return block.kind === 'paragraph' && paragraphHasPageBreak(block.paragraph);
  }

  wordIndentPx(indent: number | undefined): number {
    return Math.round((indent ?? 0) / 15);
  }

  wordTextIndentPx(paragraph: WordParagraph): number | null {
    if (paragraph.firstLineIndent) return Math.round(paragraph.firstLineIndent / 15);
    if (paragraph.hangingIndent) return -Math.round(paragraph.hangingIndent / 15);
    return null;
  }

  wordParagraphBorderStyle(paragraph: WordParagraph): Record<string, string> | null {
    const sides = paragraph.borderSides;
    if (!sides) return null;
    const style: Record<string, string> = {};
    if (sides.top) style['border-top'] = sides.top;
    if (sides.bottom) style['border-bottom'] = sides.bottom;
    if (sides.left) style['border-left'] = sides.left;
    if (sides.right) style['border-right'] = sides.right;
    if (Object.keys(style).length) style['padding'] = '2px 4px';
    return Object.keys(style).length ? style : null;
  }

  wordParagraphFontPx(paragraph: WordParagraph): number | null {
    return paragraph.fontSizePt ? Math.round((paragraph.fontSizePt * 96) / 72 * 100) / 100 : null;
  }

  wordParagraphTextLength(paragraph: WordParagraph): number {
    return paragraph.runs.reduce((sum, run) => sum + (run.text ?? '').length, 0);
  }

  /** TOC entries carry a tab stop with a dot leader before the page number. */
  isTocParagraph(paragraph: WordParagraph): boolean {
    return /^TOC\d$/i.test(paragraph.style ?? '')
      && paragraph.runs.some((run) => (run.text ?? '').includes('\t'));
  }

  tocRuns(paragraph: WordParagraph, side: 'before' | 'after'): WordRun[] {
    const before: WordRun[] = [];
    const after: WordRun[] = [];
    let seenTab = false;
    for (const run of paragraph.runs) {
      const text = run.text ?? '';
      const tab = text.indexOf('\t');
      if (seenTab) {
        after.push(run);
        continue;
      }
      if (tab < 0) {
        before.push(run);
        continue;
      }
      if (tab > 0) before.push({ ...run, text: text.slice(0, tab) });
      const rest = text.slice(tab + 1);
      if (rest) after.push({ ...run, text: rest });
      seenTab = true;
    }
    return side === 'before' ? before : after;
  }

  /** Runs of a paragraph fragment when Word's page break falls inside it. */
  paragraphFragmentRuns(paragraph: WordParagraph, start: number, end: number): WordRun[] {
    return sliceParagraph(paragraph, start, end).runs;
  }

  private normalLineFactors = new Map<string, number>();
  /**
   * Word multiplies the font's hhea line box (ascender + descender + line gap)
   * for w:lineRule="auto". Browsers use slightly different metrics for
   * `line-height: normal`, so the Word defaults carry their hhea ratio.
   */
  private static readonly WORD_LINE_FACTORS: Array<[RegExp, number]> = [
    [/^(times new roman|arial)$/i, 1.1499], // 1825 + 443 + 87 / 2048
    [/^calibri$/i, 1.2207], // 1950 + 550 + 0 / 2048
    [/^segoe ui$/i, 1.3291], // 2210 + 514 + 0 / 2048
  ];
  /**
   * Word's w:lineRule="auto" multiplies the font's single line box (ascent +
   * descent + line gap), which is what CSS `line-height: normal` uses, not the
   * font size. Measure that box once per font family so an auto-spaced paragraph
   * is as tall as Word's.
   */
  private normalLineFactor(fontFamily: string | null | undefined): number {
    const key = fontFamily ?? '';
    const cached = this.normalLineFactors.get(key);
    if (cached) return cached;
    const primary = (key.split(',')[0] ?? '').trim().replace(/^["']|["']$/g, '');
    const known = OfficeWebappComponent.WORD_LINE_FACTORS.find(([pattern]) => pattern.test(primary));
    const probe = document.createElement('span');
    probe.style.cssText = `position:absolute;visibility:hidden;white-space:nowrap;font-size:100px;line-height:normal;font-family:${key || 'inherit'}`;
    probe.textContent = 'Hg';
    document.body.appendChild(probe);
    const factor = known?.[1] ?? (probe.getBoundingClientRect().height / 100 || 1.15);
    probe.remove();
    this.normalLineFactors.set(key, factor);
    return factor;
  }

  wordLineHeight(paragraph: WordParagraph): string | number | null {
    if (paragraph.lineHeightPx) return `${paragraph.lineHeightPx}px`;
    if (!paragraph.lineSpacing) return null;
    const fontPx = this.wordParagraphFontPx(paragraph) ?? 16;
    const factor = this.normalLineFactor(paragraph.fontFamily ?? this.word()?.theme?.font);
    return `${Math.round(fontPx * factor * paragraph.lineSpacing * 100) / 100}px`;
  }

  /** Cell look from w:tcPr; nil edges must not draw, so they are explicit here. */
  wordCellStyle(cell: WordCellStyle | undefined): Record<string, string> | null {
    if (!cell) return null;
    const style: Record<string, string> = {};
    if (cell.fill) style['background-color'] = cell.fill;
    if (cell.valign) style['vertical-align'] = cell.valign === 'center' ? 'middle' : cell.valign;
    if (cell.borderWidthPx || cell.hasExplicitBorders) {
      let hasExplicitOff = false;
      for (const edge of ['top', 'left', 'bottom', 'right'] as const) {
        const flag = edge === 'top' ? cell.borderTop
          : edge === 'left' ? cell.borderLeft
            : edge === 'bottom' ? cell.borderBottom : cell.borderRight;
        const edgeStyle = edge === 'top' ? cell.borderTopStyle
          : edge === 'left' ? cell.borderLeftStyle
            : edge === 'bottom' ? cell.borderBottomStyle : cell.borderRightStyle;
        if (flag === undefined) {
          // A painted cell owns all four edges: the table's ring must not show through.
          if (cell.borderPainter) style[`border-${edge}-style`] = 'none';
          continue;
        }
        if (!flag) hasExplicitOff = true;
        style[`border-${edge}-style`] = flag ? (edgeStyle ?? 'solid') : 'none';
        if (flag) style[`border-${edge}-width`] = `${cell.borderWidthPx ?? 1}px`;
        if (flag && cell.borderColor) style[`border-${edge}-color`] = cell.borderColor;
      }
      if (cell.borderPainter || cell.hasExplicitBorders) {
        style['box-shadow'] = 'none';
      }
    }
    const diagonal = [
      cell.diagDown ? 'linear-gradient(to bottom right, transparent calc(50% - 0.5px), #000 calc(50% - 0.5px), #000 calc(50% + 0.5px), transparent calc(50% + 0.5px))' : '',
      cell.diagUp ? 'linear-gradient(to top right, transparent calc(50% - 0.5px), #000 calc(50% - 0.5px), #000 calc(50% + 0.5px), transparent calc(50% + 0.5px))' : '',
    ].filter(Boolean);
    if (diagonal.length) {
      style['background-image'] = diagonal.join(', ');
      style['background-repeat'] = 'no-repeat';
      style['background-size'] = '100% 100%';
    }
    // Word's text box is cellWidth - left/right cell margin. A collapsed border
    // takes half its width out of each side of the box (the visible border often
    // comes from the neighbouring cell), so shrink the padding by that half: the
    // cell then wraps at Word's 98 px instead of 97 px.
    const borderHalf = (cell.borderWidthPx ?? 0) / 2;
    if (cell.padLeftPx !== undefined) {
      style['padding-left'] = `${Math.max(0, cell.padLeftPx - borderHalf)}px`;
    }
    if (cell.padRightPx !== undefined) {
      style['padding-right'] = `${Math.max(0, cell.padRightPx - borderHalf)}px`;
    }
    if (cell.padTopPx !== undefined) style['padding-top'] = `${cell.padTopPx}px`;
    if (cell.padBottomPx !== undefined) style['padding-bottom'] = `${cell.padBottomPx}px`;
    return Object.keys(style).length ? style : null;
  }

  wordTableCellStyle(
    cell: WordCellStyle | undefined,
    tableBorders: WordTableBorders | undefined,
    rowIndex: number,
    colIndex: number,
    rowCount: number,
    colCount: number,
    borderless?: boolean,
  ): Record<string, string> | null {
    const base = this.wordCellStyle(cell);
    if (borderless || cell?.borderPainter || cell?.borderWidthPx || !tableBorders) return base;
    const values = Object.values(tableBorders).filter(Boolean);
    if (!values.length || values.every((v) => v === '1px solid #000000')) return base;
    const edgeCss = (spec: string | undefined, side: 'top' | 'bottom' | 'left' | 'right'): string | null => {
      if (spec === 'none') return null;
      const raw = spec ?? '1px solid #000000';
      const match = /^(\d+)px\s+\S+\s+(.+)$/.exec(raw.trim());
      const px = match ? Number(match[1]) : 1;
      const color = match ? match[2] : '#000000';
      if (side === 'top') return `inset 0 ${px}px 0 0 ${color}`;
      if (side === 'bottom') return `inset 0 -${px}px 0 0 ${color}`;
      if (side === 'left') return `inset ${px}px 0 0 0 ${color}`;
      return `inset -${px}px 0 0 0 ${color}`;
    };
    const topSpec = rowIndex === 0 ? (tableBorders.top ?? tableBorders.insideH) : tableBorders.insideH;
    const bottomSpec = rowIndex === rowCount - 1 ? (tableBorders.bottom ?? tableBorders.insideH) : tableBorders.insideH;
    const leftSpec = colIndex === 0 ? (tableBorders.left ?? tableBorders.insideV) : tableBorders.insideV;
    const rightSpec = colIndex === colCount - 1 ? (tableBorders.right ?? tableBorders.insideV) : tableBorders.insideV;
    const shadows = [
      edgeCss(topSpec, 'top'),
      edgeCss(bottomSpec, 'bottom'),
      edgeCss(leftSpec, 'left'),
      edgeCss(rightSpec, 'right'),
    ].filter((s): s is string => Boolean(s));
    const style = { ...(base ?? {}) };
    style['box-shadow'] = shadows.length ? shadows.join(', ') : 'none';
    return style;
  }

  focusWordPage(page: WordPageModel, event: MouseEvent): void {
    const curSel = window.getSelection();
    if (curSel && !curSel.isCollapsed) return;
    if (this.wordPointerDownPt && Math.hypot(event.clientX - this.wordPointerDownPt.x, event.clientY - this.wordPointerDownPt.y) > 4) {
      return;
    }
    const target = event.target as HTMLElement | null;
    if (!target || target.closest('.op-word-p, .op-word-table, .op-word-header, .op-word-footer')) return;
    const article = target.closest<HTMLElement>('.op-word-page');
    if (!article) return;
    const paragraphs = article.querySelectorAll<HTMLElement>('.op-word-p');
    const paragraph = paragraphs?.[paragraphs.length - 1];
    if (!paragraph) {
      // Empty document: make sure the model has an editable paragraph, then put
      // the caret in it once the render has produced the element (BUG-240).
      const index = this.ensureWordEditableParagraph();
      if (index !== null) {
        this.wordCaretOffset.set({ paragraphIndex: index, offset: 0 });
        this.wordSelection.set(null);
        this.wordMultiSelection.set(null);
        queueMicrotask(() => this.syncDomSelectionCaret('paragraph', index, 0));
      }
      return;
    }
    article.focus();
    const index = Number(paragraph.getAttribute('data-paragraph'));
    if (Number.isFinite(index)) this.selectedParagraph.set(index);
    const range = document.createRange();
    range.selectNodeContents(paragraph);
    range.collapse(false);
    const selection = window.getSelection();
    selection?.removeAllRanges();
    selection?.addRange(range);
    if (Number.isFinite(index)) {
      const base = Number(paragraph.getAttribute('data-char-start') ?? 0) || 0;
      this.wordCaretOffset.set({ paragraphIndex: index, offset: base + (paragraph.textContent?.length ?? 0) });
      this.wordSelection.set(null);
      this.wordMultiSelection.set(null);
    }
  }

  /** Makes sure the model has a paragraph the caret can enter (empty document). */
  private ensureWordEditableParagraph(): number | null {
    const word = this.word();
    if (!word) return null;
    const lastIndex = word.blocks.length - 1;
    const last = word.blocks[lastIndex];
    if (last?.kind === 'paragraph' && this.isEmptyWordParagraph(last.paragraph)) {
      this.wordKeepTrailingBlock = true;
      this.selectedParagraph.set(lastIndex);
      this.wordRenderKey.update((value) => value + 1);
      return lastIndex;
    }
    word.blocks.push({ kind: 'paragraph', paragraph: { runs: [] } });
    this.wordKeepTrailingBlock = true;
    this.selectedParagraph.set(word.blocks.length - 1);
    this.afterWordStructureChange();
    return word.blocks.length - 1;
  }

  private applyWordParagraphFormat(input: ParagraphFormatInput): void {
    if (this.wordLocked()) return;
    this.flushPendingWordDomSync(false);
    const word = this.word();
    const multi = this.wordMultiSelection();
    const prevSel = this.wordSelection();
    const prevCaret = this.wordCaretOffset();
    if (!word) return;
    const cellCaret = this.activeWordCellParagraph();
    if (cellCaret) {
      const cellBlock = word.blocks[cellCaret.blockIndex];
      const cellParagraph = cellBlock?.kind === 'table'
        ? cellBlock.rows[cellCaret.row]?.[cellCaret.cell]?.[cellCaret.paragraphIndex]
        : undefined;
      if (!cellParagraph) return;
      this.pushWordHistory();
      if (!applyParagraphFormatToParagraph(word, cellParagraph, input)) return;
      this.afterWordFormatChange();
      return;
    }
    const cellRange = this.wordCellSelection();
    if (cellRange) {
      const cellBlock = word.blocks[cellRange.block];
      if (cellBlock?.kind !== 'table') return;
      const rowStart = Math.min(cellRange.row, cellRange.row2);
      const rowEnd = Math.max(cellRange.row, cellRange.row2);
      const cellStart = Math.min(cellRange.cell, cellRange.cell2);
      const cellEnd = Math.max(cellRange.cell, cellRange.cell2);
      this.pushWordHistory();
      let changed = false;
      for (let row = rowStart; row <= rowEnd; row++) {
        for (let cell = cellStart; cell <= cellEnd; cell++) {
          for (const paragraph of cellBlock.rows[row]?.[cell] ?? []) {
            if (applyParagraphFormatToParagraph(word, paragraph, input)) changed = true;
          }
        }
      }
      if (changed) this.afterWordFormatChange();
      return;
    }
    if (multi) {
      let changed = false;
      this.pushWordHistory();
      for (let i = multi.startParagraph; i <= multi.endParagraph; i++) {
        if (applyParagraphFormat(word, i, input)) changed = true;
      }
      if (!changed) return;
      this.afterWordFormatChange();
      this.restoreWordMultiDomSelection(multi);
      return;
    }
    const index = this.selectedParagraph();
    if (index === null) return;
    this.pushWordHistory();
    if (!applyParagraphFormat(word, index, input)) return;
    this.afterWordFormatChange();
    if (prevSel) this.restoreWordDomSelection(prevSel);
    else if (prevCaret?.paragraphIndex === index) this.syncDomSelectionCaret('paragraph', index, prevCaret.offset);
  }

  private afterWordFormatChange(): void {
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  captureWordSelection(): void {
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) return;
    const range = selection.getRangeAt(0);
    const startNodeEl = range.startContainer.nodeType === 1 ? range.startContainer as HTMLElement : range.startContainer.parentElement;
    const endNodeEl = range.endContainer.nodeType === 1 ? range.endContainer as HTMLElement : range.endContainer.parentElement;
    // Clicking a ribbon/popover button moves the DOM selection to the chrome;
    // keep the last editor context so the command still targets the cell/run.
    if (!startNodeEl?.closest('.op-word-stage') && !endNodeEl?.closest('.op-word-stage')) return;
    const cellEl = startNodeEl?.closest<HTMLElement>('p[data-cell-block]');
    const endCellEl = endNodeEl?.closest<HTMLElement>('p[data-cell-block]');
    if (cellEl && cellEl === endCellEl) {
      const b = Number(cellEl.getAttribute('data-cell-block'));
      const r = Number(cellEl.getAttribute('data-cell-row'));
      const c = Number(cellEl.getAttribute('data-cell-col'));
      const pIdx = Number(cellEl.getAttribute('data-cell-p'));
      if (Number.isFinite(b) && Number.isFinite(r) && Number.isFinite(c) && Number.isFinite(pIdx)) {
        const cellBase = Number(cellEl.getAttribute('data-cell-start') ?? 0) || 0;
        const startOffset = cellBase + this.domOffsetAt(cellEl, range.startContainer, range.startOffset);
        const endOffset = selection.isCollapsed
          ? startOffset
          : Math.max(startOffset, cellBase + this.domOffsetAt(cellEl, range.endContainer, range.endOffset));
        this.activeWordCellParagraph.set({ blockIndex: b, row: r, cell: c, paragraphIndex: pIdx });
        this.activeWordCellSelection.set({ blockIndex: b, row: r, cell: c, paragraphIndex: pIdx, start: startOffset, end: endOffset });
        this.wordSelection.set(null);
        this.wordMultiSelection.set(null);
        return;
      }
    } else {
      this.activeWordCellParagraph.set(null);
      this.activeWordCellSelection.set(null);
    }
    const startEl = startNodeEl?.closest('.op-word-p[data-paragraph]') as HTMLElement | null;
    const endEl = endNodeEl?.closest('.op-word-p[data-paragraph]') as HTMLElement | null;
    if (!startEl || !endEl) {
      if (!selection.isCollapsed) {
        const common = range.commonAncestorContainer;
        const anchorEl = (common.nodeType === 1 ? common as HTMLElement : common.parentElement);
        if (!anchorEl?.closest('.op-word-stage')) return;
        const paragraphs = [...this.hostRef.nativeElement.querySelectorAll<HTMLElement>('.op-word-stage .op-word-p[data-paragraph]')]
          .filter((el) => {
            try { return range.intersectsNode(el); } catch { return false; }
          });
        const indices = paragraphs
          .map((el) => Number(el.getAttribute('data-paragraph')))
          .filter((n) => Number.isFinite(n));
        if (!paragraphs.length || !indices.length) {
          this.wordSelection.set(null);
          this.wordMultiSelection.set(null);
          return;
        }
        const firstEl = paragraphs[0];
        const lastEl = paragraphs[paragraphs.length - 1];
        const lo = indices[0];
        const hi = indices[indices.length - 1];
        const firstBase = Number(firstEl.getAttribute('data-char-start') ?? 0) || 0;
        const firstLen = this.readWordDomText(firstEl).length;
        let startOffset = firstBase;
        if (startEl) {
          const sBase = Number(startEl.getAttribute('data-char-start') ?? 0) || 0;
          startOffset = sBase + this.domOffsetAt(startEl, range.startContainer, range.startOffset);
        }
        const lastBase = Number(lastEl.getAttribute('data-char-start') ?? 0) || 0;
        const lastLen = this.readWordDomText(lastEl).length;
        let endOffset = lastBase + lastLen;
        if (endEl) {
          const eBase = Number(endEl.getAttribute('data-char-start') ?? 0) || 0;
          endOffset = eBase + this.domOffsetAt(endEl, range.endContainer, range.endOffset);
        }
        if (hi > lo) {
          this.selectedParagraph.set(lo);
          this.wordCaretOffset.set({ paragraphIndex: lo, offset: startOffset });
          this.wordSelection.set(null);
          this.wordMultiSelection.set({ startParagraph: lo, startOffset, endParagraph: hi, endOffset });
          return;
        }
        const clampedStart = Math.max(firstBase, Math.min(firstBase + firstLen, startOffset));
        const clampedEnd = Math.max(clampedStart, Math.min(firstBase + firstLen, endOffset));
        this.selectedParagraph.set(lo);
        this.wordCaretOffset.set({ paragraphIndex: lo, offset: clampedStart });
        this.wordMultiSelection.set(null);
        if (clampedEnd > clampedStart) {
          this.wordSelection.set({
            paragraphIndex: lo,
            start: clampedStart,
            end: clampedEnd,
            text: range.toString(),
          });
        } else {
          this.wordSelection.set(null);
        }
      }
      return;
    }
    const startIndex = Number(startEl.getAttribute('data-paragraph'));
    if (!Number.isFinite(startIndex)) return;
    const startBase = Number(startEl.getAttribute('data-char-start') ?? 0) || 0;
    const startOffset = startBase + this.domOffsetAt(startEl, range.startContainer, range.startOffset);

    if (selection.isCollapsed) {
      this.selectedParagraph.set(startIndex);
      this.wordCaretOffset.set({ paragraphIndex: startIndex, offset: startOffset });
      this.wordSelection.set(null);
      this.wordMultiSelection.set(null);
      return;
    }

    const endP = endEl ?? startEl;
    const endIndex = Number(endP.getAttribute('data-paragraph'));
    if (Number.isFinite(endIndex) && endIndex !== startIndex) {
      const endBase = Number(endP.getAttribute('data-char-start') ?? 0) || 0;
      const endOffset = endBase + this.domOffsetAt(endP, range.endContainer, range.endOffset);
      const lo = Math.min(startIndex, endIndex);
      const hi = Math.max(startIndex, endIndex);
      this.selectedParagraph.set(lo);
      this.wordCaretOffset.set({ paragraphIndex: startIndex, offset: startOffset });
      this.wordSelection.set(null);
      this.wordMultiSelection.set({
        startParagraph: lo,
        startOffset: startIndex <= endIndex ? startOffset : endOffset,
        endParagraph: hi,
        endOffset: startIndex <= endIndex ? endOffset : startOffset,
      });
      return;
    }

    const endBase = Number(endP.getAttribute('data-char-start') ?? 0) || 0;
    const absEnd = endBase + this.domOffsetAt(endP, range.endContainer, range.endOffset);
    const fragMax = endBase + this.readWordDomText(endP).length;
    const absStart = Math.max(0, startOffset);
    const clampedEnd = Math.min(fragMax, Math.max(absStart, absEnd));
    this.wordCaretOffset.set({ paragraphIndex: startIndex, offset: absStart });
    this.wordMultiSelection.set(null);
    if (clampedEnd <= absStart) {
      this.wordSelection.set(null);
      this.selectedParagraph.set(startIndex);
      return;
    }
    this.wordSelection.set({
      paragraphIndex: startIndex,
      start: absStart,
      end: clampedEnd,
      text: range.toString(),
    });
    this.selectedParagraph.set(startIndex);
  }

  private domPointAtOffset(element: HTMLElement, targetOffset: number): { node: Node; offset: number } | null {
    let remaining = Math.max(0, targetOffset);
    let lastText: Node | null = null;
    let found: { node: Node; offset: number } | null = null;
    const isIgnored = (el: HTMLElement): boolean =>
      el.classList.contains('op-note-ref') || el.classList.contains('op-equation')
      || el.classList.contains('op-word-pagebreak') || el.classList.contains('op-word-unsupported-img')
      || el.classList.contains('op-word-chart') || el.classList.contains('op-word-smartart')
      || el.classList.contains('op-word-textbox') || el.classList.contains('op-word-image-frame')
      || el.classList.contains('op-word-float-inline') || el.classList.contains('op-word-video');
    const walk = (node: Node): void => {
      if (found) return;
      if (node.nodeType === Node.TEXT_NODE) {
        lastText = node;
        const len = node.textContent?.length ?? 0;
        if (remaining <= len) {
          found = { node, offset: remaining };
          return;
        }
        remaining -= len;
        return;
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const el = node as HTMLElement;
      if (isIgnored(el)) return;
      if (el.tagName === 'BR') {
        if (!el.classList.contains('op-word-empty-br')) {
          const parent = el.parentNode;
          const idx = parent ? [...parent.childNodes].indexOf(el) : -1;
          if (remaining === 0 && parent && idx >= 0) {
            found = { node: parent, offset: idx };
            return;
          }
          remaining -= 1;
          if (remaining === 0 && parent && idx >= 0) {
            found = { node: parent, offset: idx + 1 };
            return;
          }
        }
        return;
      }
      for (const child of el.childNodes) {
        walk(child);
        if (found) return;
      }
    };
    walk(element);
    if (found) return found;
    if (lastText) return { node: lastText, offset: (lastText as Node).textContent?.length ?? 0 };
    return { node: element, offset: element.childNodes.length };
  }

  private restoreWordDomSelection(sel: { paragraphIndex: number; start: number; end: number; text: string } | null): void {
    if (!sel) return;
    const scroller = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-scroll')
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-workspace');
    const savedScroll = scroller?.scrollTop ?? null;
    this.cdr.markForCheck();
    this.cdr.detectChanges();
    if (scroller && savedScroll !== null) scroller.scrollTop = savedScroll;
    const element = this.findWordParagraphElementForOffset(sel.paragraphIndex, sel.start);
    const selection = window.getSelection();
    if (!element || !selection) return;
    const article = element.closest<HTMLElement>('.op-word-page');
    article?.focus({ preventScroll: true });
    const base = Number(element.getAttribute('data-char-start') ?? 0) || 0;
    const sPt = this.domPointAtOffset(element, sel.start - base);
    const ePt = this.domPointAtOffset(element, sel.end - base);
    if (!sPt || !ePt) return;
    const range = document.createRange();
    range.setStart(sPt.node, sPt.offset);
    range.setEnd(ePt.node, ePt.offset);
    selection.removeAllRanges();
    selection.addRange(range);
    this.wordSelection.set(sel);
  }

  private restoreWordMultiDomSelection(multi: { startParagraph: number; startOffset: number; endParagraph: number; endOffset: number }): void {
    const scroller = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-scroll')
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-workspace');
    const savedScroll = scroller?.scrollTop ?? null;
    this.cdr.markForCheck();
    this.cdr.detectChanges();
    if (scroller && savedScroll !== null) scroller.scrollTop = savedScroll;
    const startEl = this.findWordParagraphElementForOffset(multi.startParagraph, multi.startOffset);
    const endEl = this.findWordParagraphElementForOffset(multi.endParagraph, multi.endOffset);
    const selection = window.getSelection();
    if (!startEl || !endEl || !selection) return;
    const article = startEl.closest<HTMLElement>('.op-word-page');
    article?.focus({ preventScroll: true });
    const sBase = Number(startEl.getAttribute('data-char-start') ?? 0) || 0;
    const eBase = Number(endEl.getAttribute('data-char-start') ?? 0) || 0;
    const sPt = this.domPointAtOffset(startEl, multi.startOffset - sBase);
    const ePt = this.domPointAtOffset(endEl, multi.endOffset - eBase);
    if (!sPt || !ePt) return;
    const range = document.createRange();
    range.setStart(sPt.node, sPt.offset);
    range.setEnd(ePt.node, ePt.offset);
    selection.removeAllRanges();
    selection.addRange(range);
    this.wordMultiSelection.set(multi);
  }

  isRunActive(key: 'bold' | 'italic' | 'underline' | 'strike'): boolean {
    return Boolean(this.selectedWordRun()?.[key]);
  }

  currentWordFont(): string {
    return this.selectedWordRun()?.font
      ?? this.selectedWordParagraph()?.fontFamily
      ?? this.word()?.theme?.font
      ?? 'Calibri';
  }

  currentWordFontSize(): number {
    const runPt = this.selectedWordRun()?.sizePt;
    if (runPt && Number.isFinite(runPt) && runPt > 0) return Math.round(runPt);
    const paragraphPt = this.selectedWordParagraph()?.fontSizePt;
    if (paragraphPt && Number.isFinite(paragraphPt) && paragraphPt > 0) return Math.round(paragraphPt);
    // Text without an explicit size renders at the document CSS size, so the
    // ladder has to start from what the user actually sees (BUG-247).
    const renderedPt = this.renderedWordFontSizePt();
    return Math.round(renderedPt ?? 11);
  }

  /** Font size in points of the run under the DOM selection, or null when unknowable. */
  private renderedWordFontSizePt(): number | null {
    if (typeof window === 'undefined') return null;
    const selection = window.getSelection();
    if (!selection || !selection.rangeCount) return null;
    const node = selection.getRangeAt(0).startContainer;
    const element = node.nodeType === 1 ? node as HTMLElement : node.parentElement;
    if (!element?.closest('.op-word-p[data-paragraph], p[data-cell-block]')) return null;
    const run = (element.closest('span') ?? element) as HTMLElement;
    const px = parseFloat(getComputedStyle(run).fontSize);
    // The renderer converts points with the same 4/3 factor.
    return Number.isFinite(px) && px > 0 ? px / 1.333 : null;
  }

  currentWordColor(): string {
    return this.selectedWordRun()?.color ?? '#000000';
  }

  currentWordHighlight(): string {
    return this.selectedWordRun()?.highlight ?? 'none';
  }

  toggleWordRunProperty(key: 'bold' | 'italic' | 'underline' | 'strike'): void {
    this.applyWordRunFormat({ [key]: !this.isRunActive(key) } as RunFormatInput);
  }

  setWordFont(font: string): void {
    this.applyWordRunFormat({ font });
  }

  setWordFontSize(size: number): void {
    this.applyWordRunFormat({ sizePt: size });
  }

  growWordFont(delta: number, exactPt = false): void {
    const current = this.currentWordFontSize();
    if (exactPt) {
      this.setWordFontSize(Math.max(8, Math.min(72, current + delta)));
      return;
    }
    const ladder = [8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28, 36, 48, 72];
    const next = delta > 0
      ? ladder.find((sz) => sz > current) ?? 72
      : [...ladder].reverse().find((sz) => sz < current) ?? 8;
    this.setWordFontSize(next);
    this.ensureWordFontSizeApplied(next, current);
  }

  /**
   * Grow/shrink must change the paragraph even when the DOM selection was lost
   * by a re-render (the command would otherwise only arm the format for the
   * next keystroke) or when the paragraph has no text run yet (BUG-247).
   */
  private ensureWordFontSizeApplied(next: number, before: number): void {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    const block = word.blocks[index];
    if (block?.kind !== 'paragraph') return;
    const paragraph = block.paragraph;
    if (!paragraph.runs.some((run) => run.text)) {
      paragraph.runs.push({ text: paragraphPlainText(paragraph) });
    }
    const length = Math.max(1, paragraphPlainText(paragraph).length);
    this.pushWordHistory();
    if (applyRunFormat(word, index, 0, length, { sizePt: next })) {
      this.pendingRunFormat.set(null);
      this.afterWordFormatChange();
      const caret = this.wordCaretOffset();
      this.syncDomSelectionCaret('paragraph', index, caret?.paragraphIndex === index ? caret.offset : length);
    }
  }

  setWordColor(color: string): void {
    this.applyWordRunFormat({ color });
  }

  setWordHighlight(value: string): void {
    this.applyWordRunFormat({ highlight: value === 'none' ? '' : value });
  }

  clearWordCharacterFormatting(): void {
    this.flushPendingWordDomSync(false);
    const word = this.word();
    if (!word) return;
    const cellSel = this.activeWordCellParagraph();
    if (cellSel) {
      const blk = word.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (cellP) {
        const range = this.activeWordCellSelection();
        const len = paragraphPlainText(cellP).length;
        const from = range && range.end > range.start ? range.start : 0;
        const to = range && range.end > range.start ? range.end : len;
        if (to > from) {
          this.pushWordHistory();
          applyFormatToParagraph(word, cellP, from, to, { clear: true });
          this.afterWordFormatChange();
        }
      }
      return;
    }
    const prevSel = this.wordSelection();
    const index = prevSel?.paragraphIndex ?? this.selectedParagraph();
    if (index === null) return;
    const range = this.wordRangeFor(index);
    this.pushWordHistory();
    clearRunFormat(word, index, range.start, range.end);
    this.pendingRunFormat.set(null);
    this.afterWordFormatChange();
    if (prevSel) this.restoreWordDomSelection(prevSel);
  }

  clearWordFormatting(): void {
    this.flushPendingWordDomSync(false);
    const word = this.word();
    if (!word) return;
    const cellCaret = this.activeWordCellParagraph();
    if (cellCaret) {
      const cellBlock = word.blocks[cellCaret.blockIndex];
      const cellParagraph = cellBlock?.kind === 'table'
        ? cellBlock.rows[cellCaret.row]?.[cellCaret.cell]?.[cellCaret.paragraphIndex]
        : undefined;
      if (!cellParagraph) return;
      const cellSel = this.activeWordCellSelection();
      const len = paragraphPlainText(cellParagraph).length;
      const from = cellSel && cellSel.end > cellSel.start ? cellSel.start : 0;
      const to = cellSel && cellSel.end > cellSel.start ? cellSel.end : len;
      this.pushWordHistory();
      if (to > from) applyFormatToParagraph(word, cellParagraph, from, to, { clear: true });
      applyParagraphFormatToParagraph(word, cellParagraph, { style: 'Normal' });
      this.afterWordFormatChange();
      return;
    }
    const multi = this.wordMultiSelection();
    if (multi) {
      this.pushWordHistory();
      for (let idx = multi.startParagraph; idx <= multi.endParagraph; idx++) {
        const block = word.blocks[idx];
        if (block?.kind !== 'paragraph') continue;
        const len = paragraphPlainText(block.paragraph).length;
        const from = idx === multi.startParagraph ? Math.min(len, multi.startOffset) : 0;
        const to = idx === multi.endParagraph ? Math.min(len, multi.endOffset) : len;
        if (to > from) clearRunFormat(word, idx, from, to);
        applyParagraphFormat(word, idx, { style: 'Normal' });
      }
      this.afterWordFormatChange();
      this.restoreWordMultiDomSelection(multi);
      return;
    }
    const prevSel = this.wordSelection();
    const index = prevSel?.paragraphIndex ?? this.selectedParagraph();
    if (index === null) return;
    const range = this.wordRangeFor(index);
    this.pushWordHistory();
    clearRunFormat(word, index, range.start, range.end);
    applyParagraphFormat(word, index, { style: 'Normal' });
    this.afterWordFormatChange();
    if (prevSel) this.restoreWordDomSelection(prevSel);
  }

  /** Word's superscript/subscript buttons are toggles on the selected runs. */
  toggleWordVertAlign(kind: 'superscript' | 'subscript'): void {
    const active = this.selectedWordRun()?.vertAlign === kind;
    this.applyWordRunFormat({ vertAlign: active ? '' : kind });
  }

  /** Table Design gallery: header row or banded rows, applied as cell shading. */
  readonly tableStylePreset = signal<WordTableStylePreset>('none');

  /** Word's Table Style Options read from the table's own w:tblLook flags. */
  tableLook(): WordTableLook {
    const index = this.activeWordTable();
    const block = index === null ? null : this.word()?.blocks[index];
    return block?.kind === 'table' ? tableLookOf(block) : DEFAULT_TABLE_LOOK;
  }

  /**
   * Word keeps the six Table Style Options as independent w:tblLook flags, so
   * several can be on at once; each one only gates the region the style paints.
   */
  toggleWordTableOption(flag: 'bandedRows' | 'firstCol' | 'bandedCols' | 'lastRow' | 'lastCol', on: boolean): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    this.pushWordHistory();
    if (!setTableLookFlag(word, blockIndex, flag, on)) return;
    // Repaint even when no gallery entry was picked in this session: the table's
    // own w:tblStyle id resolves back to a preset, so unchecking e.g. Banded Rows
    // removes the shading the document shipped with.
    const block = word.blocks[blockIndex];
    const preset = tableStylePresetOf(block)
      ?? (this.tableStylePreset() === 'none' ? null : this.tableStylePreset());
    if (preset) {
      applyTableStyle(word, blockIndex, preset, {
        accent: word.theme?.accent, accents: word.theme?.accents, font: word.theme?.font,
      }, { keepLook: true });
    }
    this.afterWordFormatChange();
  }

  readonly tableColorPalette = [
    '#4472C4', '#ED7D31', '#A5A5A5', '#FFC000', '#5B9BD5',
    '#70AD47', '#0F6CBD', '#1F4E79', '#9E480E', '#7030A0', '#44546A',
  ];

  applyWordTableColor(accentHex: string): void {
    if (this.wordLocked()) return;
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    this.pushWordHistory();
    const clean = accentHex.startsWith('#') ? accentHex.toUpperCase() : `#${accentHex.toUpperCase()}`;
    word.theme = {
      ...(word.theme ?? { font: 'Calibri' }),
      accent: clean,
      accents: [clean, ...(word.theme?.accents?.slice(1) ?? [])],
    };
    const block = word.blocks[blockIndex];
    const current = (block?.kind === 'table' ? tableStylePresetOf(block) : null)
      ?? (this.tableStylePreset() !== 'none' ? this.tableStylePreset() : 'accentHeader');
    const targetPreset = current === 'tableGrid' || current === 'gridLight' || current === 'none'
      ? 'accentHeader'
      : current;
    if (!applyTableStyle(word, blockIndex, targetPreset, {
      accent: clean, accents: word.theme.accents, font: word.theme.font,
    }, { keepLook: true })) return;
    this.tableStylePreset.set(targetPreset);
    this.afterWordFormatChange();
  }

  applyWordTableStyle(preset: WordTableStylePreset): void {
    if (this.wordLocked()) return;
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    this.pushWordHistory();
    const theme = { accent: word.theme?.accent, accents: word.theme?.accents, font: word.theme?.font };
    if (!applyTableStyle(word, blockIndex, preset, theme)) return;
    this.tableStylePreset.set(preset);
    this.afterWordFormatChange();
  }

  /** Selected cells (drag range) or the cell under the caret. */
  private activeCellRange(): { row: number; cell: number; row2: number; cell2: number } {
    const selection = this.wordCellSelection();
    if (selection && selection.block === this.activeWordTable()) {
      return { row: selection.row, cell: selection.cell, row2: selection.row2, cell2: selection.cell2 };
    }
    const row = this.activeWordTableRow();
    const cell = this.activeWordTableCell();
    return { row, cell, row2: row, cell2: cell };
  }

  tableCellFill(): string {
    const blockIndex = this.activeWordTable();
    const word = this.word();
    if (blockIndex === null || !word) return '#FFFFFF';
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table') return '#FFFFFF';
    return block.cellStyles?.[this.activeWordTableRow()]?.[this.activeWordTableCell()]?.fill ?? '#FFFFFF';
  }

  tableHeaderOn(): boolean {
    const blockIndex = this.activeWordTable();
    const block = blockIndex === null ? null : this.word()?.blocks[blockIndex];
    return block?.kind === 'table' && (block.headerRows ?? 0) > 0;
  }

  applyWordCellShading(hex: string): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    this.pushWordHistory();
    if (!applyTableCellShading(word, blockIndex, this.activeCellRange(), hex)) return;
    this.afterWordFormatChange();
  }

  private activeTableCellElement(): HTMLElement | null {
    const block = this.activeWordTable();
    if (block === null) return null;
    const row = this.activeWordTableRow();
    const cell = this.activeWordTableCell();
    return (this.hostRef.nativeElement.querySelector(
      `[data-cell-block="${block}"][data-cell-row="${row}"][data-cell-col="${cell}"]`,
    ) ?? this.hostRef.nativeElement.querySelector(
      `[data-cell-row="${row}"][data-cell-col="${cell}"]`,
    )) as HTMLElement | null;
  }

  tableRowHeightIn(): number {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return 0;
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table') return 0;
    const stored = block.rowHeights?.[this.activeWordTableRow()];
    // Word's Height field shows the row's configured height; the default single-line
    // row is 20 px (0.208") when w:trHeight is absent.
    const height = stored && stored > 0 ? stored : 20;
    return Math.round((height / 96) * 1000) / 1000;
  }

  tableColumnWidthIn(): number {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return 0;
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table') return 0;
    const cell = this.activeWordTableCell();
    const measured = this.activeTableCellElement()?.getBoundingClientRect().width;
    const width = block.colWidthsPx?.[cell]
      ?? measured
      ?? (block.grid?.[cell] !== undefined ? (block.tableWidthPx ?? 660) * (block.grid[cell] / 100) : 0);
    return Math.round((width / 96) * 1000) / 1000;
  }

  commitTableRowHeight(raw: string): void {
    const inches = Number(String(raw).replace(',', '.'));
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!Number.isFinite(inches) || !word || blockIndex === null) return;
    this.pushWordHistory();
    if (!setTableRowHeightPx(word, blockIndex, this.activeWordTableRow(), inches * 96)) return;
    this.afterWordFormatChange();
  }

  commitTableColumnWidth(raw: string): void {
    const inches = Number(String(raw).replace(',', '.'));
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!Number.isFinite(inches) || !word || blockIndex === null) return;
    this.pushWordHistory();
    if (!setTableColumnWidthPx(word, blockIndex, this.activeWordTableCell(), inches * 96)) return;
    this.afterWordFormatChange();
  }

  selectTablePart(part: 'row' | 'column' | 'table'): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table') return;
    const rows = block.rows.length;
    const cells = Math.max(1, ...block.rows.map((row) => row.length));
    const row = this.activeWordTableRow();
    const cell = this.activeWordTableCell();
    const range = part === 'row' ? { row, cell: 0, row2: row, cell2: cells - 1 }
      : part === 'column' ? { row: 0, cell, row2: rows - 1, cell2: cell }
        : { row: 0, cell: 0, row2: rows - 1, cell2: cells - 1 };
    this.wordCellSelection.set({ block: blockIndex, ...range });
    this.wordRenderKey.update((value) => value + 1);
  }

  setWordTableHeaderRow(on: boolean): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    this.pushWordHistory();
    if (!setTableHeaderRow(word, blockIndex, on)) return;
    this.afterWordFormatChange();
  }

  readonly tableStyleGallery = [
    ...(WORD_RIBBON.find((tab) => tab.id === 'table')
      ?.groups.find((group) => group.id === 'tableStyle')?.items ?? []),
    ...TABLE_STYLE_MORE_ITEMS,
  ];

  readonly pictureStyleOptions = PICTURE_STYLE_CATALOG.map((preset) => ({
    value: preset.id,
    kind: preset.kind,
    geom: preset.geom,
    labelKey: preset.labelKey,
  }));

  readonly specialIndentOptions: Array<{ value: 'none' | 'firstLine' | 'hanging'; labelKey: string }> = [
    { value: 'none', labelKey: 'office.word.specialIndent.none' },
    { value: 'firstLine', labelKey: 'office.word.specialIndent.firstLine' },
    { value: 'hanging', labelKey: 'office.word.specialIndent.hanging' },
  ];

  /** Border painter across the selected cell range (Word's Table Design pen). */
  readonly borderPen = signal<{ edge: 'top' | 'left' | 'bottom' | 'right' | 'tl2br' | 'tr2bl'; line: 'thin' | 'medium' | 'thick' | 'double' | 'none' } | null>(null);
  private penLastCell = '';

  /** Clicking an edge turns the pen on for that edge (drag paints cell by cell). */
  toggleTableCellBorder(edge: 'top' | 'left' | 'bottom' | 'right' | 'tl2br' | 'tr2bl'): void {
    const current = this.borderPen();
    if (current?.edge === edge) {
      this.borderPen.set(null);
      return;
    }
    this.borderPen.set({ edge, line: current?.line ?? 'thin' });
    this.penLastCell = '';
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    this.paintPenCell(blockIndex, this.activeWordTableRow(), this.activeWordTableCell());
  }

  setBorderPenLine(line: 'thin' | 'medium' | 'thick' | 'double' | 'none'): void {
    const current = this.borderPen();
    if (current) this.borderPen.set({ ...current, line });
  }

  /** Paints the pen's edge on one cell (called on mousedown and while dragging). */
  paintPenCell(blockIndex: number, row: number, cell: number): void {
    const pen = this.borderPen();
    const word = this.word();
    if (!pen || !word) return;
    const key = `${blockIndex}:${row}:${cell}:${pen.edge}:${pen.line}`;
    if (key === this.penLastCell) return;
    this.penLastCell = key;
    this.pushWordHistory();
    const on = pen.line !== 'none';
    const size = pen.line === 'thick' ? 24 : pen.line === 'medium' ? 12 : pen.line === 'double' ? 6 : 4;
    const widthPx = pen.line === 'thick' ? 3 : pen.line === 'medium' ? 2 : 1;
    applyTableCellBorder(word, blockIndex, { row, cell, row2: row, cell2: cell }, pen.edge, on, size, widthPx,
      pen.line === 'double' ? 'double' : 'single');
    this.afterWordFormatChange();
  }

  clearTableCellBorders(): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    const range = this.activeCellRange();
    this.pushWordHistory();
    for (const edge of ['top', 'left', 'bottom', 'right'] as const) {
      applyTableCellBorder(word, blockIndex, range, edge, false);
    }
    this.afterWordFormatChange();
  }

  /** Word remembers the last Change Case choice and reuses it on the main button. */
  readonly lastCaseMode = signal<'upper' | 'lower' | 'sentence' | 'capitalize' | 'toggle'>('sentence');

  /** Word's Change Case rewrites the characters (not a display-only transform). */
  changeWordCase(mode: 'upper' | 'lower' | 'sentence' | 'capitalize' | 'toggle'): void {
    this.flushPendingWordDomSync(false);
    const word = this.word();
    if (!word) return;
    const cellCaret = this.activeWordCellParagraph();
    if (cellCaret) {
      const cellBlock = word.blocks[cellCaret.blockIndex];
      const cellParagraph = cellBlock?.kind === 'table'
        ? cellBlock.rows[cellCaret.row]?.[cellCaret.cell]?.[cellCaret.paragraphIndex]
        : undefined;
      if (!cellParagraph) return;
      const plain = paragraphPlainText(cellParagraph);
      const cellSel = this.activeWordCellSelection();
      const from = cellSel && cellSel.end > cellSel.start ? cellSel.start : 0;
      const to = cellSel && cellSel.end > cellSel.start ? cellSel.end : plain.length;
      const source = plain.slice(from, to);
      if (!source) return;
      const next = this.applyCase(source, mode);
      if (next === source) return;
      this.lastCaseMode.set(mode);
      this.pushWordHistory();
      replaceRangeInParagraph(word, cellParagraph, from, to, next);
      this.afterWordFormatChange();
      return;
    }
    const multi = this.wordMultiSelection();
    if (multi) {
      let changed = false;
      this.pushWordHistory();
      for (let idx = multi.startParagraph; idx <= multi.endParagraph; idx++) {
        const block = word.blocks[idx];
        if (block?.kind !== 'paragraph') continue;
        const plain = paragraphPlainText(block.paragraph);
        const from = idx === multi.startParagraph ? Math.min(plain.length, multi.startOffset) : 0;
        const to = idx === multi.endParagraph ? Math.min(plain.length, multi.endOffset) : plain.length;
        const source = plain.slice(from, to);
        const next = source ? this.applyCase(source, mode) : '';
        if (next && next !== source && replaceParagraphRange(word, idx, from, to, next)) changed = true;
      }
      if (!changed) return;
      this.lastCaseMode.set(mode);
      this.afterWordFormatChange();
      this.restoreWordMultiDomSelection(multi);
      return;
    }
    const prevSel = this.wordSelection();
    const index = prevSel?.paragraphIndex ?? this.selectedParagraph();
    if (index === null) return;
    const block = word.blocks[index];
    if (block?.kind !== 'paragraph') return;
    const range = this.wordRangeFor(index);
    const source = paragraphPlainText(block.paragraph).slice(range.start, range.end);
    if (!source) return;
    const next = this.applyCase(source, mode);
    if (next === source) return;
    this.lastCaseMode.set(mode);
    this.pushWordHistory();
    replaceParagraphRange(word, index, range.start, range.end, next);
    this.afterWordFormatChange();
    if (prevSel) this.restoreWordDomSelection({ ...prevSel, text: next });
  }

  private applyCase(text: string, mode: 'upper' | 'lower' | 'sentence' | 'capitalize' | 'toggle'): string {
    if (mode === 'upper') return text.toLocaleUpperCase('vi');
    if (mode === 'lower') return text.toLocaleLowerCase('vi');
    if (mode === 'toggle') {
      // Word's tOGGLE cASE: flip every letter and leave the rest alone.
      return text.replace(/\p{L}/gu, (letter) => {
        const upper = letter.toLocaleUpperCase('vi');
        return letter === upper ? letter.toLocaleLowerCase('vi') : upper;
      });
    }
    const lower = text.toLocaleLowerCase('vi');
    if (mode === 'capitalize') return lower.replace(/(^|\s)(\p{L})/gu, (_match, space: string, letter: string) => space + letter.toLocaleUpperCase('vi'));
    // Sentence case: capitalise after a full stop, lower the rest.
    return lower.replace(/(^\s*[a-zà-ỹ])|([.!?]\s+[a-zà-ỹ])/gu,
      (match) => match.toLocaleUpperCase('vi'));
  }

  async copyWordText(): Promise<void> {
    const text = this.selectedWordText();
    if (!text) return;
    const html = this.selectionHtml();
    // The pane is the app's own clipboard history: it keeps the entry even when
    // the browser refuses the OS clipboard write.
    this.pushClipboardHistory(text, html);
    try {
      if (typeof ClipboardItem !== 'undefined' && navigator.clipboard.write) {
        await navigator.clipboard.write([new ClipboardItem({
          'text/plain': new Blob([text], { type: 'text/plain' }),
          'text/html': new Blob([html], { type: 'text/html' }),
        })]);
      } else {
        await navigator.clipboard.writeText(text);
      }
      this.wordClipboardStatus.set('ok');
    } catch {
      this.wordClipboardStatus.set('error');
    }
  }

  async cutWordText(): Promise<void> {
    const word = this.word();
    if (!word) return;
    const text = this.selectedWordText();
    if (!text) return;
    const html = this.selectionHtml();
    this.pushClipboardHistory(text, html);
    try {
      if (typeof ClipboardItem !== 'undefined' && navigator.clipboard.write) {
        await navigator.clipboard.write([new ClipboardItem({
          'text/plain': new Blob([text], { type: 'text/plain' }),
          'text/html': new Blob([html], { type: 'text/html' }),
        })]);
      } else {
        await navigator.clipboard.writeText(text);
      }
    } catch {
      this.wordClipboardStatus.set('error');
      return;
    }
    const cellSel = this.activeWordCellSelection();
    if (cellSel && cellSel.end > cellSel.start) {
      const blk = word.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (cellP) {
        this.pushWordHistory();
        replaceRangeInParagraph(word, cellP, cellSel.start, cellSel.end, '');
        this.activeWordCellSelection.set(null);
        this.afterWordFormatChange();
        this.wordClipboardStatus.set('ok');
        return;
      }
    }
    if (this.wordMultiSelection()) {
      this.deleteWordMultiSelection();
      this.wordClipboardStatus.set('ok');
      return;
    }
    const index = this.selectedParagraph();
    if (index === null) return;
    const range = this.wordRangeFor(index);
    this.pushWordHistory();
    replaceParagraphRange(word, index, range.start, range.end, '');
    this.wordSelection.set(null);
    this.afterWordFormatChange();
    this.wordClipboardStatus.set('ok');
  }

  async pasteWordText(mode: 'default' | 'plain' | 'keep' = 'default'): Promise<void> {
    const word = this.word();
    if (!word) return;
    let html = '';
    let text = '';
    if (mode !== 'plain' && navigator.clipboard?.read) {
      try {
        const items = await navigator.clipboard.read();
        for (const item of items) {
          if (!html && item.types.includes('text/html')) {
            html = await (await item.getType('text/html')).text();
          }
          if (!text && item.types.includes('text/plain')) {
            text = await (await item.getType('text/plain')).text();
          }
        }
      } catch { /* fall through to readText / internal clipboard history */ }
    }
    if (!text) {
      try {
        text = (await navigator.clipboard?.readText()) ?? '';
      } catch {
        text = '';
      }
    }
    if (!text && !html) {
      const cached = this.clipboardHistory()[0];
      if (!cached) {
        this.wordClipboardStatus.set('error');
        return;
      }
      text = cached.text;
      html = mode === 'plain' ? '' : cached.html;
    }
    void this.pastePayloadIntoWord(mode === 'plain' ? '' : html, text);
    this.wordClipboardStatus.set('ok');
  }

  copyWordFormat(): void {
    const word = this.word();
    if (!word) return;
    const cellCaret = this.activeWordCellParagraph();
    const cellBlk = cellCaret ? word.blocks[cellCaret.blockIndex] : undefined;
    const cellParagraph = cellCaret && cellBlk?.kind === 'table'
      ? cellBlk.rows[cellCaret.row]?.[cellCaret.cell]?.[cellCaret.paragraphIndex]
      : undefined;
    const index = this.selectedParagraph();
    const block = index === null ? null : word.blocks[index];
    const sourceParagraph = cellParagraph ?? (block?.kind === 'paragraph' ? block.paragraph : undefined);
    if (!sourceParagraph) return;
    const run = this.selectedWordRun();
    this.wordPainter.set({
      sourceIndex: index ?? 0,
      paragraph: {
        align: sourceParagraph.align ?? 'left',
        indent: sourceParagraph.indent ?? 0,
        lineSpacing: sourceParagraph.lineSpacing ?? 1,
        style: sourceParagraph.style as WordStyle | undefined,
      },
      run: {
        bold: run?.bold, italic: run?.italic, underline: run?.underline, strike: run?.strike,
        dstrike: run?.dstrike, caps: run?.caps, smallCaps: run?.smallCaps, vertAlign: run?.vertAlign,
        font: run?.font, sizePt: run?.sizePt, color: run?.color, highlight: run?.highlight, shading: run?.shading,
      },
    });
  }

  private applyWordPainter(index: number): void {
    const painter = this.wordPainter();
    const word = this.word();
    this.wordPainter.set(null);
    if (!painter || !word) return;
    const cellCaret = this.activeWordCellParagraph();
    if (cellCaret) {
      const cellBlk = word.blocks[cellCaret.blockIndex];
      const cellP = cellBlk?.kind === 'table' ? cellBlk.rows[cellCaret.row]?.[cellCaret.cell]?.[cellCaret.paragraphIndex] : undefined;
      if (cellP) {
        const cellSel = this.activeWordCellSelection();
        const len = paragraphPlainText(cellP).length;
        const from = cellSel && cellSel.end > cellSel.start ? cellSel.start : 0;
        const to = cellSel && cellSel.end > cellSel.start ? cellSel.end : len;
        this.pushWordHistory();
        applyParagraphFormatToParagraph(word, cellP, painter.paragraph);
        applyFormatToParagraph(word, cellP, from, to, painter.run);
        this.afterWordFormatChange();
        return;
      }
    }
    const block = word.blocks[index];
    if (!block || block.kind !== 'paragraph') return;
    this.pushWordHistory();
    applyParagraphFormat(word, index, painter.paragraph);
    const length = paragraphPlainText(block.paragraph).length;
    applyRunFormat(word, index, 0, length, painter.run);
    this.selectedParagraph.set(index);
    this.wordSelection.set(null);
    this.afterWordFormatChange();
  }

  private wordCaretFocusedInParagraph(): boolean {
    const sel = window.getSelection();
    if (!sel || !sel.rangeCount || !sel.isCollapsed) return false;
    const active = document.activeElement as HTMLElement | null;
    if (!active?.isContentEditable) return false;
    const node = sel.getRangeAt(0).startContainer;
    const el = node.nodeType === 1 ? node as HTMLElement : node.parentElement;
    return Boolean(el?.closest('.op-word-p[data-paragraph], p[data-cell-block]'));
  }

  private setPendingRunFormat(input: RunFormatInput): void {
    if (input.clear) {
      this.pendingRunFormat.set({ clear: true });
      return;
    }
    const prev = this.pendingRunFormat();
    this.pendingRunFormat.set({ ...(prev?.clear ? {} : (prev ?? {})), ...input });
  }

  private applyWordRunFormat(input: RunFormatInput): void {
    if (this.wordLocked()) return;
    this.flushPendingWordDomSync(false);
    const word = this.word();
    if (!word) return;
    const cellSel = this.activeWordCellParagraph();
    if (cellSel) {
      const blk = word.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (cellP) {
        const range = this.activeWordCellSelection();
        const len = paragraphPlainText(cellP).length;
        const from = range && range.end > range.start ? range.start : 0;
        const to = range && range.end > range.start ? range.end : len;
        if (!range || range.end <= range.start || to === from) {
          this.setPendingRunFormat(input);
          return;
        }
        this.pushWordHistory();
        if (applyFormatToParagraph(word, cellP, from, to, input)) {
          this.afterWordFormatChange();
        }
      }
      return;
    }
    const cellRange = this.wordCellSelection();
    if (cellRange) {
      const cellBlock = word.blocks[cellRange.block];
      if (cellBlock?.kind === 'table') {
        const rowStart = Math.min(cellRange.row, cellRange.row2);
        const rowEnd = Math.max(cellRange.row, cellRange.row2);
        const colStart = Math.min(cellRange.cell, cellRange.cell2);
        const colEnd = Math.max(cellRange.cell, cellRange.cell2);
        this.pushWordHistory();
        let changed = false;
        for (let row = rowStart; row <= rowEnd; row++) {
          for (let cell = colStart; cell <= colEnd; cell++) {
            for (const paragraph of cellBlock.rows[row]?.[cell] ?? []) {
              const len = paragraphPlainText(paragraph).length;
              if (len && applyFormatToParagraph(word, paragraph, 0, len, input)) changed = true;
            }
          }
        }
        if (changed) this.afterWordFormatChange();
        return;
      }
    }
    const multi = this.wordMultiSelection();
    if (multi) {
      let changed = false;
      this.pushWordHistory();
      for (let idx = multi.startParagraph; idx <= multi.endParagraph; idx++) {
        const block = word.blocks[idx];
        if (block?.kind !== 'paragraph') continue;
        const len = paragraphPlainText(block.paragraph).length;
        const from = idx === multi.startParagraph ? Math.min(len, multi.startOffset) : 0;
        const to = idx === multi.endParagraph ? Math.min(len, multi.endOffset) : len;
        if (to > from && applyRunFormat(word, idx, from, to, input)) changed = true;
      }
      if (!changed) return;
      this.afterWordFormatChange();
      this.restoreWordMultiDomSelection(multi);
      return;
    }
    const prevSel = this.wordSelection();
    const index = prevSel?.paragraphIndex ?? this.selectedParagraph();
    if (index === null) return;
    if (!prevSel && this.wordCaretFocusedInParagraph()) {
      this.setPendingRunFormat(input);
      return;
    }
    const range = this.wordRangeFor(index);
    if (range.start === range.end) {
      this.setPendingRunFormat(input);
      return;
    }
    this.pushWordHistory();
    if (!applyRunFormat(word, index, range.start, range.end, input)) return;
    this.afterWordFormatChange();
    if (prevSel) this.restoreWordDomSelection(prevSel);
  }

  private wordRangeFor(index: number): { start: number; end: number } {
    const selection = this.wordSelection();
    if (selection && selection.paragraphIndex === index && selection.end > selection.start) {
      return { start: selection.start, end: selection.end };
    }
    const block = this.word()?.blocks[index];
    return {
      start: 0,
      end: block?.kind === 'paragraph' ? paragraphPlainText(block.paragraph).length : 0,
    };
  }

  private selectedWordText(): string {
    const word = this.word();
    const cellSel = this.activeWordCellSelection();
    if (cellSel && word) {
      const blk = word.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (cellP) {
        const full = paragraphPlainText(cellP);
        return cellSel.end > cellSel.start ? full.slice(cellSel.start, cellSel.end) : full;
      }
    }
    const multi = this.wordMultiSelection();
    if (multi && word) {
      const parts: string[] = [];
      for (let i = multi.startParagraph; i <= multi.endParagraph; i++) {
        const blk = word.blocks[i];
        if (blk?.kind === 'paragraph') {
          const full = paragraphPlainText(blk.paragraph);
          const from = i === multi.startParagraph ? Math.min(full.length, multi.startOffset) : 0;
          const to = i === multi.endParagraph ? Math.min(full.length, multi.endOffset) : full.length;
          parts.push(full.slice(from, to));
        } else if (blk?.kind === 'table') {
          parts.push(blk.rows.map((r) => r.map((c) => c.map(paragraphPlainText).join(' ')).join('\t')).join('\n'));
        }
      }
      return parts.join('\n');
    }
    const selection = this.wordSelection();
    if (selection?.text) return selection.text;
    const index = this.selectedParagraph();
    const block = index === null ? null : word?.blocks[index];
    return block?.kind === 'paragraph' ? paragraphPlainText(block.paragraph) : '';
  }

  updateFindQuery(value: string): void {
    this.findQuery.set(value);
    this.findIndex.set(0);
    const first = this.wordFindMatches()[0];
    if (first) this.selectParagraph(first.blockIndex);
  }

  /** Word's Navigation pane search box feeds the same document search as Ctrl+F. */
  onNavSearchInput(value: string): void {
    this.updateFindQuery(value);
    if (this.navTab() === 'headings' && value.trim()) this.navTab.set('find');
  }

  /** Office glyphs used by the shell itself (close, search, chevrons). */
  uiIcon(name: string): SafeHtml {
    const key = `ui:${name}`;
    const cached = this.iconHtmlCache.get(key);
    if (cached) return cached;
    const crisp = EXCEL_UI_ICONS[name] ?? WORD_UI_ICONS[name];
    const body = OFFICE_ICON_SVG[name];
    const html = this.sanitizer.bypassSecurityTrustHtml(
      crisp
        ? `<svg viewBox="${crisp.box}" fill="currentColor" aria-hidden="true">${crisp.body}</svg>`
        : body ? `<svg viewBox="0 0 20 20" aria-hidden="true">${body}</svg>` : '',
    );
    this.iconHtmlCache.set(key, html);
    return html;
  }

  /** Split-button caret menu (Paste / Find / Replace / Select). */
  readonly caretMenu = signal<{ id: string; x: number; y: number } | null>(null);

  /** Word's Clipboard and Styles panes (opened from the group dialog launchers). */
  readonly clipboardPaneOpen = signal(false);
  readonly stylesPaneOpen = signal(false);
  readonly clipboardHistory = signal<Array<{ text: string; html: string; at: number }>>([]);

  private pushClipboardHistory(text: string, html: string): void {
    const trimmed = text.trim();
    if (!trimmed) return;
    this.clipboardHistory.update((items) => [{ text: trimmed, html, at: Date.now() }, ...items.filter((item) => item.text !== trimmed)].slice(0, 10));
  }

  /** Rich preview of a clipboard entry (strict allowlist sanitizer over HTML). */
  clipboardPreview(entry: { html: string }): SafeHtml {
    if (!entry.html) return '';
    const parsed = new DOMParser().parseFromString(entry.html, 'text/html');
    const allowedTags = new Set(['p', 'br', 'strong', 'b', 'em', 'i', 'u', 's', 'del', 'sub', 'sup', 'span']);
    const rebuild = (node: Node): string => {
      if (node.nodeType === Node.TEXT_NODE) return escapeHtmlAttr(node.textContent ?? '');
      if (node.nodeType !== Node.ELEMENT_NODE) return '';
      const el = node as HTMLElement;
      const tag = el.tagName.toLowerCase();
      if (tag === 'script' || tag === 'style' || tag === 'iframe' || tag === 'object' || tag === 'embed' || tag === 'svg' || tag === 'img' || tag === 'a') {
        return tag === 'a' ? [...el.childNodes].map(rebuild).join('') : '';
      }
      if (tag === 'br') return '<br>';
      const inner = [...el.childNodes].map(rebuild).join('');
      if (!allowedTags.has(tag)) return inner;
      if (tag === 'span') {
        const styles: string[] = [];
        const color = sanitizeCssColor(el.style.color);
        if (color) styles.push(`color:${color}`);
        const font = sanitizeCssFont(el.style.fontFamily?.replace(/['"]/g, '').split(',')[0]);
        if (font) styles.push(`font-family:'${font}'`);
        if (el.style.fontSize && /^\d+(?:\.\d+)?px$/.test(el.style.fontSize.trim())) {
          styles.push(`font-size:${el.style.fontSize.trim()}`);
        }
        const bg = sanitizeCssColor(el.style.backgroundColor);
        if (bg) styles.push(`background-color:${bg}`);
        return styles.length ? `<span style="${escapeHtmlAttr(styles.join(';'))}">${inner}</span>` : inner;
      }
      return `<${tag}>${inner}</${tag}>`;
    };
    return this.sanitizer.bypassSecurityTrustHtml([...parsed.body.childNodes].map(rebuild).join(''));
  }

  clearClipboardHistory(): void {
    this.clipboardHistory.set([]);
  }

  async pasteClipboardEntry(text: string): Promise<void> {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    const paragraph = word.blocks[index];
    if (paragraph?.kind !== 'paragraph') return;
    const selection = this.wordSelection();
    const length = paragraphPlainText(paragraph.paragraph).length;
    const start = selection?.paragraphIndex === index ? selection.end : length;
    this.pushWordHistory();
    replaceParagraphRange(word, index, start, start, text);
    this.afterWordFormatChange();
    this.wordClipboardStatus.set('ok');
  }

  /** Word's "Keep Source Formatting" paste: rebuilds runs from the stored HTML. */
  pasteClipboardFormatted(entry: { text: string; html: string }): void {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    const paragraph = word.blocks[index];
    if (paragraph?.kind !== 'paragraph') return;
    const runs = this.runsFromHtml(entry.html);
    if (!runs.length) {
      void this.pasteClipboardEntry(entry.text);
      return;
    }
    const selection = this.wordSelection();
    const length = paragraphPlainText(paragraph.paragraph).length;
    const start = selection?.paragraphIndex === index ? selection.end : length;
    this.pushWordHistory();
    insertFormattedRuns(word, index, start, runs);
    this.afterWordFormatChange();
    this.wordClipboardStatus.set('ok');
  }

  /** HTML → run mapping (bold/italic/underline/strike/sub/sup/link/colour/font/size/highlight). */
  private runsFromHtml(html: string): WordRun[] {
    if (!html) return [];
    const parsed = new DOMParser().parseFromString(html, 'text/html');
    return this.extractRunsFromDomNode(parsed.body);
  }

  private extractRunsFromDomNode(root: Node): WordRun[] {
    const runs: WordRun[] = [];
    type Format = {
      bold?: boolean; italic?: boolean; underline?: boolean; strike?: boolean;
      vertAlign?: 'superscript' | 'subscript'; link?: string;
      color?: string; font?: string; sizePt?: number; highlight?: string;
    };
    const walk = (node: Node, format: Format): void => {
      if (node.nodeType === Node.TEXT_NODE) {
        const text = node.textContent ?? '';
        if (text) runs.push({ text, ...format });
        return;
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const element = node as HTMLElement;
      const tag = element.tagName.toLowerCase();
      if (tag === 'script' || tag === 'style') return;
      if (tag === 'br') {
        runs.push({ text: '\n', ...format });
        return;
      }
      const decoration = element.style.textDecoration || '';
      const vertStyle = element.style.verticalAlign;
      const next: Format = {
        bold: format.bold || tag === 'b' || tag === 'strong'
          || element.style.fontWeight === '700' || element.style.fontWeight === 'bold',
        italic: format.italic || tag === 'i' || tag === 'em' || element.style.fontStyle === 'italic',
        underline: format.underline || tag === 'u' || decoration.includes('underline'),
        strike: format.strike || tag === 's' || tag === 'del' || tag === 'strike' || decoration.includes('line-through'),
        vertAlign: tag === 'sup' || vertStyle === 'super'
          ? 'superscript'
          : tag === 'sub' || vertStyle === 'sub'
            ? 'subscript'
            : format.vertAlign,
        link: tag === 'a' ? (sanitizeLinkUrl(element.getAttribute('href')) ?? format.link) : format.link,
      };
      const colour = sanitizeCssColor(element.style.color) ?? format.color;
      const rawFont = (element.style.fontFamily || '').replace(/['"]/g, '').split(',')[0].trim();
      const font = sanitizeCssFont(rawFont) ?? format.font;
      const sizeStr = element.style.fontSize?.trim() ?? '';
      let sizePt = format.sizePt;
      if (sizeStr.endsWith('pt')) sizePt = Math.round(Number.parseFloat(sizeStr) * 2) / 2;
      else if (sizeStr.endsWith('px')) sizePt = Math.round((Number.parseFloat(sizeStr) / 1.333) * 2) / 2;
      const background = element.style.backgroundColor || undefined;
      const highlight = (background ? this.highlightName(background) : undefined) ?? format.highlight;
      for (const child of [...element.childNodes]) {
        walk(child, {
          ...next,
          ...(colour ? { color: colour } : {}),
          ...(font ? { font } : {}),
          ...(sizePt && Number.isFinite(sizePt) ? { sizePt } : {}),
          ...(highlight ? { highlight } : {}),
        });
      }
    };
    walk(root, {});
    return runs;
  }

  private parseHtmlPasteBlocks(
    html: string,
  ): Array<{ kind: 'paragraph'; runs: WordRun[]; headingLevel?: number; listType?: 'bullet' | 'number' } | { kind: 'table'; rows: WordRun[][][] }> {
    const parsed = new DOMParser().parseFromString(html, 'text/html');
    const blocks: Array<{ kind: 'paragraph'; runs: WordRun[]; headingLevel?: number; listType?: 'bullet' | 'number' } | { kind: 'table'; rows: WordRun[][][] }> = [];
    const blockTags = new Set(['p', 'div', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'blockquote', 'pre']);
    const visit = (node: Node, listType?: 'bullet' | 'number'): void => {
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const el = node as HTMLElement;
      const tag = el.tagName.toLowerCase();
      if (tag === 'script' || tag === 'style') return;
      if (tag === 'table') {
        const rows = [...el.querySelectorAll('tr')].map((tr) =>
          [...tr.querySelectorAll('th, td')].map((cell) => {
            const runs = this.extractRunsFromDomNode(cell);
            return runs.length ? runs : [{ text: '' }];
          }));
        if (rows.length) blocks.push({ kind: 'table', rows });
        return;
      }
      if (tag === 'ul') {
        for (const child of el.children) visit(child, 'bullet');
        return;
      }
      if (tag === 'ol') {
        for (const child of el.children) visit(child, 'number');
        return;
      }
      if (tag === 'li') {
        const runs = this.extractRunsFromDomNode(el);
        blocks.push({ kind: 'paragraph', runs: runs.length ? runs : [{ text: '' }], listType: listType ?? 'bullet' });
        return;
      }
      if (blockTags.has(tag)) {
        const hasChildBlocks = [...el.children].some((c) => {
          const ct = c.tagName.toLowerCase();
          return blockTags.has(ct) || ct === 'ul' || ct === 'ol' || ct === 'table';
        });
        if (hasChildBlocks) {
          for (const child of el.children) visit(child, listType);
          return;
        }
        const hMatch = /^h([1-6])$/.exec(tag);
        const runs = this.extractRunsFromDomNode(el);
        blocks.push({
          kind: 'paragraph',
          runs: runs.length ? runs : [{ text: '' }],
          ...(hMatch ? { headingLevel: Number(hMatch[1]) } : {}),
        });
        return;
      }
      for (const child of el.children) visit(child, listType);
    };
    visit(parsed.body);
    return blocks;
  }

  /** HTML for the current selection, built from the selected runs' formatting. */
  private selectionHtml(): string {
    const word = this.word();
    if (!word) return '';
    const highlightColours: Record<string, string> = {
      yellow: '#fef08a', green: '#bbf7d0', cyan: '#bae6fd', magenta: '#fbcfe8', red: '#fecaca', blue: '#bfdbfe',
    };
    const renderParagraphSlice = (paragraph: WordParagraph, startOffset: number, endOffset: number): string => {
      const parts: string[] = [];
      let offset = 0;
      for (const run of paragraph.runs) {
        const text = run.text ?? '';
        if (!text) continue;
        const start = offset;
        const end = offset + text.length;
        offset = end;
        const from = Math.max(start, startOffset);
        const to = Math.min(end, endOffset);
        if (to <= from) continue;
        let html = this.escapeHtml(text.slice(from - start, to - start)).replace(/\n/g, '<br>');
        if (run.underline) html = `<u>${html}</u>`;
        if (run.italic) html = `<em>${html}</em>`;
        if (run.bold) html = `<strong>${html}</strong>`;
        const styles: string[] = [];
        const safeColor = sanitizeCssColor(run.color);
        if (safeColor) styles.push(`color:${safeColor}`);
        const safeFont = sanitizeCssFont(run.font);
        if (safeFont) styles.push(`font-family:'${safeFont}'`);
        if (run.sizePt && Number.isFinite(run.sizePt) && run.sizePt > 0 && run.sizePt < 500) {
          styles.push(`font-size:${(run.sizePt * 1.333).toFixed(1)}px`);
        }
        if (run.highlight) {
          const safeBg = highlightColours[run.highlight] ?? sanitizeCssColor(run.highlight);
          if (safeBg) styles.push(`background-color:${safeBg}`);
        }
        if (styles.length) html = `<span style="${this.escapeHtml(styles.join(';'))}">${html}</span>`;
        parts.push(html);
      }
      return `<p>${parts.join('')}</p>`;
    };
    const cellSel = this.activeWordCellSelection();
    if (cellSel) {
      const blk = word.blocks[cellSel.blockIndex];
      const cellP = blk?.kind === 'table' ? blk.rows[cellSel.row]?.[cellSel.cell]?.[cellSel.paragraphIndex] : undefined;
      if (!cellP) return '';
      const len = paragraphPlainText(cellP).length;
      const from = cellSel.end > cellSel.start ? cellSel.start : 0;
      const to = cellSel.end > cellSel.start ? cellSel.end : len;
      return renderParagraphSlice(cellP, from, to);
    }
    const multi = this.wordMultiSelection();
    if (multi) {
      const blocksHtml: string[] = [];
      for (let i = multi.startParagraph; i <= multi.endParagraph; i++) {
        const blk = word.blocks[i];
        if (blk?.kind !== 'paragraph') continue;
        const len = paragraphPlainText(blk.paragraph).length;
        const from = i === multi.startParagraph ? Math.min(len, multi.startOffset) : 0;
        const to = i === multi.endParagraph ? Math.min(len, multi.endOffset) : len;
        blocksHtml.push(renderParagraphSlice(blk.paragraph, from, to));
      }
      return blocksHtml.join('');
    }
    const index = this.selectedParagraph();
    const block = index === null ? null : word.blocks[index];
    if (index === null || !block || block.kind !== 'paragraph') return '';
    const range = this.wordRangeFor(index);
    return renderParagraphSlice(block.paragraph, range.start, range.end);
  }

  private escapeHtml(value: string): string {
    return escapeHtmlAttr(value);
  }

  /** Word's highlight names for the palette we write into the clipboard HTML. */
  private highlightName(background: string): string | undefined {
    const palette: Record<string, string> = {
      'rgba(254, 240, 138, 1)': 'yellow', 'rgba(187, 247, 208, 1)': 'green', 'rgba(186, 230, 253, 1)': 'cyan',
      'rgba(251, 207, 232, 1)': 'magenta', 'rgba(254, 202, 202, 1)': 'red', 'rgba(191, 219, 254, 1)': 'blue',
    };
    const value = background.replace(/\s+/g, ' ');
    return palette[value] ?? palette[value.replace(/^rgb\((\d+), (\d+), (\d+)\)$/, 'rgba($1, $2, $3, 1)')];
  }

  openRibbonCaret(id: string, event?: MouseEvent): void {
    event?.stopPropagation();
    if (this.caretMenu()?.id === id) {
      this.caretMenu.set(null);
      return;
    }
    const target = event ? event.currentTarget as HTMLElement : document.querySelector<HTMLElement>(`[data-id="${id}"]`);
    if (!target) return;
    const rect = target.getBoundingClientRect();
    this.ribbonMenuAnchor.set({ x: rect.left, y: rect.top, width: rect.width, height: rect.height });
    const width = 240;
    const x = Math.round(Math.min(Math.max(8, rect.left), Math.max(8, window.innerWidth - width - 8)));
    const y = Math.round(Math.max(8, Math.min(rect.bottom + 2, Math.max(8, window.innerHeight - 160))));
    this.caretMenu.set({ id, x, y });
    this.positionFloatingAfterRender(
      '.op-rb-menu',
      rect,
      rect.left + width > window.innerWidth - 8,
      false,
      2,
      (cx, cy) => {
        const cur = this.caretMenu();
        if (cur?.id === id) this.caretMenu.set({ ...cur, x: cx, y: cy });
      },
      () => this.caretMenu()?.id === id,
      () => {
        const cur = this.caretMenu();
        return cur ? { x: cur.x, y: cur.y } : null;
      },
    );
  }

  isRibbonGroupHidden(id: string): boolean {
    return this.ribbonHiddenGroups().includes(id);
  }

  private observedRibbonEl: HTMLElement | null = null;

  private ensureRibbonResizeObserver(): void {
    if (typeof ResizeObserver === 'undefined') return;
    const ribbon = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-ribbon-word, .op-ribbon-excel');
    if (!ribbon || ribbon === this.observedRibbonEl) return;
    this.ribbonResizeObserver?.disconnect();
    this.observedRibbonEl = ribbon;
    this.ribbonResizeObserver = new ResizeObserver(() => {
      if (this.ribbonMeasureTimer) clearTimeout(this.ribbonMeasureTimer);
      this.ribbonMeasureTimer = setTimeout(() => {
        this.ribbonMeasureTimer = null;
        this.measureRibbonOverflowNow();
      }, 40);
    });
    this.ribbonResizeObserver.observe(ribbon);
  }

  /** Measures the live ribbon and hides trailing groups that do not fit. */
  private scheduleRibbonOverflowMeasure(): void {
    if (this.ribbonMeasureTimer) clearTimeout(this.ribbonMeasureTimer);
    this.ribbonMeasureTimer = setTimeout(() => {
      this.ribbonMeasureTimer = null;
      this.ensureRibbonResizeObserver();
      this.measureRibbonOverflowNow();
    }, 0);
  }

  private measureRibbonOverflowNow(): void {
    const app = this.app();
    if ((app !== 'word' && app !== 'excel') || (this.ribbonMode() === 'tabs' && !this.ribbonOverlayOpen()) || this.narrowWordPage() || (typeof window !== 'undefined' && window.innerWidth <= 640)) {
      this.ribbonHiddenGroups.set([]);
      return;
    }
    const ribbon = this.hostRef.nativeElement.querySelector<HTMLElement>(app === 'excel' ? '.op-ribbon-excel' : '.op-ribbon-word');
    if (!ribbon || !ribbon.clientWidth) return;
    this.ribbonHiddenGroups.set([]);
    this.cdr.detectChanges();
    const groups = [...ribbon.querySelectorAll<HTMLElement>('.op-rb-group')];
    const gap = 2;
    const fit = (reserve: number): string[] => {
      const available = ribbon.clientWidth - reserve;
      const overflowed: string[] = [];
      let used = 0;
      groups.forEach((group, index) => {
        const id = group.getAttribute('data-group') ?? '';
        const width = group.offsetWidth + (index > 0 ? gap : 0);
        if (used + width > available) overflowed.push(id);
        else used += width;
      });
      return overflowed;
    };
    let hidden = fit(28);
    if (hidden.length) hidden = fit(78);
    if (!hidden.length) return;
    const order = app === 'word'
      ? this.wordRibbonGroups().map((group) => group.id)
      : groups.map((group) => group.getAttribute('data-group') ?? '').filter(Boolean);
    const start = order.indexOf(hidden[0]);
    if (start >= 0) {
      this.ribbonHiddenGroups.set(order.slice(start));
      this.cdr.detectChanges();
    }
  }

  private ribbonOverflowEntries(): Array<{ labelKey: string; command: string; icon?: string; uiIcon?: string }> {
    const hidden = new Set(this.ribbonHiddenGroups());
    if (this.app() === 'excel') {
      const map: Record<string, Array<{ labelKey: string; command: string; icon?: string; uiIcon?: string }>> = {
        undo: [
          { labelKey: 'office.word.undo', command: 'excelCmd:excel.undo', icon: 'undo' },
          { labelKey: 'office.word.redo', command: 'excelCmd:excel.redo', icon: 'redo' },
        ],
        clipboard: [
          { labelKey: 'office.excel.paste', command: 'excelCmd:excel.paste', icon: 'paste' },
          { labelKey: 'office.excel.cut', command: 'excelCmd:excel.cut', icon: 'cut' },
          { labelKey: 'office.rb.copy', command: 'excelCmd:excel.copy', icon: 'copy' },
        ],
        font: [
          { labelKey: 'office.word.bold', command: 'excelCmd:excel.bold', icon: 'bold' },
          { labelKey: 'office.word.italic', command: 'excelCmd:excel.italic', icon: 'italic' },
          { labelKey: 'office.word.underline', command: 'excelCmd:excel.underline', icon: 'underline' },
        ],
        alignment: [
          { labelKey: 'office.excel.wrap', command: 'excelCmd:excel.wrap', uiIcon: 'wrapText' },
          { labelKey: 'office.excel.mergeCenter', command: 'excelCmd:excel.merge', uiIcon: 'merge_cells' },
        ],
        number: [
          { labelKey: 'office.excel.currency', command: 'excelFormat:currency', uiIcon: 'currency' },
          { labelKey: 'office.excel.percent', command: 'excelFormat:percent', uiIcon: 'percent' },
        ],
        styles: [
          { labelKey: 'office.excel.conditionalFormatting', command: 'excelCmd:excel.cf', uiIcon: 'conditional_format' },
          { labelKey: 'office.excel.formatAsTable', command: 'excelCmd:excel.table', uiIcon: 'format_as_table' },
        ],
        cells: [
          { labelKey: 'office.excel.format', command: 'excelCmd:excel.format', uiIcon: 'settings' },
          { labelKey: 'office.excel.insertRow', command: 'ribbonItem:excelInsert', uiIcon: 'add' },
          { labelKey: 'office.excel.deleteRow', command: 'ribbonItem:excelDelete', uiIcon: 'delete' },
        ],
        editing: [
          { labelKey: 'office.excel.autoSum', command: 'excelCmd:excel.autoSum', uiIcon: 'auto_sum' },
          { labelKey: 'office.excel.sortAsc', command: 'excelCmd:excel.sortAsc', icon: 'sortParagraphs' },
          { labelKey: 'office.excel.sortDesc', command: 'excelCmd:excel.sortDesc', icon: 'sortParagraphs' },
          { labelKey: 'office.excel.find', command: 'excelCmd:excel.data', icon: 'find' },
        ],
        tables: [
          { labelKey: 'office.ribbon.pivot', command: 'excelCmd:excel.pivot', uiIcon: 'pivot_table' },
          { labelKey: 'office.ribbon.table', command: 'excelCmd:excel.table', uiIcon: 'format_as_table' },
        ],
        illustrations: [{ labelKey: 'office.ribbon.chart', command: 'excelCmd:excel.chart', icon: 'chart' }],
        comments: [{ labelKey: 'office.excel.newComment', command: 'excelCmd:excel.comments', icon: 'newComment' }],
        definedNames: [{ labelKey: 'office.excel.addName', command: 'excelCmd:excel.data', uiIcon: 'rename' }],
        formulaAuditing: [
          { labelKey: 'office.excel.tracePrecedents', command: 'excelCmd:excel.tracePrecedents', uiIcon: 'trace_precedents' },
          { labelKey: 'office.excel.traceDependents', command: 'excelCmd:excel.traceDependents', uiIcon: 'trace_dependents' },
          { labelKey: 'office.excel.removeArrows', command: 'excelCmd:excel.removeArrows', uiIcon: 'remove_arrows' },
        ],
        formulaCalculation: [
          { labelKey: 'office.excel.showFormulas', command: 'excelCmd:excel.showFormulas', uiIcon: 'code_text' },
          { labelKey: 'office.excel.calculate', command: 'excelCmd:excel.calculate', uiIcon: 'refresh' },
        ],
        dataTools: [{ labelKey: 'office.ribbon.dv', command: 'excelCmd:excel.dv', uiIcon: 'checkmark' }],
        stats: [{ labelKey: 'office.excel.stats.title', command: 'excelCmd:excel.stats', uiIcon: 'workbook_stats' }],
        protect: [
          { labelKey: 'office.excel.protectSheet', command: 'excelCmd:excel.protectSheet', uiIcon: 'restrictEditing' },
          { labelKey: 'office.excel.protectWorkbook', command: 'excelCmd:excel.protectWorkbook', uiIcon: 'restrictEditing' },
        ],
        window: [{ labelKey: 'office.excel.freezeMenu', command: 'excelCmd:excel.freeze', uiIcon: 'freeze_pane' }],
        zoom: [{ labelKey: 'office.rb.switchBackground', command: 'excelCmd:excel.darkMode', icon: 'switchBackground' }],
      };
      return this.ribbonHiddenGroups().flatMap((g) => map[g] ?? []);
    }
    return this.wordRibbonGroups()
      .filter((group) => hidden.has(group.id))
      .flatMap((group) => group.items)
      .filter((item) => !item.disabled && !item.hiddenFromRibbon)
      .filter((item) => !item.control || RIBBON_CONTROL_POPOVERS[item.control] !== undefined
        || RIBBON_CONTROL_ACTIONS.includes(item.control))
      .map((item) => ({
        labelKey: item.labelKey,
        command: item.control && (RIBBON_CONTROL_POPOVERS[item.control] || RIBBON_CONTROL_ACTIONS.includes(item.control))
          ? `ribbonControl:${item.control}`
          : `ribbonItem:${item.id}`,
        icon: item.id,
      }));
  }

  caretEntries(id: string): Array<{ labelKey: string; command: string; icon?: string; uiIcon?: string }> {
    switch (id) {
      case 'ribbonOverflow': return this.ribbonOverflowEntries();
      case 'undo': return [
        { labelKey: 'office.word.redo', command: 'redo', icon: 'redo' },
      ];
      case 'insertToc': return [
        { labelKey: 'office.rb.updateToc', command: 'updateToc', icon: 'updateToc' },
      ];
      case 'tableSelectMenu': return [
        { labelKey: 'office.word.table.selectRow', command: 'selectTableRow', icon: 'table' },
        { labelKey: 'office.word.table.selectColumn', command: 'selectTableColumn', icon: 'table' },
        { labelKey: 'office.word.table.selectTable', command: 'selectTable', icon: 'table' },
      ];
      case 'tableDeleteMenu': return [
        { labelKey: 'office.word.table.deleteRow', command: 'tableDeleteRow' },
        { labelKey: 'office.word.table.deleteColumn', command: 'tableDeleteColumn' },
        { labelKey: 'office.word.table.deleteTable', command: 'tableDelete' },
      ];
      case 'tableInsertMenu': return [
        { labelKey: 'office.word.table.insertRowAbove', command: 'tableInsertRowAbove' },
        { labelKey: 'office.word.table.insertRowBelow', command: 'tableInsertRowBelow' },
        { labelKey: 'office.word.table.insertColumnLeft', command: 'tableInsertColumnLeft' },
        { labelKey: 'office.word.table.insertColumnRight', command: 'tableInsertColumnRight' },
      ];
      case 'tableAlignMenu': return [
        { labelKey: 'office.word.table.cellTop', command: 'tableCellTop' },
        { labelKey: 'office.word.table.cellCenter', command: 'tableCellCenter' },
        { labelKey: 'office.word.table.cellBottom', command: 'tableCellBottom' },
        { labelKey: 'office.word.table.alignLeft', command: 'tableAlignLeft' },
        { labelKey: 'office.word.table.alignCenter', command: 'tableAlignCenter' },
        { labelKey: 'office.word.table.alignRight', command: 'tableAlignRight' },
      ];
      case 'tableBordersMenu': return [
        { labelKey: 'office.word.table.borderTop', command: 'tableBorderTop' },
        { labelKey: 'office.word.table.borderBottom', command: 'tableBorderBottom' },
        { labelKey: 'office.word.table.borderLeft', command: 'tableBorderLeft' },
        { labelKey: 'office.word.table.borderRight', command: 'tableBorderRight' },
        { labelKey: 'office.word.table.borderNone', command: 'tableBorderNone' },
      ];
      case 'find': return [
        { labelKey: 'office.rb.find', command: 'find', icon: 'find' },
        { labelKey: 'office.word.findReplace', command: 'replace', icon: 'replace' },
      ];
      case 'replace': return [{ labelKey: 'office.word.findReplace', command: 'replace', icon: 'replace' }];
      case 'selectAll': return [
        { labelKey: 'office.rb.selectAll', command: 'selectAll', icon: 'selectAll' },
        { labelKey: 'office.word.selectSimilar', command: 'selectSimilarFormatting', icon: 'selectAll' },
      ];
      case 'changeCase': return [
        { labelKey: 'office.word.caseSentence', command: 'case:sentence', icon: 'changeCase' },
        { labelKey: 'office.word.caseLower', command: 'case:lower', icon: 'changeCase' },
        { labelKey: 'office.word.caseUpper', command: 'case:upper', icon: 'changeCase' },
        { labelKey: 'office.word.caseCapitalize', command: 'case:capitalize', icon: 'changeCase' },
        { labelKey: 'office.word.caseToggle', command: 'case:toggle', icon: 'changeCase' },
      ];
      case 'bullets': return [
        { labelKey: 'office.word.list.bulletDisc', command: 'list:bullet:disc', icon: 'bullets' },
        { labelKey: 'office.word.list.bulletCircle', command: 'list:bullet:circle', icon: 'bullets' },
        { labelKey: 'office.word.list.bulletSquare', command: 'list:bullet:square', icon: 'bullets' },
        { labelKey: 'office.word.list.bulletDiamond', command: 'list:bullet:diamond', icon: 'bullets' },
        { labelKey: 'office.word.list.bulletCheck', command: 'list:bullet:check', icon: 'bullets' },
        { labelKey: 'office.rb.checklist', command: 'checklist', icon: 'checklist' },
      ];
      case 'numbering': return [
        { labelKey: 'office.word.list.numberDecimal', command: 'list:number:decimal', icon: 'numbering' },
        { labelKey: 'office.word.list.numberLowerAlpha', command: 'list:number:lowerAlpha', icon: 'numbering' },
        { labelKey: 'office.word.list.numberUpperAlpha', command: 'list:number:upperAlpha', icon: 'numbering' },
        { labelKey: 'office.word.list.numberLowerRoman', command: 'list:number:lowerRoman', icon: 'numbering' },
        { labelKey: 'office.word.list.numberUpperRoman', command: 'list:number:upperRoman', icon: 'numbering' },
        { labelKey: 'office.rb.checklist', command: 'checklist', icon: 'checklist' },
      ];
      case 'headerFooterMenu': return [
        { labelKey: 'office.rb.header', command: 'header', icon: 'header' },
        { labelKey: 'office.rb.footer', command: 'footer', icon: 'footer' },
        { labelKey: 'office.rb.pageNumber', command: 'pageNumber', icon: 'pageNumber' },
        { labelKey: 'office.word.removeHeader', command: 'removeHeader', icon: 'removeHeader' },
        { labelKey: 'office.word.removeFooter', command: 'removeFooter', icon: 'removeFooter' },
      ];
      case 'paste': return [
        { labelKey: 'office.word.pasteKeepFormat', command: 'pasteKeep', uiIcon: 'clipboard_paste' },
        { labelKey: 'office.word.pastePlain', command: 'pastePlain', uiIcon: 'document_text' },
        { labelKey: 'office.word.pasteSpecial', command: 'pasteSpecial', uiIcon: 'options' },
      ];
      case 'paragraphBorders': return [
        { labelKey: 'office.word.border.bottom', command: 'border:bottom', uiIcon: 'border_bottom' },
        { labelKey: 'office.word.border.top', command: 'border:top', uiIcon: 'border_top' },
        { labelKey: 'office.word.border.left', command: 'border:left', uiIcon: 'border_left' },
        { labelKey: 'office.word.border.right', command: 'border:right', uiIcon: 'border_right' },
        { labelKey: 'office.word.border.outside', command: 'border:outside', uiIcon: 'border_outside' },
        { labelKey: 'office.word.border.horizontal', command: 'border:horizontal', uiIcon: 'border_inside' },
        { labelKey: 'office.word.border.none', command: 'border:none', uiIcon: 'border_none' },
      ];
      case 'acceptAll': return [
        { labelKey: 'office.word.acceptCurrent', command: 'acceptCurrent', icon: 'acceptAll' },
        { labelKey: 'office.rb.acceptNext', command: 'acceptNext', icon: 'acceptNext' },
        { labelKey: 'office.rb.acceptAll', command: 'acceptAll', icon: 'acceptAll' },
      ];
      case 'rejectAll': return [
        { labelKey: 'office.word.rejectCurrent', command: 'rejectCurrent', icon: 'rejectAll' },
        { labelKey: 'office.rb.rejectNext', command: 'rejectNext', icon: 'rejectNext' },
        { labelKey: 'office.rb.rejectAll', command: 'rejectAll', icon: 'rejectAll' },
      ];
      default: return [];
    }
  }

  runCaretEntry(command: string): void {
    this.caretMenu.set(null);
    if (command.startsWith('ribbonControl:')) {
      const control = command.slice('ribbonControl:'.length) as NonNullable<WordRibbonItem['control']>;
      const popover = RIBBON_CONTROL_POPOVERS[control];
      if (popover) {
        this.openPopoverAt(popover.kind, popover.alignRight ?? true, popover.width);
        return;
      }
      switch (control) {
        case 'layoutMore': this.toggleLayout(); break;
        case 'pictureCrop': this.togglePictureCropMode(); break;
        case 'lockAspect': this.wordLockAspect.set(!this.wordLockAspect()); break;
        case 'hyphenation': this.applyWordHyphenation(this.hyphenationMode() === 'automatic' ? 'none' : 'automatic'); break;
        default: break;
      }
      return;
    }
    if (command.startsWith('excelCmd:')) {
      const id = command.slice('excelCmd:'.length);
      if (id === 'excel.protectSheet') { this.toggleExcelSheetProtection(); return; }
      if (id === 'excel.protectWorkbook') { this.toggleExcelWorkbookProtection(); return; }
      if (id === 'excel.calculate') { this.calculateExcel(); return; }
      this.runCommandEntry({ id, labelKey: id });
      return;
    }
    if (command === 'excelFormat:currency') { this.setExcelNumberFormat('#,##0 "₫"'); return; }
    if (command === 'excelFormat:percent') { this.setExcelNumberFormat('0%'); return; }
    if (command.startsWith('ribbonItem:')) {
      const id = command.slice('ribbonItem:'.length);
      this.hostRef.nativeElement.querySelector<HTMLElement>(`[data-id="${id}"]`)?.click();
      return;
    }
    if (command.startsWith('case:')) {
      this.changeWordCase(command.slice(5) as 'upper' | 'lower' | 'sentence' | 'capitalize' | 'toggle');
      return;
    }
    if (command.startsWith('border:')) {
      this.applyParagraphBorders(command.slice(7) as ParagraphBorderMode);
      return;
    }
    if (command.startsWith('list:')) {
      const [, kind, variant] = command.split(':');
      if (kind === 'bullet' || kind === 'number') {
        this.applyWordListStyle(kind, variant as ListVariant);
      }
      return;
    }
    this.runWordCommand(command);
  }

  /** Word's dialog launcher in the group's bottom-right corner. */  runRibbonLauncher(kind: 'format' | 'paragraph' | 'find' | 'clipboard' | 'styles'): void {
    if (kind === 'format') this.toggleFormat();
    else if (kind === 'paragraph') this.toggleParagraphOptions();
    else if (kind === 'clipboard') {
      const open = !this.clipboardPaneOpen();
      if (open) this.closeRightWordPanels('clipboardPane');
      this.clipboardPaneOpen.set(open);
      this.scheduleRulerAlign();
    } else if (kind === 'styles') {
      const open = !this.stylesPaneOpen();
      if (open) this.closeRightWordPanels('stylesPane');
      this.stylesPaneOpen.set(open);
      this.scheduleRulerAlign();
    } else this.toggleFind();
  }

  jumpToFind(index: number): void {
    const match = this.wordFindMatches()[index];
    if (!match) return;
    this.findIndex.set(index);
    const root = this.hostRef.nativeElement;
    if (match.scope === 'nestedTable' && match.nestedPath && match.rowIndex !== undefined && match.colIndex !== undefined) {
      const cellEl = root.querySelector<HTMLElement>(
        `p[data-nested-path="${match.nestedPath}"][data-cell-row="${match.rowIndex}"][data-cell-col="${match.colIndex}"][data-cell-p="${match.cellParagraphIndex ?? 0}"]`);
      cellEl?.scrollIntoView({ block: 'center', behavior: 'smooth' });
    } else if (match.rowIndex !== undefined && match.colIndex !== undefined) {
      this.activeWordTable.set(match.blockIndex);
      this.activeWordTableRow.set(match.rowIndex);
      this.activeWordTableCell.set(match.colIndex);
      const cellEl = root.querySelector<HTMLElement>(
        `p[data-cell-block="${match.blockIndex}"][data-cell-row="${match.rowIndex}"][data-cell-col="${match.colIndex}"][data-cell-p="${match.cellParagraphIndex ?? 0}"]`);
      cellEl?.scrollIntoView({ block: 'center', behavior: 'smooth' });
    } else if (match.scope === 'header' || match.scope === 'footer') {
      const hfEl = root.querySelector<HTMLElement>(match.scope === 'header' ? '.op-word-header' : '.op-word-footer');
      hfEl?.scrollIntoView({ block: 'center', behavior: 'smooth' });
    } else if ((match.scope === 'footnote' || match.scope === 'endnote') && match.noteId !== undefined) {
      const noteEl = root.querySelector<HTMLElement>(`.op-word-notes p[data-note-kind="${match.scope}"][data-note-id="${match.noteId}"]`);
      noteEl?.scrollIntoView({ block: 'center', behavior: 'smooth' });
    } else {
      this.selectParagraph(match.blockIndex);
      const element = this.findWordParagraphElementForOffset(match.blockIndex, match.start);
      element?.scrollIntoView({ block: 'center', behavior: 'smooth' });
    }
    this.syncWordHighlights();
  }

  nextFind(): void {
    const matches = this.wordFindMatches();
    if (!matches.length) return;
    this.jumpToFind((this.findIndex() + 1) % matches.length);
  }

  prevFind(): void {
    const matches = this.wordFindMatches();
    if (!matches.length) return;
    this.jumpToFind((this.findIndex() - 1 + matches.length) % matches.length);
  }

  replaceFindOne(): void {
    const word = this.word();
    const match = this.wordFindMatches()[this.findIndex()];
    if (!word || !match) return;
    const block = word.blocks[match.blockIndex];
    let paragraph: WordParagraph | undefined;
    if (block?.kind === 'paragraph') {
      paragraph = block.paragraph;
    } else if (block?.kind === 'table' && match.rowIndex !== undefined && match.colIndex !== undefined && match.cellParagraphIndex !== undefined) {
      paragraph = block.rows[match.rowIndex]?.[match.colIndex]?.[match.cellParagraphIndex];
    }
    if (!paragraph) return;
    this.pushWordHistory();
    if (paragraph.runs.length && !paragraphHasRevision(paragraph)) {
      replaceRangeInParagraph(word, paragraph, match.start, match.end, this.findReplacement());
    } else {
      const current = acceptedText(paragraph);
      const next = current.slice(0, match.start) + this.findReplacement() + current.slice(match.end);
      setAcceptedText(paragraph, next, this.word() ?? undefined);
    }
    this.afterWordTextChange();
    this.findIndex.set(Math.min(this.findIndex(), Math.max(0, this.wordFindMatches().length - 1)));
  }

  replaceFindAll(): void {
    const word = this.word();
    const query = this.findQuery();
    const matches = this.wordFindMatches();
    if (!word || !query || !matches.length) return;
    const seen = new Set<string>();
    const targets: WordFindMatch[] = [];
    for (const m of matches) {
      const key = `${m.blockIndex}:${m.rowIndex ?? -1}:${m.colIndex ?? -1}:${m.cellParagraphIndex ?? -1}`;
      if (!seen.has(key)) {
        seen.add(key);
        targets.push(m);
      }
    }
    this.pushWordHistory();
    for (const m of targets) {
      const block = word.blocks[m.blockIndex];
      const paragraph = block?.kind === 'paragraph'
        ? block.paragraph
        : (block?.kind === 'table' && m.rowIndex !== undefined && m.colIndex !== undefined && m.cellParagraphIndex !== undefined
          ? block.rows[m.rowIndex]?.[m.colIndex]?.[m.cellParagraphIndex]
          : undefined);
      if (!paragraph) continue;
      const current = acceptedText(paragraph);
      const next = replaceWordText(current, query, this.findReplacement(), {
        matchCase: this.findMatchCase(),
        wholeWord: this.findWholeWord(),
      });
      if (next !== current) setAcceptedText(paragraph, next, word);
    }
    this.afterWordTextChange();
    this.findIndex.set(0);
  }

  insertTableNow(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const block = insertWordTable(word, this.insertRows(), this.insertCols(), this.selectedParagraph() ?? undefined);
    if (!block) return;
    this.insertTableOpen.set(false);
    this.afterWordStructureChange();
  }

  async onWordImagePicked(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    const word = this.word();
    if (!word) return;
    const bytes = new Uint8Array(await file.arrayBuffer());
    let width = 320;
    let height = 200;
    try {
      const bitmap = await createImageBitmap(new Blob([bytes], { type: file.type || 'image/png' }));
      width = bitmap.width;
      height = bitmap.height;
      bitmap.close();
    } catch {
      // keep fallback dimensions for formats the browser cannot decode
    }
    this.pushWordHistory();
    const block = insertWordImage(word, {
      bytes,
      extension: file.name.includes('.') ? file.name.split('.').pop() ?? 'png' : 'png',
      widthPx: width,
      heightPx: height,
      fileName: file.name,
    }, this.selectedParagraph() ?? undefined);
    input.value = '';
    if (!block) return;
    this.wordMediaUrls.clear();
    this.afterWordStructureChange();
  }

  private captureCaretSnapshot(): WordCaretSnapshot {
    const cellCaret = this.activeWordCellParagraph();
    if (cellCaret) {
      const cellSel = this.activeWordCellSelection();
      const offset = cellSel?.blockIndex === cellCaret.blockIndex && cellSel.row === cellCaret.row
        && cellSel.cell === cellCaret.cell && cellSel.paragraphIndex === cellCaret.paragraphIndex
        ? cellSel.end
        : 0;
      return { paragraphIndex: null, cell: { ...cellCaret, offset } };
    }
    const paragraphIndex = this.selectedParagraph();
    const sel = this.wordSelection();
    const caret = this.wordCaretOffset();
    const offset = sel?.paragraphIndex === paragraphIndex
      ? sel.end
      : caret?.paragraphIndex === paragraphIndex ? caret.offset : 0;
    return { paragraphIndex, offset };
  }

  undoWord(): void {
    const word = this.word();
    if (!word) return;
    const snapshot = this.wordUndoStack.pop();
    if (!snapshot) return;
    const current = snapshotWord(word, this.captureCaretSnapshot());
    if (current) this.wordRedoStack.push(current);
    restoreWord(word, snapshot);
    this.afterWordHistoryRestore(snapshot.caret);
  }

  redoWord(): void {
    const word = this.word();
    if (!word) return;
    const snapshot = this.wordRedoStack.pop();
    if (!snapshot) return;
    const current = snapshotWord(word, this.captureCaretSnapshot());
    if (current) this.wordUndoStack.push(current);
    restoreWord(word, snapshot);
    this.afterWordHistoryRestore(snapshot.caret);
  }

  private pushWordHistory(): void {
    const word = this.word();
    if (!word) return;
    this.wordStoredBreaksValid = false;
    const snapshot = snapshotWord(word, this.captureCaretSnapshot());
    if (!snapshot) return;
    this.wordUndoStack.push(snapshot);
    if (this.wordUndoStack.length > 50) this.wordUndoStack.shift();
    this.wordRedoStack = [];
    this.wordHistoryTick.update((value) => value + 1);
  }

  private afterWordTextChange(): void {
    this.markWordModelFirst();
    // A paragraph typed into while it had no run leaves a bare text node next
    // to the run spans Angular renders; keeping it makes the next DOM read
    // duplicate the text (BUG-241).
    this.cleanupWordPageTextNodes();
    this.wordStoredBreaksValid = false;
    this.recomputeWordCount();
    this.refreshRevisions();
    this.refreshAccessibility();
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure();
    this.dirty.set(true);
    this.saveLocalDraftSnapshot();
  }

  /** Re-rendering every page resets the workspace scroll; put the reader back. */
  private keepWordScroll(): void {
    const getScroller = (): HTMLElement | null =>
      this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-scroll')
      ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-workspace');
    const scroller = getScroller();
    if (!scroller) return;
    const top = scroller.scrollTop;
    if (top < 1) return;
    for (const delay of [0, 120, 320, 700]) {
      setTimeout(() => {
        const current = getScroller();
        if (current && Math.abs(current.scrollTop - top) > 4) current.scrollTop = top;
      }, delay);
    }
  }

  private afterWordStructureChange(): void {
    this.markWordModelFirst();
    this.resetWordHeights();
    this.recomputeWordCount();
    this.refreshRevisions();
    this.refreshAccessibility();
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.scheduleWordMeasure();
    this.dirty.set(true);
    this.saveLocalDraftSnapshot();
  }

  private afterWordHistoryRestore(caret?: WordCaretSnapshot): void {
    const word = this.word();
    if (!word) return;
    if (this.typingSyncTimer) {
      clearTimeout(this.typingSyncTimer);
      this.typingSyncTimer = null;
    }
    this.wordDomDirty = false;
    this.wordStructureEdit = true;
    this.keepWordScroll();
    this.wordSelection.set(null);
    this.wordMultiSelection.set(null);
    this.wordCellSelection.set(null);
    this.activeWordCellParagraph.set(null);
    this.activeWordCellSelection.set(null);
    this.pendingRunFormat.set(null);
    const curIdx = this.selectedParagraph();
    if (curIdx !== null && curIdx >= word.blocks.length) {
      this.selectedParagraph.set(Math.max(0, word.blocks.length - 1));
    }
    this.resetWordHeights();
    this.wordMediaUrls.clear();
    this.recomputeWordCount();
    this.doc.set({ ...(this.doc() as OfficeDocument) });
    this.comments.set([...(word.comments ?? [])]);
    this.wordNotes.set(word.notes ?? {
      footnotes: [], endnotes: [], footnoteFormat: 'decimal', endnoteFormat: 'lowerRoman',
      footnoteRestart: 'continuous', endnoteRestart: 'continuous',
      roots: { footnote: null, endnote: null },
    });
    this.notesTick.update((v) => v + 1);
    this.sources.set([...(word.sources ?? [])]);
    this.equations.set([...(word.equations ?? [])]);
    this.inkStrokes.set([...(word.inkStrokes ?? [])]);
    this.hyphenationMode.set(word.autoHyphenation ? 'automatic' : 'none');
    this.refreshRevisions();
    this.revisionTick.update((value) => value + 1);
    this.wordDomVersion.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.wordHistoryTick.update((value) => value + 1);
    this.scheduleWordMeasure();
    if (caret?.cell && word.blocks[caret.cell.blockIndex]?.kind === 'table') {
      const { blockIndex, row, cell, paragraphIndex, offset } = caret.cell;
      requestAnimationFrame(() => this.syncDomSelectionCaret('cell', blockIndex, offset, row, cell, paragraphIndex));
    } else if (caret?.paragraphIndex !== null && caret?.paragraphIndex !== undefined && word.blocks.length) {
      const targetIdx = Math.max(0, Math.min(word.blocks.length - 1, caret.paragraphIndex));
      if (word.blocks[targetIdx]?.kind === 'paragraph') {
        const offset = Math.max(0, Math.min(paragraphPlainText(word.blocks[targetIdx].paragraph).length, caret.offset ?? 0));
        requestAnimationFrame(() => this.syncDomSelectionCaret('paragraph', targetIdx, offset));
      } else {
        requestAnimationFrame(() => { this.wordStructureEdit = false; });
      }
    } else {
      requestAnimationFrame(() => { this.wordStructureEdit = false; });
    }
    this.dirty.set(true);
  }

  setAltDraft(index: number, value: string): void {
    this.altDrafts.update((map) => ({ ...map, [index]: value }));
  }

  applyImageAlt(issue: AccessibilityIssue, index: number): void {
    const text = (this.altDrafts()[index] ?? '').trim();
    if (!issue.node || !text) return;
    setImageAlt(issue.node, text);
    this.refreshAccessibility();
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  applyTableHeader(issue: AccessibilityIssue): void {
    if (!issue.node) return;
    markTableHeader(issue.node);
    this.refreshAccessibility();
    this.refreshWordDocument();
    this.dirty.set(true);
  }

  accessLabelKey(code: AccessibilityIssue['code']): string {
    return `office.word.access.${code}`;
  }

  private refreshAccessibility(): void {
    const word = this.word();
    this.accessIssues.set(word ? scanAccessibility(word) : []);
  }

  private loadLayout(): void {
    const word = this.word();
    const section = word ? sectionAt(word, 0) : null;
    this.sectionCount.set(word?.sections?.length ?? 1);
    if (!section) return;
    this.columnCount.set(section.columns);
    this.columnSpace.set(section.columnSpace);
    this.pageOrientation.set(section.orientation);
    this.pageSize.set(section.pageWidth > section.pageHeight ? 'A4' : section.pageWidth === 12240 ? 'Letter' : 'A4');
    const margin = section.margins.top;
    const allEqual = [section.margins.top, section.margins.bottom, section.margins.left, section.margins.right]
      .every((value) => Math.abs(value - margin) < 2);
    this.pageMargin.set(!allEqual ? 'custom' : margin <= 720 ? 'narrow' : margin >= 2880 ? 'wide' : 'normal');
    const cm = (value: number): number => Math.round(value / 566.929 * 100) / 100;
    this.marginTop.set(cm(section.margins.top));
    this.marginRight.set(cm(section.margins.right));
    this.marginBottom.set(cm(section.margins.bottom));
    this.marginLeft.set(cm(section.margins.left));
    this.pageBorderStyle.set(section.pageBorder?.style ?? 'single');
    this.pageBorderSize.set(section.pageBorder?.size ?? 1);
    this.pageBorderColor.set(section.pageBorder?.color ? `#${section.pageBorder.color.replace('#', '')}` : '#000000');
    this.pageColor.set(word?.pageColor ?? '#ffffff');
    this.lineNumberingMode.set(section.lineNumbering?.restart ?? 'off');
  }

  private loadHeaderFooter(sectionIndex = 0): void {
    const word = this.word();
    const section = word ? sectionAt(word, sectionIndex) : null;
    if (!section) return;
    this.headerText.set(section.headers.find((ref) => ref.type === 'default')?.text ?? '');
    const footer = section.footers.find((ref) => ref.type === 'default');
    this.footerText.set(footer?.text ?? '');
    this.footerPageNumber.set(footer?.hasPageNumber ?? false);
    this.pageNumberFormat.set(section.pageNumberFormat);
    this.pageNumberStart.set(section.pageNumberStart ?? 1);
    this.differentFirstPage.set(section.titlePg);
  }

  private currentSection(): ReturnType<typeof sectionAt> {
    const word = this.word();
    return word ? sectionAt(word, 0) : null;
  }

  private ensureHeaderFooter(kind: 'header' | 'footer', sectionIndex = 0) {
    const word = this.word();
    const section = word ? sectionAt(word, sectionIndex) : null;
    if (!word || !section) return null;
    return ensureHeaderFooter(word, section, kind, 'default', word.packageEntries);
  }

  selectParagraph(index: number): void {
    if (this.wordPainter() && this.wordPainter()?.sourceIndex !== index) {
      this.applyWordPainter(index);
      return;
    }
    const domSel = window.getSelection();
    if (domSel && !domSel.isCollapsed && this.wordMultiSelection()) {
      return;
    }
    if (this.selectedParagraph() !== index) this.pendingRunFormat.set(null);
    this.scrolledWordPage.set(null);
    this.selectedParagraph.set(index);
    const selection = this.wordSelection();
    if (selection && selection.paragraphIndex !== index) this.wordSelection.set(null);
    const multi = this.wordMultiSelection();
    if (multi && (index < multi.startParagraph || index > multi.endParagraph)) {
      this.wordMultiSelection.set(null);
    }
  }

  toggleComments(): void {
    const open = !this.commentsOpen();
    if (open) this.closeRightWordPanels('comments');
    this.commentsOpen.set(open);
    if (!open) this.commentComposeOpen.set(false);
    this.scheduleRulerAlign();
  }

  openCommentCompose(): void {
    this.closeRightWordPanels('comments');
    this.commentsOpen.set(true);
    this.commentComposeOpen.set(true);
    this.scheduleRulerAlign();
    if (this.selectedParagraph() === null && this.word()?.blocks.length) {
      this.selectedParagraph.set(0);
    }
    setTimeout(() => {
      const box = this.hostRef.nativeElement.querySelector<HTMLTextAreaElement>('.op-comment-compose-input');
      box?.focus();
    }, 0);
  }

  cancelCommentCompose(): void {
    this.commentDraft.set('');
    this.commentComposeOpen.set(false);
  }

  toggleRevisions(): void {
    const open = !this.revisionsOpen();
    if (open) this.closeRightWordPanels('revisions');
    this.revisionsOpen.set(open);
    this.scheduleRulerAlign();
  }

  addComment(): void {
    this.flushPendingWordDomSync(false);
    const word = this.word();
    let index = this.selectedParagraph();
    if (index === null && word?.blocks.length) {
      index = 0;
      this.selectedParagraph.set(0);
    }
    const text = this.commentDraft().trim();
    if (!word || index === null || !text) return;
    this.pushWordHistory();
    const comments = this.comments();
    const created = createComment(comments, {
      author: this.authorName(), initials: this.authorInitials(), text, paragraphIndex: index,
    });
    applyCommentAnchor(word, created);
    this.commentDraft.set('');
    this.commentComposeOpen.set(false);
    this.refreshComments();
    this.dirty.set(true);
  }

  submitReply(parent: WordComment): void {
    const text = this.replyDraft().trim();
    if (!text) return;
    replyToComment(this.comments(), parent, {
      author: this.authorName(), initials: this.authorInitials(), text,
    });
    this.replyTarget.set(null);
    this.replyDraft.set('');
    this.refreshComments();
    this.dirty.set(true);
  }

  toggleResolved(comment: WordComment): void {
    this.pushWordHistory();
    setResolved(this.comments(), comment.id, !comment.resolved);
    this.refreshComments();
    this.dirty.set(true);
  }

  removeThread(comment: WordComment): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const removed = deleteThread(this.comments(), comment.id);
    removeCommentAnchors(word, removed);
    this.refreshComments();
    this.dirty.set(true);
  }

  gotoComment(direction: 1 | -1): void {
    const roots = this.commentThreads();
    if (!roots.length) return;
    const current = this.selectedParagraph();
    const positions = roots.map((thread) => thread.root.paragraphIndex).sort((a, b) => a - b);
    const target = direction > 0
      ? positions.find((value) => value > (current ?? -1)) ?? positions[0]
      : [...positions].reverse().find((value) => value < (current ?? Number.MAX_SAFE_INTEGER)) ?? positions[positions.length - 1];
    this.selectParagraph(target);
    const element = this.hostRef.nativeElement.querySelector(`[data-paragraph="${target}"]`) as HTMLElement | null;
    element?.scrollIntoView({ block: 'center', behavior: 'smooth' });
  }

  toggleTracking(): void {
    this.tracking.update((value) => !value);
  }

  accept(id: number): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (acceptRevision(word, id)) {
      this.refreshRevisions();
      this.refreshWordText();
      this.revisionTick.update((value) => value + 1);
      this.wordRenderKey.update((value) => value + 1);
      this.dirty.set(true);
    } else {
      this.wordUndoStack.pop();
    }
  }

  reject(id: number): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (rejectRevision(word, id)) {
      this.refreshRevisions();
      this.refreshWordText();
      this.revisionTick.update((value) => value + 1);
      this.wordRenderKey.update((value) => value + 1);
      this.dirty.set(true);
    } else {
      this.wordUndoStack.pop();
    }
  }

  acceptEveryRevision(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    acceptAll(word);
    this.refreshRevisions();
    this.refreshWordText();
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  rejectEveryRevision(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    rejectAll(word);
    this.refreshRevisions();
    this.refreshWordText();
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  stepRevision(direction: -1 | 1, action: 'accept' | 'reject'): void {
    const revisions = this.revisions();
    if (!revisions.length) return;
    const index = Math.max(0, Math.min(this.revisionIndex(), revisions.length - 1));
    const revision = revisions[index];
    if (action === 'accept') this.accept(revision.id);
    else this.reject(revision.id);
    const next = Math.max(0, Math.min(index + direction, this.revisions().length - 1));
    this.revisionIndex.set(next);
  }

  toggleSeparatePages(): void {
    this.separatePages.update((value) => !value);
    if (this.separatePages()) this.webLayout.set(false);
  }

  applyWordView(mode: 'print' | 'web'): void {
    this.exitReadingAndImmersive();
    this.webLayout.set(mode === 'web');
    this.separatePages.set(mode === 'print');
    this.resetWordHeights();
    this.wordRenderKey.update((tick) => tick + 1);
    this.scheduleWordMeasure(120);
  }

  cycleCommentFilter(): void {
    const order = ['all', 'unresolved', 'resolved'] as const;
    const current = order.indexOf(this.commentFilter());
    this.commentFilter.set(order[(current + 1) % order.length]);
  }

  switchBackground(): void {
    this.wordDark.update((value) => !value);
  }

  revisionLabel(revision: Revision): string {
    return revision.text || `#${revision.id}`;
  }

  private refreshComments(): void {
    const list = [...this.comments()];
    this.comments.set(list);
    const word = this.word();
    if (word) word.comments = list;
  }

  private refreshRevisions(): void {
    const word = this.word();
    this.revisions.set(word ? listRevisions(word) : []);
  }

  private refreshWordText(): void {
    const word = this.word();
    if (!word) return;
    for (const block of word.blocks) {
      if (block.kind !== 'paragraph' || !block.paragraph.xmlNode) continue;
      const text = descendants(block.paragraph.xmlNode, 'w:t').map((node) => node.text).join('');
      const images = block.paragraph.runs.filter((run) => run.imagePath);
      block.paragraph.runs = [...(text ? [{ text }] : []), ...images];
    }
    this.recomputeWordCount();
  }

  onShapeBlur(shape: PptShape, event: Event): void {
    const text = (event.target as HTMLElement).innerText.replace(/\u00a0/g, ' ');
    shape.text = text;
    if (shape.textNode) shape.textNode.text = text;
    this.dirty.set(true);
  }

  commitFormula(value: string, targetRefs?: string[], bypassWarning = false): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    const anchorRef = this.selectedCell();
    if (!sheet || this.excelReadOnly()) return;
    const refs = targetRefs?.length ? targetRefs : [anchorRef];
    const anchorPos = parseCellRef(anchorRef);
    const rules = parseValidations(sheet);

    const isFormula = value.startsWith('=');
    const firstParsed = parseCellRef(refs[0]);
    if (!firstParsed) return;
    const firstCheckDisplay = isFormula
      ? evaluateFormulaDetailed(sheet, value, excelDoc, anchorRef).value
      : parseUserCellInput(value).value;
    const matchedRule = rules.find((item) => item.ranges.some((range) => rangeContains(range, refs[0])));
    if (matchedRule) {
      const outcome = validate(matchedRule, firstCheckDisplay, sheet, excelDoc, refs[0]);
      if (!outcome.valid) {
        const errStyle = matchedRule.errorStyle ?? 'stop';
        const code = outcome.code ?? 'VALIDATION_FAILED';
        if (errStyle === 'stop') {
          this.cellError.set(code);
          return;
        }
        if (errStyle === 'warning' && !bypassWarning) {
          this.excelDvPrompt.set({ kind: 'warning', code, value, targetRefs });
          return;
        }
        if (errStyle === 'information') {
          this.excelDvPrompt.set({ kind: 'information', code, value, targetRefs });
        }
      } else {
        this.excelDvPrompt.set(null);
      }
    } else {
      this.excelDvPrompt.set(null);
    }

    this.pushExcelHistory();
    this.cellError.set(null);
    this.pointPickSpan = null;
    for (const ref of refs) {
      const parsed = parseCellRef(ref);
      if (!parsed) continue;
      const cellFormula = isFormula && anchorPos
        ? shiftFormulaRefs(value, parsed.row - anchorPos.row, parsed.col - anchorPos.col)
        : undefined;
      const existing = sheet.cells.get(ref);
      const cell: ExcelCell = existing ?? { ref, row: parsed.row, col: parsed.col, value: '', type: 'empty' };
      delete cell.spillParent;
      if (cellFormula) {
        const res = evaluateFormulaDetailed(sheet, cellFormula, excelDoc, ref);
        cell.formula = cellFormula;
        cell.value = res.value;
        cell.type = res.type;
      } else {
        const parsedInput = parseUserCellInput(value);
        cell.formula = undefined;
        cell.value = parsedInput.value;
        cell.type = parsedInput.type;
        if (parsedInput.suggestedFormat && excelDoc && !cell.style?.numberFormat) {
          sheet.cells.set(ref, cell);
          applyCellStyle(excelDoc, sheet, ref, { numberFormat: parsedInput.suggestedFormat });
        }
        if (value.includes('\n') && excelDoc && !cell.style?.wrapText) {
          sheet.cells.set(ref, cell);
          applyCellStyle(excelDoc, sheet, ref, { wrapText: true });
        }
      }
      sheet.cells.set(ref, cell);
      sheet.maxRow = Math.max(sheet.maxRow, parsed.row);
      sheet.maxCol = Math.max(sheet.maxCol, parsed.col);
      this.updateCellNode(sheet, cell);
    }

    if (!this.excelManualCalc()) {
      if (excelDoc) {
        recalculateWorkbook(excelDoc);
      } else {
        recalculateSheet(sheet);
      }
      for (const updated of sheet.cells.values()) {
        if (!updated.spillParent) this.updateCellNode(sheet, updated);
      }
    }
    this.excelFormulaDraftText.set(null);
    this.excelTick.update((tick) => tick + 1);
    this.dirty.set(true);
    this.drawGrid();
  }

  confirmDvWarning(): void {
    const prompt = this.excelDvPrompt();
    if (!prompt) return;
    this.excelDvPrompt.set(null);
    this.commitFormula(prompt.value, prompt.targetRefs, true);
  }

  cancelDvWarning(): void {
    this.excelDvPrompt.set(null);
  }

  toggleChart(): void {
    if (this.chartOpen()) {
      this.chartOpen.set(false);
      return;
    }
    this.closeExcelPanels('chart');
    this.chartOpen.set(true);
    const saved = this.excelAnalysis().charts[0];
    if (saved) this.applyChartConfig(saved);
    else {
      this.initChartFromSelection();
      this.buildChart(true);
    }
  }

  private initChartFromSelection(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    let norm = normalizeRange(this.excelRange());
    const boundsFromRange = (rangeStr: string) => {
      const [sa, sb] = rangeStr.split(':');
      const a = parseCellRef(sa);
      const b = parseCellRef(sb ?? sa);
      if (!a || !b) return null;
      return { r1: Math.min(a.row, b.row), r2: Math.max(a.row, b.row), c1: Math.min(a.col, b.col), c2: Math.max(a.col, b.col) };
    };
    let bounds = norm ? boundsFromRange(norm) : null;
    if (!bounds || (bounds.r1 === bounds.r2 && bounds.c1 === bounds.c2)) {
      const c2 = Math.max(2, Math.min(sheet.maxCol, 8));
      const r2 = Math.max(2, Math.min(sheet.maxRow, 50));
      if (sheet.maxRow >= 2 && sheet.maxCol >= 2) {
        bounds = { r1: 1, r2, c1: 1, c2 };
      }
    }
    if (!bounds || bounds.r2 <= bounds.r1) return;
    const catStartRow = bounds.r1 + 1;
    const catCol = numberToColumn(bounds.c1);
    this.chartCategories.set(`${catCol}${catStartRow}:${catCol}${bounds.r2}`);
    const seriesList: ChartSeriesConfig[] = [];
    for (let col = bounds.c1 + 1; col <= Math.max(bounds.c1 + 1, bounds.c2); col++) {
      const colLet = numberToColumn(col);
      const header = sheet.cells.get(`${colLet}${bounds.r1}`)?.value || `Series ${seriesList.length + 1}`;
      seriesList.push({ range: `${colLet}${catStartRow}:${colLet}${bounds.r2}`, label: header });
    }
    if (seriesList.length) this.chartSeriesList.set(seriesList);
  }

  setChartType(type: ChartType): void {
    this.chartType.set(type);
    this.buildChart(true);
  }

  updateChartSeries(index: number, field: 'range' | 'label', value: string): void {
    const list = this.chartSeriesList().map((item, position) =>
      position === index ? { ...item, [field]: value } : item);
    this.chartSeriesList.set(list);
  }

  addChartSeries(): void {
    this.chartSeriesList.update((list) => [...list, { range: 'C2:C4', label: `Series ${list.length + 1}` }]);
  }

  removeChartSeries(index: number): void {
    this.chartSeriesList.update((list) => list.filter((_, position) => position !== index));
  }

  applyChart(): void {
    this.buildChart(true);
  }

  private buildChart(save = false): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const config = {
      type: this.chartType(),
      categories: this.chartCategories(),
      series: this.chartSeriesList(),
      title: this.chartTitle() || sheet.name,
      showLegend: this.chartShowLegend(),
      axisTitle: this.chartAxisTitle() || undefined,
    };
    const model = buildChartModel(sheet, config);
    this.chartModel.set(model);
    if (save && !model.error) {
      const excel = this.doc()?.excel;
      if (excel) {
        upsertChart(excel, this.excelAnalysis(), { ...config, id: 'chart1' });
        this.dirty.set(true);
      }
    }
  }

  private applyChartConfig(config: SavedChartConfig): void {
    this.chartType.set(config.type);
    this.chartCategories.set(config.categories);
    this.chartSeriesList.set(config.series.map((item) => ({ ...item })));
    this.chartTitle.set(config.title ?? '');
    this.chartAxisTitle.set(config.axisTitle ?? '');
    this.chartShowLegend.set(config.showLegend !== false);
    this.buildChart(false);
  }

  togglePivot(): void {
    if (this.pivotOpen()) {
      this.pivotOpen.set(false);
      return;
    }
    this.closeExcelPanels('pivot');
    this.pivotOpen.set(true);
    const saved = this.excelAnalysis().pivots[0];
    if (saved) {
      this.applyPivotConfig(saved);
    } else {
      this.initPivotDefaults();
    }
  }

  setPivotSource(value: string): void {
    this.pivotSource.set(value);
    this.pivotRowField.set(null);
    this.pivotColumnField.set(null);
    this.pivotValueField.set(null);
  }

  onFieldDragStart(column: number, event: DragEvent): void {
    event.dataTransfer?.setData('text/plain', String(column));
    if (event.dataTransfer) event.dataTransfer.effectAllowed = 'copy';
  }

  dropPivotField(zone: 'row' | 'column' | 'value', event: DragEvent): void {
    event.preventDefault();
    const column = Number(event.dataTransfer?.getData('text/plain'));
    if (!Number.isFinite(column) || column <= 0) return;
    if (zone === 'row') this.pivotRowField.set(column);
    else if (zone === 'column') this.pivotColumnField.set(column);
    else this.pivotValueField.set(column);
  }

  clearPivotField(zone: 'row' | 'column' | 'value'): void {
    if (zone === 'row') this.pivotRowField.set(null);
    else if (zone === 'column') this.pivotColumnField.set(null);
    else this.pivotValueField.set(null);
  }

  pivotFieldName(column: number | null): string {
    return this.pivotHeaders().find((header) => header.column === column)?.name ?? '—';
  }

  buildPivotFromFields(): void {
    const sheet = this.currentSheet();
    const row = this.pivotRowField();
    const value = this.pivotValueField();
    if (!sheet || !row || !value) return;
    const source = this.pivotSource();
    const range = parsePivotSource(source);
    if (!range) return;
    const config: SavedPivotConfig & { sourceSheet?: number } = {
      id: 'pivot1',
      source,
      title: `${this.pivotFieldName(row)} × ${this.pivotFieldName(value)}`,
      rowField: { column: row, header: this.pivotFieldName(row) },
      columnField: this.pivotColumnField()
        ? { column: this.pivotColumnField()!, header: this.pivotFieldName(this.pivotColumnField()) }
        : undefined,
      values: [{
        column: value,
        aggregate: this.pivotAggregate(),
        header: this.pivotFieldName(value),
      }],
      sourceSheet: this.pivotSourceSheet() ?? this.selectedSheet(),
    };
    const excel = this.doc()?.excel;
    this.pivotResult.set(excel ? buildWorkbookPivot(excel, this.selectedSheet(), config) : buildPivot(sheet, config));
    if (excel) {
      upsertPivot(excel, this.excelAnalysis(), config);
      this.dirty.set(true);
    }
  }

  private applyPivotConfig(config: SavedPivotConfig): void {
    this.pivotSource.set(config.source);
    this.pivotRowField.set(config.rowField?.column ?? null);
    this.pivotColumnField.set(config.columnField?.column ?? null);
    this.pivotValueField.set(config.values[0]?.column ?? null);
    this.pivotAggregate.set(config.values[0]?.aggregate ?? 'SUM');
    const excel = this.doc()?.excel;
    const sheet = this.currentSheet();
    if (excel) {
      this.pivotResult.set(buildWorkbookPivot(excel, this.selectedSheet(), { ...config, sourceSheet: this.pivotSourceSheet() ?? this.selectedSheet() }));
    } else if (sheet) {
      this.pivotResult.set(buildPivot(sheet, config));
    }
  }

  private initPivotDefaults(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    let dataMaxRow = Math.max(sheet.maxRow, 2);
    const lastLabel = String(sheet.cells.get(`A${dataMaxRow}`)?.value ?? '').trim();
    if (dataMaxRow > 2 && /^(tổng|total)$/i.test(lastLabel)) dataMaxRow -= 1;
    const maxCol = Math.max(sheet.maxCol, 2);
    this.pivotSource.set(`A1:${numberToColumn(maxCol)}${dataMaxRow}`);
    this.pivotRowField.set(1);
    this.pivotColumnField.set(null);
    this.pivotValueField.set(Math.min(2, maxCol));
    this.pivotAggregate.set('SUM');
    this.buildPivotFromFields();
  }

  toggleCf(): void {
    if (this.cfOpen()) {
      this.cfOpen.set(false);
      return;
    }
    this.closeExcelPanels('cf');
    this.cfRange.set(this.excelRange() || this.selectedCell());
    this.cfOpen.set(true);
  }

  applyConditionalFormatting(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    const scaleColors =
      this.cfColorScalePreset() === 'g-y-r' ? ['#63be7b', '#ffeb84', '#f8696b']
        : this.cfColorScalePreset() === 'r-g' ? ['#f8696b', '#63be7b']
          : this.cfColorScalePreset() === 'b-w-r' ? ['#5a8ac6', '#ffffff', '#f8696b']
            : ['#f8696b', '#ffeb84', '#63be7b'];
    const input: ConditionalRuleInput = {
      range: this.cfRange(),
      type: this.cfType(),
      operator: this.cfOperator(),
      value: this.cfValue(),
      value2: this.cfValue2(),
      text: this.cfText(),
      color: this.cfColor(),
      colors: scaleColors,
      gradient: this.cfGradient(),
      rank: this.cfRank(),
      percent: this.cfPercent(),
      bottom: this.cfBottom(),
      aboveAverage: this.cfAboveAverage(),
      iconSetName: this.cfIconSet(),
    };
    this.pushExcelHistory();
    if (addConditionalRule(sheet, input)) {
      this.afterExcelChange();
    }
  }

  moveExcelCfRule(index: number, delta: -1 | 1): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (moveConditionalRule(sheet, index, index + delta)) {
      this.afterExcelChange();
    }
  }

  toggleDv(): void {
    if (this.dvOpen()) {
      this.dvOpen.set(false);
      return;
    }
    this.closeExcelPanels('dv');
    this.dvRange.set(this.excelRange() || this.selectedCell());
    this.dvOpen.set(true);
  }

  applyDataValidation(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    const rawF1 = this.dvFormula1().trim();
    const normalizedF1 = this.dvType() === 'list' && rawF1 && !rawF1.startsWith('=') && !(rawF1.startsWith('"') && rawF1.endsWith('"'))
      ? `"${rawF1}"`
      : rawF1;
    const input: ValidationRuleInput = {
      ranges: this.dvRange(),
      type: this.dvType(),
      operator: this.dvOperator(),
      formula1: normalizedF1,
      formula2: this.dvFormula2(),
      allowBlank: this.dvAllowBlank(),
      errorStyle: this.dvErrorStyle(),
      errorTitle: this.dvErrorTitle() || undefined,
      errorMessage: this.dvMessage() || undefined,
      promptTitle: this.dvPromptTitle() || undefined,
      promptMessage: this.dvPromptMessage() || undefined,
      showInputMessage: Boolean(this.dvPromptTitle() || this.dvPromptMessage()),
    };
    this.pushExcelHistory();
    if (addValidationRule(sheet, input)) {
      this.afterExcelChange();
    }
  }

  toggleTable(): void {
    if (this.tableOpen()) {
      this.tableOpen.set(false);
      return;
    }
    this.closeExcelPanels('table');
    this.tableOpen.set(true);
    const analysis = this.excelAnalysis();
    this.tableList.set([...analysis.tables]);
    const first = analysis.tables[0];
    if (first) this.selectTable(first);
  }

  toggleExcelFormat(): void {
    if (this.excelFormatOpen()) {
      this.excelFormatOpen.set(false);
      return;
    }
    this.closeExcelPanels('excelFormat');
    this.excelFormatOpen.set(true);
  }

  toggleExcelData(): void {
    if (this.excelDataOpen()) {
      this.excelDataOpen.set(false);
      return;
    }
    this.closeExcelPanels('excelData');
    this.excelDataOpen.set(true);
  }

  toggleExcelComments(): void {
    if (this.excelCommentsOpen()) {
      this.excelCommentsOpen.set(false);
      return;
    }
    this.closeExcelPanels('excelComments');
    this.excelCommentsOpen.set(true);
    this.excelCommentDraft.set(this.currentSheet()?.comments?.get(this.selectedCell())?.text ?? '');
  }

  toggleExcelStats(): void {
    if (this.excelStatsOpen()) {
      this.excelStatsOpen.set(false);
      return;
    }
    this.closeExcelPanels('excelStats');
    this.excelStatsOpen.set(true);
  }

  selectedExcelRefs(): string[] {
    const raw = normalizeRange(this.excelRange());
    if (!raw) return [this.selectedCell()];
    const [a, b] = raw.split(':');
    const start = parseCellRef(a);
    const end = parseCellRef(b ?? a);
    if (!start || !end) return [this.selectedCell()];
    const r1 = Math.min(start.row, end.row);
    const r2 = Math.max(start.row, end.row);
    const c1 = Math.min(start.col, end.col);
    const c2 = Math.max(start.col, end.col);
    const refs: string[] = [];
    const maxCells = 2500;
    for (let r = r1; r <= r2; r++) {
      for (let c = c1; c <= c2; c++) {
        refs.push(`${numberToColumn(c)}${r}`);
        if (refs.length >= maxCells) return refs;
      }
    }
    return refs.length ? refs : [this.selectedCell()];
  }

  private captureExcelSnapshot() {
    const excel = this.doc()?.excel;
    if (!excel) return null;
    return {
      sheets: excel.sheets.map((sheet) => ({
        name: sheet.name,
        cells: [...sheet.cells.entries()].map(([ref, cell]) => [
          ref,
          { ...cell, style: cell.style ? { ...cell.style } : undefined },
        ] as [string, ExcelCell]),
        merges: [...sheet.merges],
        maxRow: sheet.maxRow,
        maxCol: sheet.maxCol,
        colWidths: sheet.colWidths ? [...sheet.colWidths.entries()] : undefined,
        rowHeights: sheet.rowHeights ? [...sheet.rowHeights.entries()] : undefined,
        freeze: sheet.freeze ? { ...sheet.freeze } : undefined,
        tabColor: sheet.tabColor,
        protected: sheet.protected,
      })),
      selectedSheet: this.selectedSheet(),
      selectedCell: this.selectedCell(),
      excelRange: this.excelRange(),
    };
  }

  private pushExcelHistory(): void {
    const snap = this.captureExcelSnapshot();
    if (!snap) return;
    this.excelUndoStack.push(snap);
    if (this.excelUndoStack.length > 40) this.excelUndoStack.shift();
    this.excelRedoStack = [];
    this.excelHistoryTick.update((v) => v + 1);
  }

  private restoreExcelSnapshot(snap: ReturnType<OfficeWebappComponent['captureExcelSnapshot']>): void {
    const doc = this.doc();
    const excel = doc?.excel;
    if (!doc || !excel || !snap) return;
    const restoredSheets: ExcelSheet[] = snap.sheets.map((item, idx) => {
      const existing = excel.sheets[idx];
      const sheet: ExcelSheet = existing
        ? { ...existing }
        : { name: item.name, cells: new Map(), merges: [], maxRow: 0, maxCol: 0 };
      sheet.name = item.name;
      sheet.cells = new Map(item.cells.map(([ref, cell]) => [ref, { ...cell, style: cell.style ? { ...cell.style } : undefined }]));
      sheet.merges = [...item.merges];
      sheet.maxRow = item.maxRow;
      sheet.maxCol = item.maxCol;
      sheet.colWidths = item.colWidths ? new Map(item.colWidths) : undefined;
      sheet.rowHeights = item.rowHeights ? new Map(item.rowHeights) : undefined;
      sheet.freeze = item.freeze ? { ...item.freeze } : undefined;
      sheet.tabColor = item.tabColor;
      sheet.protected = item.protected;
      rebuildSheetData(sheet);
      recalculateSheet(sheet, excel);
      return sheet;
    });
    excel.sheets = restoredSheets;
    this.doc.set({ ...doc, excel: { ...excel, sheets: restoredSheets } });
    this.selectedSheet.set(Math.min(snap.selectedSheet, Math.max(0, restoredSheets.length - 1)));
    this.selectedCell.set(snap.selectedCell);
    this.excelRange.set(snap.excelRange);
    this.excelFormulaDraftText.set(null);
    this.excelHistoryTick.update((v) => v + 1);
    this.afterExcelChange();
  }

  undoExcel(): void {
    const snap = this.excelUndoStack.pop();
    if (!snap) return;
    const current = this.captureExcelSnapshot();
    if (current) this.excelRedoStack.push(current);
    this.restoreExcelSnapshot(snap);
  }

  redoExcel(): void {
    const snap = this.excelRedoStack.pop();
    if (!snap) return;
    const current = this.captureExcelSnapshot();
    if (current) this.excelUndoStack.push(current);
    this.restoreExcelSnapshot(snap);
  }

  applyExcelFormat(input: Partial<CellStyle>): void {
    const doc = this.doc()?.excel;
    const sheet = this.currentSheet();
    if (!doc || !sheet || this.excelReadOnly()) return;
    const refs = this.selectedExcelRefs();
    if (!refs.length) return;
    this.pushExcelHistory();
    for (const ref of refs) {
      const position = parseCellRef(ref);
      if (!position) continue;
      if (!sheet.cells.has(ref)) {
        sheet.cells.set(ref, {
          ref, row: position.row, col: position.col, value: '', type: 'empty',
        });
      }
      applyCellStyle(doc, sheet, ref, input);
    }
    rebuildSheetData(sheet);
    this.afterExcelChange();
  }

  applyExcelBorderPreset(
    preset: 'all' | 'outside' | 'thickOutside' | 'bottom' | 'top' | 'left' | 'right' | 'bottomDouble' | 'topBottom' | 'topThickBottom' | 'none',
  ): void {
    const doc = this.doc()?.excel;
    const sheet = this.currentSheet();
    if (!doc || !sheet || this.excelReadOnly()) return;
    const color = this.excelBorderColor();
    const lineStyle = this.excelBorderLineStyle();
    if (preset === 'none') {
      this.applyExcelFormat({
        border: false, borderTop: false, borderRight: false, borderBottom: false, borderLeft: false,
        borderDoubleBottom: false, borderThick: false, borderColor: undefined, borderStyle: undefined,
      });
      this.activePopover.set(null);
      return;
    }
    if (preset === 'outside' || preset === 'thickOutside') {
      const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
      if (bounds) {
        this.pushExcelHistory();
        const thick = preset === 'thickOutside' || lineStyle === 'medium';
        for (let r = bounds.r1; r <= bounds.r2; r++) {
          for (let c = bounds.c1; c <= bounds.c2; c++) {
            const ref = `${numberToColumn(c)}${r}`;
            if (!sheet.cells.has(ref)) sheet.cells.set(ref, { ref, row: r, col: c, value: '', type: 'empty' });
            applyCellStyle(doc, sheet, ref, {
              borderTop: r === bounds.r1,
              borderBottom: r === bounds.r2,
              borderLeft: c === bounds.c1,
              borderRight: c === bounds.c2,
              borderThick: thick,
              borderColor: color,
              borderStyle: lineStyle,
            });
          }
        }
        rebuildSheetData(sheet);
        this.afterExcelChange();
        this.activePopover.set(null);
        return;
      }
    }
    const map: Record<string, Partial<CellStyle>> = {
      all: { border: true, borderTop: true, borderRight: true, borderBottom: true, borderLeft: true, borderDoubleBottom: false, borderThick: lineStyle === 'medium', borderColor: color, borderStyle: lineStyle },
      bottom: { borderBottom: true, borderColor: color, borderStyle: lineStyle },
      top: { borderTop: true, borderColor: color, borderStyle: lineStyle },
      left: { borderLeft: true, borderColor: color, borderStyle: lineStyle },
      right: { borderRight: true, borderColor: color, borderStyle: lineStyle },
      bottomDouble: { borderBottom: true, borderDoubleBottom: true, borderColor: color },
      topBottom: { borderTop: true, borderBottom: true, borderColor: color, borderStyle: lineStyle },
      topThickBottom: { borderTop: true, borderBottom: true, borderThick: true, borderColor: color },
    };
    this.applyExcelFormat(map[preset] ?? { border: true });
    this.activePopover.set(null);
  }

  toggleExcelFormatPainter(): void {
    if (this.excelFormatPainter()) {
      this.excelFormatPainter.set(null);
      return;
    }
    this.excelFormatPainter.set({ ...this.selectedExcelStyle() });
  }

  private buildExcelClipboardMatrix(): string[][] {
    const sheet = this.currentSheet();
    if (!sheet) return [];
    const raw = normalizeRange(this.excelRange());
    const [a, b] = (raw ?? this.selectedCell()).split(':');
    const s = parseCellRef(a);
    const e = parseCellRef(b ?? a);
    if (!s || !e) return [];
    const r1 = Math.min(s.row, e.row);
    const r2 = Math.max(s.row, e.row);
    const c1 = Math.min(s.col, e.col);
    const c2 = Math.max(s.col, e.col);
    const rows: string[][] = [];
    for (let r = r1; r <= r2 && rows.length < 200; r++) {
      const line: string[] = [];
      for (let c = c1; c <= c2 && line.length < 52; c++) {
        const cell = sheet.cells.get(`${numberToColumn(c)}${r}`);
        line.push(cell?.formula ?? cell?.value ?? '');
      }
      rows.push(line);
    }
    return rows;
  }

  private buildExcelRichClipboardMatrix(): Array<Array<{ raw: string; value: string; formula?: string; style?: CellStyle; colWidth?: number }>> {
    const sheet = this.currentSheet();
    if (!sheet) return [];
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!bounds) return [];
    const rows: Array<Array<{ raw: string; value: string; formula?: string; style?: CellStyle; colWidth?: number }>> = [];
    for (let r = bounds.r1; r <= bounds.r2 && rows.length < 200; r++) {
      const line: Array<{ raw: string; value: string; formula?: string; style?: CellStyle; colWidth?: number }> = [];
      for (let c = bounds.c1; c <= bounds.c2 && line.length < 52; c++) {
        const cell = sheet.cells.get(`${numberToColumn(c)}${r}`);
        line.push({
          raw: cell?.formula ?? cell?.value ?? '',
          value: cell ? cellDisplayValue(cell) : '',
          formula: cell?.formula,
          style: cell?.style ? { ...cell.style } : undefined,
          colWidth: sheet.colWidths?.get(c),
        });
      }
      rows.push(line);
    }
    return rows;
  }

  copyExcelSelection(): void {
    this.excelRichClipboard = this.buildExcelRichClipboardMatrix();
    this.excelInternalClipboard = this.buildExcelClipboardMatrix();
    const active = parseCellRef(this.selectedCell());
    const normalized = normalizeRange(this.excelRange()) ?? this.selectedCell();
    const firstRef = normalized.split(':')[0];
    this.excelClipboardSourceCell = parseCellRef(firstRef) ?? active;
    this.excelClipboardCut.set(null);
    this.excelClipboardRange.set(normalized);
    this.excelGrid?.copySelection();
  }

  cutExcelSelection(): void {
    if (this.excelReadOnly()) return;
    this.excelRichClipboard = this.buildExcelRichClipboardMatrix();
    this.excelInternalClipboard = this.buildExcelClipboardMatrix();
    const normalized = normalizeRange(this.excelRange()) ?? this.selectedCell();
    const firstRef = normalized.split(':')[0];
    this.excelClipboardSourceCell = parseCellRef(firstRef);
    this.excelGrid?.copySelection();
    this.excelClipboardCut.set(this.excelRange());
    this.excelClipboardRange.set(normalized);
    this.clearExcelCell('contents');
  }

  pasteSpecialExcel(mode: 'values' | 'formulas' | 'formats' | 'transpose' | 'colWidths'): void {
    this.activePopover.set(null);
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    const anchor = parseCellRef(this.selectedCell());
    if (!sheet || !excelDoc || !anchor || this.excelReadOnly()) return;
    const matrix = this.excelRichClipboard;
    if (!matrix.length) return;
    this.pushExcelHistory();
    if (mode === 'colWidths') {
      const firstRow = matrix[0] ?? [];
      if (!sheet.colWidths) sheet.colWidths = new Map();
      firstRow.forEach((item, offset) => {
        if (item.colWidth) sheet.colWidths!.set(anchor.col + offset, item.colWidth);
      });
      this.afterExcelChange();
      return;
    }
    const rowCount = mode === 'transpose' ? (matrix[0]?.length ?? 0) : matrix.length;
    const colCount = mode === 'transpose' ? matrix.length : (matrix[0]?.length ?? 0);
    for (let rOff = 0; rOff < rowCount; rOff++) {
      for (let cOff = 0; cOff < colCount; cOff++) {
        const entry = mode === 'transpose' ? matrix[cOff]?.[rOff] : matrix[rOff]?.[cOff];
        if (!entry) continue;
        const targetRef = `${numberToColumn(anchor.col + cOff)}${anchor.row + rOff}`;
        if (mode === 'formats') {
          if (entry.style) {
            if (!sheet.cells.has(targetRef)) {
              sheet.cells.set(targetRef, { ref: targetRef, row: anchor.row + rOff, col: anchor.col + cOff, value: '', type: 'empty' });
            }
            applyCellStyle(excelDoc, sheet, targetRef, entry.style);
          }
          continue;
        }
        if (mode === 'values') {
          this.writeGridCell(sheet, targetRef, entry.value, excelDoc);
        } else {
          const src = this.excelClipboardSourceCell;
          const dRow = mode === 'transpose' ? (anchor.row + rOff) - (src?.row ?? anchor.row) : anchor.row - (src?.row ?? anchor.row);
          const dCol = mode === 'transpose' ? (anchor.col + cOff) - (src?.col ?? anchor.col) : anchor.col - (src?.col ?? anchor.col);
          const raw = entry.formula ? shiftFormulaRefs(entry.formula, dRow, dCol) : entry.raw;
          this.writeGridCell(sheet, targetRef, raw, excelDoc);
          if (mode === 'transpose' && entry.style) applyCellStyle(excelDoc, sheet, targetRef, entry.style);
        }
      }
    }
    rebuildSheetData(sheet);
    if (!this.excelManualCalc()) recalculateWorkbook(excelDoc);
    this.afterExcelChange();
  }

  onGridClipboardAction(action: 'copy' | 'cut' | 'paste'): void {
    if (action === 'copy') this.copyExcelSelection();
    else if (action === 'cut') this.cutExcelSelection();
    else void this.pasteExcelSelection();
  }

  async pasteExcelSelection(): Promise<void> {
    if (this.excelReadOnly()) return;
    const wasCut = Boolean(this.excelClipboardCut());
    const internalTsv = this.excelInternalClipboard.map((r) => r.join('\t')).join('\n');
    let externalText = '';
    try {
      externalText = await navigator.clipboard.readText();
    } catch {
      // Clipboard API may be denied cleanly; fall back to internal buffer below.
    }
    const norm = externalText
      ? externalText.replace(/\r\n/g, '\n').replace(/\r/g, '\n').replace(/\n+$/, '')
      : '';
    if (norm && (!this.excelClipboardRange() || norm !== internalTsv)) {
      this.excelClipboardSourceCell = null;
      this.excelGrid?.emitPaste(externalText);
    } else if (this.excelInternalClipboard.length) {
      this.onGridPaste({ ref: this.selectedCell(), rows: this.excelInternalClipboard });
    }
    if (wasCut) {
      this.excelClipboardCut.set(null);
      this.excelClipboardRange.set(null);
    }
  }

  clearExcelClipboard(): void {
    this.excelClipboardRange.set(null);
    this.excelClipboardCut.set(null);
  }

  formulaBarValue(): string {
    return this.excelFormulaDraftText() ?? this.selectedCellValue();
  }

  private formulaInputEl(): HTMLInputElement | HTMLTextAreaElement | null {
    return this.hostRef.nativeElement.querySelector<HTMLInputElement | HTMLTextAreaElement>('.op-formula-input');
  }

  onFormulaInput(value: string): void {
    const input = this.formulaInputEl();
    this.pointPickSpan = null;
    this.excelFormulaDraftText.set(value);
    this.excelFormulaCursor.set(input?.selectionStart ?? value.length);
    this.excelFormulaAcIndex.set(0);
  }

  onFormulaBarCursor(): void {
    const input = this.formulaInputEl();
    if (!input) return;
    this.pointPickSpan = null;
    this.excelFormulaCursor.set(input.selectionStart ?? (input.value ?? '').length);
  }

  onFormulaBarKeydown(event: KeyboardEvent): void {
    const acList = this.excelFormulaAutocomplete();
    if (acList.length > 0 && ['ArrowUp', 'ArrowDown', 'Tab', 'Enter', 'Escape'].includes(event.key)) {
      event.preventDefault();
      this.handleFormulaAutocompleteKey(event.key as 'ArrowUp' | 'ArrowDown' | 'Tab' | 'Enter' | 'Escape', false);
      return;
    }
    if (event.key === 'F4') {
      event.preventDefault();
      const text = this.formulaBarValue();
      if (!text.startsWith('=')) return;
      const input = this.formulaInputEl();
      const cursor = input?.selectionStart ?? this.excelFormulaCursor();
      const cycled = toggleRefAbsoluteAtCursor(text, cursor);
      this.excelFormulaDraftText.set(cycled.formula);
      this.excelFormulaCursor.set(cycled.end);
      setTimeout(() => input?.setSelectionRange(cycled.end, cycled.end), 0);
      return;
    }
    if (event.altKey && event.key === 'Enter') {
      event.preventDefault();
      const text = this.formulaBarValue();
      const input = this.formulaInputEl();
      const start = input?.selectionStart ?? this.excelFormulaCursor();
      const end = input?.selectionEnd ?? start;
      const next = `${text.slice(0, start)}\n${text.slice(end)}`;
      this.excelFormulaExpanded.set(true);
      this.excelFormulaDraftText.set(next);
      this.excelFormulaCursor.set(start + 1);
      setTimeout(() => this.formulaInputEl()?.setSelectionRange(start + 1, start + 1), 0);
      return;
    }
    if (event.key === 'Enter') {
      event.preventDefault();
      this.commitFormulaBar(event.ctrlKey || event.metaKey);
      return;
    }
    if (event.key === 'Escape') {
      event.preventDefault();
      this.cancelFormulaBar();
    }
  }

  onGridAutocompleteKey(key: 'ArrowUp' | 'ArrowDown' | 'Tab' | 'Enter' | 'Escape'): void {
    this.handleFormulaAutocompleteKey(key, true);
  }

  private handleFormulaAutocompleteKey(key: 'ArrowUp' | 'ArrowDown' | 'Tab' | 'Enter' | 'Escape', inline: boolean): void {
    const list = this.excelFormulaAutocomplete();
    if (!list.length) return;
    if (key === 'ArrowDown') {
      this.excelFormulaAcIndex.update((i) => (i + 1) % list.length);
    } else if (key === 'ArrowUp') {
      this.excelFormulaAcIndex.update((i) => (i - 1 + list.length) % list.length);
    } else if (key === 'Escape') {
      this.excelFormulaCursor.set(0);
    } else if (key === 'Tab' || key === 'Enter') {
      const picked = list[this.excelFormulaAcIndex()] ?? list[0];
      if (picked) this.pickFormulaAutocomplete(picked.name, picked.kind, inline);
    }
  }

  pickFormulaAutocomplete(name: string, kind: 'func' | 'name', fromInline = this.excelEditing()): void {
    const text = this.formulaBarValue();
    const cursor = Math.min(text.length, this.excelFormulaCursor());
    const parsed = parseActiveCallAtCursor(text, cursor);
    const start = parsed ? parsed.tokenStart : cursor;
    const end = parsed ? parsed.tokenEnd : cursor;
    const insertText = kind === 'func' ? `${name}(` : name;
    const next = text.slice(0, start) + insertText + text.slice(end);
    const nextCursor = start + insertText.length;
    this.pointPickSpan = null;
    this.excelFormulaDraftText.set(next);
    this.excelFormulaCursor.set(nextCursor);
    this.excelFormulaAcIndex.set(0);
    if (fromInline && this.excelGrid) {
      this.excelGrid.suppressBlurOnce();
      this.excelGrid.setEditorText(next, nextCursor);
    } else {
      setTimeout(() => {
        const input = this.formulaInputEl();
        if (input) {
          input.focus();
          input.setSelectionRange(nextCursor, nextCursor);
        }
      }, 0);
    }
  }

  commitFormulaBar(fillSelection = false): void {
    this.commitFormula(this.formulaBarValue(), fillSelection ? this.selectedExcelRefs() : undefined);
    this.excelGrid?.cancelEditor();
    this.excelGrid?.focus();
  }

  cancelFormulaBar(): void {
    this.pointPickSpan = null;
    this.excelFormulaDraftText.set(null);
    this.excelGrid?.cancelEditor();
    this.excelGrid?.focus();
  }

  insertExcelFunction(fnName: string): void {
    this.activePopover.set(null);
    const current = this.formulaBarValue();
    const cursor = this.excelFormulaCursor();
    const next = current.startsWith('=')
      ? `${current.slice(0, cursor)}${fnName}(${current.slice(cursor)}`
      : `=${fnName}(`;
    const nextCursor = current.startsWith('=') ? cursor + fnName.length + 1 : next.length;
    this.pointPickSpan = null;
    this.excelFormulaDraftText.set(next);
    this.excelFormulaCursor.set(nextCursor);
    if (this.excelEditing() && this.excelGrid) {
      this.excelGrid.suppressBlurOnce();
      this.excelGrid.setEditorText(next, nextCursor);
    } else {
      setTimeout(() => {
        const input = this.formulaInputEl();
        if (input) {
          input.focus();
          input.setSelectionRange(nextCursor, nextCursor);
        }
      }, 0);
    }
  }

  traceExcelPrecedents(): void {
    const sheet = this.currentSheet();
    const ref = this.selectedCell();
    if (!sheet) return;
    const preds = tracePrecedents(sheet, ref);
    this.excelTraceArrows.set(preds.map((from) => ({ from, to: ref, kind: 'precedent' as const })));
    this.drawGrid();
  }

  traceExcelDependents(): void {
    const sheet = this.currentSheet();
    const ref = this.selectedCell();
    if (!sheet) return;
    const deps = traceDependents(sheet, ref);
    this.excelTraceArrows.set(deps.map((to) => ({ from: ref, to, kind: 'dependent' as const })));
    this.drawGrid();
  }

  clearExcelTraceArrows(): void {
    this.excelTraceArrows.set([]);
    this.drawGrid();
  }

  fillExcelDown(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    const normalized = normalizeRange(this.excelRange());
    if (normalized) {
      const [sa, sb] = normalized.split(':');
      const a = parseCellRef(sa);
      const b = parseCellRef(sb);
      if (a && b && Math.abs(a.row - b.row) >= 1) {
        const r1 = Math.min(a.row, b.row);
        const r2 = Math.max(a.row, b.row);
        const c1 = Math.min(a.col, b.col);
        const c2 = Math.max(a.col, b.col);
        this.onGridFillRange({
          source: `${numberToColumn(c1)}${r1}:${numberToColumn(c2)}${r1}`,
          target: `${numberToColumn(c1)}${r1}:${numberToColumn(c2)}${r2}`,
        });
        return;
      }
    }
    const pos = parseCellRef(this.selectedCell());
    if (!pos || pos.row <= 1) return;
    const above = `${numberToColumn(pos.col)}${pos.row - 1}`;
    this.onGridFillRange({ source: above, target: `${above}:${this.selectedCell()}` });
  }

  fillExcelRight(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    const normalized = normalizeRange(this.excelRange());
    if (normalized) {
      const [sa, sb] = normalized.split(':');
      const a = parseCellRef(sa);
      const b = parseCellRef(sb);
      if (a && b && Math.abs(a.col - b.col) >= 1) {
        const r1 = Math.min(a.row, b.row);
        const r2 = Math.max(a.row, b.row);
        const c1 = Math.min(a.col, b.col);
        const c2 = Math.max(a.col, b.col);
        this.onGridFillRange({
          source: `${numberToColumn(c1)}${r1}:${numberToColumn(c1)}${r2}`,
          target: `${numberToColumn(c1)}${r1}:${numberToColumn(c2)}${r2}`,
        });
        return;
      }
    }
    const pos = parseCellRef(this.selectedCell());
    if (!pos || pos.col <= 1) return;
    const left = `${numberToColumn(pos.col - 1)}${pos.row}`;
    this.onGridFillRange({ source: left, target: `${left}:${this.selectedCell()}` });
  }

  insertCurrentExcelDate(kind: 'date' | 'time'): void {
    if (this.excelReadOnly()) return;
    const now = new Date();
    if (kind === 'date') {
      const iso = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
      this.commitFormula(iso);
    } else {
      const tm = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;
      this.commitFormula(tm);
    }
  }

  freezeExcelSelection(): void {
    const sheet = this.currentSheet();
    const position = parseCellRef(this.selectedCell());
    if (!sheet || !position) return;
    this.pushExcelHistory();
    setFreezePane(sheet, Math.max(0, position.row - 1), Math.max(0, position.col - 1));
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  freezeExcelTopRow(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.pushExcelHistory();
    setFreezePane(sheet, 1, 0);
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  freezeExcelFirstCol(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.pushExcelHistory();
    setFreezePane(sheet, 0, 1);
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  unfreezeExcelPanes(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.pushExcelHistory();
    clearFreezePane(sheet);
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  setExcelViewMode(mode: 'normal' | 'pageLayout' | 'pageBreakPreview'): void {
    this.excelViewMode.set(mode);
    this.drawGrid();
  }

  setExcelZoom(value: number): void {
    this.setWordZoom(value);
    setTimeout(() => this.drawGrid(), 0);
  }

  exportExcelCsv(): void {
    this.fileMenuOpen.set(false);
    const doc = this.doc();
    if (!doc?.excel) return;
    const base = doc.fileName.replace(/\.[^.]+$/, '');
    this.downloadBytes(saveCsv(doc.excel, this.selectedSheet()), `${base}.csv`, 'text/csv;charset=utf-8');
  }

  setExcelNumberFormat(value: string): void {
    this.applyExcelFormat({ numberFormat: value === 'General' ? undefined : value });
  }

  growExcelFont(delta: number): void {
    const current = this.selectedExcelStyle().sizePt ?? 11;
    this.applyExcelFormat({ sizePt: Math.max(8, Math.min(72, current + delta)) });
  }

  toggleExcelBorder(): void {
    this.applyExcelFormat({ border: !this.selectedExcelStyle().border });
  }

  toggleFreezePane(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    if (sheet.freeze) {
      clearFreezePane(sheet);
    } else {
      const position = parseCellRef(this.selectedCell());
      if (!position) return;
      setFreezePane(sheet, Math.max(0, position.row - 1), Math.max(0, position.col - 1));
    }
    this.afterExcelChange();
  }

  /** Resolves the sortable block around the current selection (Excel current-region behaviour). */
  private resolveExcelSortRange(): SortRangeOptions | null {
    const sheet = this.currentSheet();
    if (!sheet || !sheet.maxRow || !sheet.maxCol) return null;
    const bounds = rangeBounds(this.excelRange());
    if (!bounds) return null;
    let firstRow = bounds.r1;
    let lastRow = bounds.r2;
    let firstCol = bounds.c1;
    let lastCol = bounds.c2;
    // A single cell, a single column or a single row is not a safe sort block: sorting only
    // that slice would desynchronise the neighbouring columns. Expand to Excel's current region.
    const blockSelection = bounds.r1 < bounds.r2 && bounds.c1 < bounds.c2;
    if (!blockSelection) {
      const active = parseCellRef(this.selectedCell());
      const region = active ? currentRegion(sheet, active.row, active.col) : null;
      if (region) {
        firstRow = region.firstRow;
        lastRow = region.lastRow;
        firstCol = region.firstCol;
        lastCol = region.lastCol;
      } else {
        firstRow = 1;
        lastRow = Math.max(sheet.maxRow, 1);
        firstCol = 1;
        lastCol = Math.max(sheet.maxCol, 1);
      }
    }
    // A banner row merged across the whole block (common title above the header) is not sortable data.
    if (this.excelSortHasHeader() && firstRow < lastRow && this.excelRowIsBanner(sheet, firstRow, firstCol, lastCol)) {
      firstRow += 1;
    }
    // A trailing totals/subtotals row is part of the current region, but Excel keeps it
    // attached to the table instead of mixing it into the sorted data rows.
    while (lastRow > firstRow && this.excelRowIsSummary(sheet, lastRow, firstCol, lastCol)) {
      lastRow -= 1;
    }
    return {
      firstRow,
      lastRow,
      firstCol,
      lastCol,
      hasHeader: this.excelSortHasHeader() && lastRow > firstRow,
    };
  }

  private excelRowIsSummary(sheet: ExcelSheet, row: number, firstCol: number, lastCol: number): boolean {
    let hasLabel = false;
    let hasAggregate = false;
    for (let col = firstCol; col <= lastCol; col++) {
      const cell = sheet.cells.get(`${numberToColumn(col)}${row}`);
      if (!cell) continue;
      if (cell.value.trim() && !cell.formula) hasLabel = true;
      const formula = (cell.formula ?? '').toUpperCase();
      if (/\b(?:SUM|SUBTOTAL|AGGREGATE)\s*\(/.test(formula)) hasAggregate = true;
    }
    return hasLabel && hasAggregate;
  }

  private excelRowIsBanner(sheet: ExcelSheet, row: number, firstCol: number, lastCol: number): boolean {
    return sheet.merges.some((merge) => {
      const parts = merge.split(':');
      const start = parts[0] ? parseCellRef(parts[0]) : null;
      if (!start) return false;
      const end = parts[1] ? parseCellRef(parts[1]) : start;
      if (!end) return false;
      return start.row === row && end.row === row && start.col <= firstCol && end.col >= lastCol;
    });
  }

  /** Sorts rows physically move formulas, so recompute cached values afterwards. */
  private recalculateExcelAfterSort(): void {
    if (this.excelManualCalc()) return;
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet) return;
    if (excel) recalculateWorkbook(excel);
    else recalculateSheet(sheet);
    for (const cell of sheet.cells.values()) {
      if (!cell.spillParent) this.updateCellNode(sheet, cell);
    }
  }

  private applyExcelSort(keys: SortKey[], range: SortRangeOptions | null): boolean {
    const sheet = this.currentSheet();
    if (!sheet || !keys.length || !range || this.excelReadOnly()) return false;
    this.pushExcelHistory();
    this.excelLastSort.set(keys);
    this.excelLastSortRange.set(range);
    const sorted = sortSheetRange(sheet, keys, range);
    this.recalculateExcelAfterSort();
    this.afterExcelChange();
    return sorted;
  }

  sortExcel(ascending: boolean): void {
    const position = parseCellRef(this.selectedCell());
    if (!position) return;
    this.excelSortAscending.set(ascending);
    this.applyExcelSort([{ column: position.col, ascending }], this.resolveExcelSortRange());
  }

  customSortExcel(): void {
    const position = parseCellRef(this.selectedCell());
    if (!position) return;
    const keys: SortKey[] = [{ column: position.col, ascending: this.excelSortAscending() }];
    const secondary = this.excelSecondarySort();
    if (secondary > 0 && secondary !== position.col) keys.push({ column: secondary, ascending: this.excelSortAscending() });
    this.applyExcelSort(keys, this.resolveExcelSortRange());
  }

  reapplyExcelSort(): void {
    const keys = this.excelLastSort();
    if (!keys?.length) return;
    this.applyExcelSort(keys, this.excelLastSortRange() ?? this.resolveExcelSortRange());
  }

  insertExcelCells(direction: 'right' | 'down'): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    insertCells(sheet, this.selectedCell(), direction);
    this.afterExcelChange();
  }

  deleteExcelCells(direction: 'left' | 'up'): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    deleteCells(sheet, this.selectedCell(), direction);
    this.afterExcelChange();
  }

  insertExcelRow(): void {
    const sheet = this.currentSheet();
    const position = parseCellRef(this.selectedCell());
    if (!sheet || !position || this.excelReadOnly()) return;
    this.pushExcelHistory();
    insertRow(sheet, position.row);
    this.afterExcelChange();
  }

  deleteExcelRow(): void {
    const sheet = this.currentSheet();
    const position = parseCellRef(this.selectedCell());
    if (!sheet || !position || this.excelReadOnly()) return;
    this.pushExcelHistory();
    deleteRow(sheet, position.row);
    this.afterExcelChange();
  }

  insertExcelColumn(): void {
    const sheet = this.currentSheet();
    const position = parseCellRef(this.selectedCell());
    if (!sheet || !position || this.excelReadOnly()) return;
    this.pushExcelHistory();
    insertColumn(sheet, position.col);
    this.afterExcelChange();
  }

  deleteExcelColumn(): void {
    const sheet = this.currentSheet();
    const position = parseCellRef(this.selectedCell());
    if (!sheet || !position || this.excelReadOnly()) return;
    this.pushExcelHistory();
    deleteColumn(sheet, position.col);
    this.afterExcelChange();
  }

  autoSumExcel(): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    autoSum(sheet, this.selectedCell(), this.excelRange());
    if (excel) recalculateWorkbook(excel);
    else recalculateSheet(sheet);
    for (const c of sheet.cells.values()) { if (!c.spillParent) this.updateCellNode(sheet, c); }
    this.excelFormulaDraftText.set(null);
    this.afterExcelChange();
  }

  clearExcelCell(mode: 'contents' | 'formats' | 'all' | 'comments' | 'hyperlinks'): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    const refs = this.selectedExcelRefs();
    if (mode === 'comments') {
      for (const ref of refs) {
        const c = sheet.cells.get(ref);
        if (c) delete c.note;
        sheet.comments?.delete(ref);
      }
      if (excel) writeSheetComments(excel.packageEntries ?? new Map(), sheet);
    } else if (mode === 'hyperlinks') {
      for (const ref of refs) {
        const c = sheet.cells.get(ref);
        if (c) delete c.hyperlink;
        sheet.hyperlinks?.delete(ref);
      }
    } else {
      for (const ref of refs) clearCell(sheet, ref, mode);
    }
    if (!this.excelManualCalc()) {
      if (excel) recalculateWorkbook(excel);
      else recalculateSheet(sheet);
    }
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  applyMergeMode(mode: 'center' | 'across' | 'cells' | 'unmerge'): void {
    this.activePopover.set(null);
    const sheet = this.currentSheet();
    const doc = this.doc()?.excel;
    if (!sheet || !doc || this.excelReadOnly()) return;
    if (mode === 'unmerge') { this.unmergeExcelRange(); return; }
    if (mode === 'center') { this.mergeExcelRange(); return; }
    const range = normalizeRange(this.excelRange()) ?? `${this.selectedCell()}:${this.selectedCell()}`;
    const bounds = rangeBounds(range);
    if (!bounds) return;
    this.pushExcelHistory();
    if (mode === 'across') {
      for (let r = bounds.r1; r <= bounds.r2; r++) {
        mergeRange(sheet, `${numberToColumn(bounds.c1)}${r}:${numberToColumn(bounds.c2)}${r}`);
      }
    } else {
      mergeRange(sheet, range);
    }
    this.afterExcelChange();
  }

  mergeExcelRange(): void {
    const sheet = this.currentSheet();
    const doc = this.doc()?.excel;
    if (!sheet || !doc || this.excelReadOnly()) return;
    this.pushExcelHistory();
    const range = normalizeRange(this.excelRange()) ?? `${this.selectedCell()}:${this.selectedCell()}`;
    mergeAndCenter(doc, sheet, range);
    this.afterExcelChange();
  }

  unmergeExcelRange(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    unmergeRange(sheet, this.excelRange());
    this.afterExcelChange();
  }

  toggleExcelWrap(): void {
    this.applyExcelFormat({ wrapText: !this.selectedExcelStyle().wrapText });
  }

  indentExcel(delta: number): void {
    const current = this.selectedExcelStyle().indent ?? 0;
    this.applyExcelFormat({ indent: Math.max(0, Math.min(15, current + delta)) });
  }

  changeExcelDecimals(delta: number): void {
    const current = this.selectedExcelStyle().numberFormat ?? '0.00';
    const decimals = (current.split('.')[1] ?? '').replace(/[^0]/g, '').length;
    const next = Math.max(0, Math.min(6, decimals + delta));
    const format = next === 0 ? '0' : `0.${'0'.repeat(next)}`;
    this.setExcelNumberFormat(format);
  }

  applyExcelStylePreset(
    preset:
      | 'normal' | 'good' | 'bad' | 'neutral' | 'total'
      | 'heading1' | 'heading2' | 'heading3' | 'heading4' | 'title'
      | 'input' | 'output' | 'calculation' | 'accent1' | 'accent2' | 'accent3',
  ): void {
    const sheet = this.currentSheet();
    const doc = this.doc()?.excel;
    if (!sheet || !doc || this.excelReadOnly()) return;
    const styleMap: Record<string, Partial<CellStyle>> = {
      normal: {},
      good: { fill: '#C6EFCE', color: '#006100' },
      bad: { fill: '#FFC7CE', color: '#9C0006' },
      neutral: { fill: '#FFEB9C', color: '#9C6500' },
      total: { fill: '#E2EFDA', color: '#1F4E79', bold: true, borderTop: true, borderBottom: true, borderDoubleBottom: true },
      heading1: { color: '#1F4E79', bold: true, sizePt: 15, borderBottom: true, borderThick: true, borderColor: '#4472C4' },
      heading2: { color: '#1F4E79', bold: true, sizePt: 13, borderBottom: true, borderThick: true, borderColor: '#8EAADB' },
      heading3: { color: '#1F4E79', bold: true, sizePt: 11, borderBottom: true, borderColor: '#8EAADB' },
      heading4: { color: '#1F4E79', bold: true, sizePt: 11 },
      title: { color: '#1F4E79', bold: true, sizePt: 18 },
      input: { fill: '#FFCC99', color: '#3F3F76', border: true, borderColor: '#7F7F7F' },
      output: { fill: '#F2F2F2', color: '#3F3F3F', bold: true, border: true, borderColor: '#3F3F3F' },
      calculation: { fill: '#F2F2F2', color: '#FA7D00', bold: true, border: true, borderColor: '#7F7F7F' },
      accent1: { fill: '#4472C4', color: '#FFFFFF' },
      accent2: { fill: '#ED7D31', color: '#FFFFFF' },
      accent3: { fill: '#70AD47', color: '#FFFFFF' },
    };
    this.pushExcelHistory();
    for (const ref of this.selectedExcelRefs()) {
      const previousFormat = styleOfCell(sheet.cells.get(ref)).numberFormat;
      clearCell(sheet, ref, 'formats');
      const input: Partial<CellStyle> = { ...(styleMap[preset] ?? {}) };
      if (previousFormat) input.numberFormat = previousFormat;
      if (Object.keys(input).length) applyCellStyle(doc, sheet, ref, input);
    }
    rebuildSheetData(sheet);
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  deleteExcelConditionalRule(index: number): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    if (removeConditionalRule(sheet, index)) this.afterExcelChange();
  }

  clearExcelConditionalRules(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    if (clearConditionalRules(sheet)) this.afterExcelChange();
  }

  addExcelDefinedName(): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    if (addDefinedName(excel, this.excelNameDraft(), this.excelFormulaDraft(), this.selectedSheet())) {
      this.excelNameDraft.set('');
      this.afterExcelChange();
    }
  }

  deleteExcelDefinedName(name: string): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    if (removeDefinedName(excel, name)) this.afterExcelChange();
  }

  toggleExcelSheetProtection(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.readingView()) return;
    if (sheet.protected || sheet.protectionOptions?.paused) {
      setSheetProtection(sheet, false);
      this.excelProtectPanelOpen.set(false);
      this.afterExcelChange();
      return;
    }
    this.openExcelProtectionPanel();
  }

  openExcelProtectionPanel(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const options = sheet.protectionOptions ?? {};
    this.excelProtectPassword.set('');
    this.excelProtectAllowFormat.set(options.allowFormatCells === true);
    this.excelProtectAllowInsertRows.set(options.allowInsertRows === true);
    this.excelProtectAllowInsertCols.set(options.allowInsertCols === true);
    this.excelProtectAllowDeleteRows.set(options.allowDeleteRows === true);
    this.excelProtectAllowDeleteCols.set(options.allowDeleteCols === true);
    this.excelProtectAllowSort.set(options.allowSort !== false);
    this.excelProtectAllowAutoFilter.set(options.allowAutoFilter !== false);
    this.closeExcelPanels('excelProtect');
    this.excelProtectPanelOpen.set(true);
  }

  toggleExcelProtectionPanel(): void {
    if (this.excelProtectPanelOpen()) {
      this.excelProtectPanelOpen.set(false);
      return;
    }
    this.openExcelProtectionPanel();
  }

  applyExcelSheetProtection(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const password = this.excelProtectPassword().trim();
    setSheetProtection(sheet, true, {
      passwordHash: password ? hashExcelPassword(password) : sheet.protectionOptions?.passwordHash,
      allowFormatCells: this.excelProtectAllowFormat(),
      allowInsertRows: this.excelProtectAllowInsertRows(),
      allowInsertCols: this.excelProtectAllowInsertCols(),
      allowDeleteRows: this.excelProtectAllowDeleteRows(),
      allowDeleteCols: this.excelProtectAllowDeleteCols(),
      allowSort: this.excelProtectAllowSort(),
      allowAutoFilter: this.excelProtectAllowAutoFilter(),
    });
    this.excelProtectPassword.set('');
    this.excelProtectPanelOpen.set(false);
    this.afterExcelChange();
  }

  removeExcelSheetProtection(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    setSheetProtection(sheet, false);
    this.excelProtectPanelOpen.set(false);
    this.afterExcelChange();
  }

  toggleExcelPauseProtection(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    pauseSheetProtection(sheet, !this.excelProtectionPaused());
    this.afterExcelChange();
  }

  toggleExcelCellLocked(): void {
    this.applyExcelFormat({ locked: this.selectedExcelStyle().locked === false });
  }

  toggleExcelCellHidden(): void {
    this.applyExcelFormat({ hidden: !this.selectedExcelStyle().hidden });
  }

  openExcelReviewPanel(kind: 'spelling' | 'a11y' | 'perf'): void {
    this.closeExcelPanels('excelReview');
    this.excelReviewPanel.set(this.excelReviewPanel() === kind ? null : kind);
  }

  closeExcelReviewPanel(): void {
    this.excelReviewPanel.set(null);
  }

  goToExcelIssue(issue: { sheetIndex?: number; ref?: string }): void {
    if (issue.sheetIndex !== undefined) this.selectSheet(issue.sheetIndex);
    if (issue.ref) {
      this.selectedCell.set(issue.ref);
      this.excelRange.set(issue.ref);
    }
    this.drawGrid();
  }

  fixExcelSpellIssue(issue: ExcelSpellIssue): void {
    const sheet = this.currentSheet();
    if (!sheet || !issue.suggestion || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (applyExcelSpellFix(sheet, issue)) this.afterExcelChange();
  }

  ignoreExcelSpelling(issue: ExcelSpellIssue): void {
    const next = new Set(this.excelReviewIgnored());
    next.add(issue.word.toLowerCase());
    this.excelReviewIgnored.set(next);
  }

  createExcelThread(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const text = this.excelThreadDraft().trim();
    if (!text) return;
    this.pushExcelHistory();
    addThreadReply(sheet, this.selectedCell(), this.authorName(), text);
    this.excelThreadDraft.set('');
    this.excelCommentDraft.set(text);
    this.afterExcelChange();
  }

  replyExcelThread(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const text = this.excelThreadReplyDraft().trim();
    if (!text) return;
    this.pushExcelHistory();
    addThreadReply(sheet, this.selectedCell(), this.authorName(), text);
    this.excelThreadReplyDraft.set('');
    this.afterExcelChange();
  }

  toggleExcelThreadResolved(): void {
    const sheet = this.currentSheet();
    const thread = this.selectedExcelThread();
    if (!sheet || !thread) return;
    this.pushExcelHistory();
    setThreadResolved(sheet, thread.ref, !thread.resolved);
    this.afterExcelChange();
  }

  removeExcelThread(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.pushExcelHistory();
    if (deleteExcelThread(sheet, this.selectedCell())) this.afterExcelChange();
  }

  nextExcelThread(delta: number): void {
    const threads = this.excelAllThreads();
    if (!threads.length) return;
    const current = threads.findIndex((item) => item.thread.ref === this.selectedCell() && item.sheetIndex === this.selectedSheet());
    const next = (current + delta + threads.length) % threads.length;
    const target = threads[next];
    this.selectSheet(target.sheetIndex);
    this.selectedCell.set(target.thread.ref);
    this.excelRange.set(target.thread.ref);
    this.drawGrid();
  }

  createExcelNamedView(): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet || !excel?.analysis) return;
    const name = (this.excelSheetViewDraft().trim() || `View ${this.excelNamedViews().length + 1}`);
    const view = captureSheetView(name, {
      filter: this.excelFilter(),
      filterValue: this.excelFilterValue(),
      sortLevels: this.excelSortLevels(),
      hiddenRows: sheet.hiddenRows ? [...sheet.hiddenRows] : [],
      hiddenCols: sheet.hiddenCols ? [...sheet.hiddenCols] : [],
      selectedCell: this.selectedCell(),
      viewMode: this.excelViewMode(),
    });
    const views = this.excelNamedViews().filter((item) => item.name !== view.name).concat(view);
    saveSheetViews(excel, excel.analysis, this.selectedSheet(), views);
    this.excelActiveSheetView.set(view.name);
    this.excelSheetViewDraft.set('');
    this.afterExcelChange();
  }

  switchExcelNamedView(name: string): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const view = this.excelNamedViews().find((item) => item.name === name);
    if (!view) return;
    applyViewToSheet(sheet, view);
    this.excelFilter.set(view.filter ?? null);
    this.excelFilterValue.set(view.filterValue ?? '');
    this.excelSortLevels.set(view.sortLevels?.length ? view.sortLevels : [{ column: 1, ascending: true }]);
    this.excelViewMode.set(view.viewMode ?? 'normal');
    this.selectedCell.set(view.selectedCell ?? 'A1');
    this.excelRange.set(view.selectedCell ?? 'A1');
    this.excelActiveSheetView.set(name);
    this.afterExcelChange();
    this.drawGrid();
  }

  exitExcelNamedView(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    exitSheetView(sheet);
    this.excelFilter.set(null);
    this.excelFilterValue.set('');
    this.excelActiveSheetView.set(null);
    this.afterExcelChange();
  }

  deleteExcelNamedView(name: string): void {
    const excel = this.doc()?.excel;
    if (!excel?.analysis) return;
    const views = this.excelNamedViews().filter((item) => item.name !== name);
    saveSheetViews(excel, excel.analysis, this.selectedSheet(), views);
    if (this.excelActiveSheetView() === name) this.excelActiveSheetView.set(null);
    this.afterExcelChange();
  }

  toggleExcelFocusCell(): void {
    this.excelFocusCell.update((value) => !value);
  }

  toggleExcelNavigationPane(): void {
    this.closeExcelPanels();
    this.excelNavPaneOpen.update((value) => !value);
  }

  toggleExcelImmersiveReader(): void {
    this.closeExcelPanels();
    this.excelImmersiveOpen.update((value) => !value);
    this.excelImmersiveRow.set(Math.max(1, parseCellRef(this.selectedCell())?.row ?? 1));
  }

  stepExcelImmersiveRow(delta: number): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const next = Math.min(Math.max(1, this.excelImmersiveRow() + delta), Math.max(1, sheet.maxRow));
    this.excelImmersiveRow.set(next);
    this.selectedCell.set(`A${next}`);
    this.excelRange.set(`A${next}`);
    this.drawGrid();
  }

  immersiveRowCells(): Array<{ ref: string; value: string }> {
    const sheet = this.currentSheet();
    if (!sheet) return [];
    const row = this.excelImmersiveRow();
    const out: Array<{ ref: string; value: string }> = [];
    for (let col = 1; col <= Math.max(1, sheet.maxCol); col++) {
      const ref = `${numberToColumn(col)}${row}`;
      const cell = sheet.cells.get(ref);
      if (cell && (cell.value || cell.formula)) out.push({ ref, value: cell.formula ? `${cell.formula} = ${cell.value}` : cell.value });
    }
    return out;
  }

  async toggleExcelFullScreen(): Promise<void> {
    try {
      if (document.fullscreenElement) {
        await document.exitFullscreen();
        this.excelFullScreen.set(false);
      } else {
        await document.documentElement.requestFullscreen();
        this.excelFullScreen.set(true);
      }
    } catch {
      this.excelFullScreen.update((value) => !value);
    }
  }

  openExcelNewWindow(): void {
    window.open(window.location.href, '_blank', 'noopener');
  }

  toggleExcelInkMode(): void {
    this.excelInkMode.update((value) => !value);
    if (this.excelInkMode()) this.setTab('draw', true);
  }

  setExcelInkTool(tool: 'pen' | 'highlighter' | 'eraser' | 'action'): void {
    this.excelInkTool.set(tool);
    this.excelInkMode.set(true);
  }

  onExcelInkDown(event: PointerEvent): void {
    if (!this.excelInkMode()) return;
    const target = event.currentTarget as SVGSVGElement;
    target.setPointerCapture?.(event.pointerId);
    const point = { x: event.offsetX, y: event.offsetY };
    const tool = this.excelInkTool();
    if (tool === 'eraser') {
      const sheet = this.currentSheet();
      if (!sheet) return;
      const hit = (sheet.inkStrokes ?? []).find((stroke) => stroke.points.some((p) => Math.hypot(p.x - point.x, p.y - point.y) <= stroke.width + 8));
      if (hit && removeExcelInkStroke(sheet, hit.id)) this.afterExcelChange();
      return;
    }
    const color = tool === 'highlighter' ? this.excelInkColor() : this.excelInkColor();
    this.excelInkDrawing = { id: 'preview', sheetIndex: this.selectedSheet(), tool, color, width: this.excelInkWidth(), points: [point] };
    event.preventDefault();
  }

  onExcelInkMove(event: PointerEvent): void {
    if (!this.excelInkDrawing) return;
    this.excelInkDrawing.points.push({ x: event.offsetX, y: event.offsetY });
    this.excelTick.update((value) => value + 1);
    event.preventDefault();
  }

  onExcelInkUp(): void {
    if (!this.excelInkDrawing) return;
    const excel = this.doc()?.excel;
    const stroke = this.excelInkDrawing;
    this.excelInkDrawing = null;
    if (!excel || stroke.points.length < 2) return;
    this.pushExcelHistory();
    addExcelInkStroke(excel, this.selectedSheet(), {
      tool: stroke.tool, color: stroke.color, width: stroke.width, points: stroke.points,
    });
    this.afterExcelChange();
  }

  cancelExcelInkStroke(): void {
    this.excelInkDrawing = null;
    this.excelTick.update((value) => value + 1);
  }

  clearExcelInkStrokes(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.pushExcelHistory();
    clearExcelInk(sheet);
    this.afterExcelChange();
  }

  inkPolyline(stroke: ExcelInkStroke): string {
    return inkPolyline(stroke);
  }

  excelInkOverlayStrokes(): ExcelInkStroke[] {
    return this.excelInkDrawing ? [...this.excelInkStrokes(), this.excelInkDrawing] : this.excelInkStrokes();
  }

  toggleExcelWorkbookProtection(): void {
    const excel = this.doc()?.excel;
    if (!excel || this.readingView()) return;
    setWorkbookProtection(excel, !workbookProtected(excel));
    this.afterExcelChange();
  }

  toggleExcelShowFormulas(): void {
    this.excelShowFormulas.update((value) => !value);
    this.drawGrid();
  }

  calculateExcel(): void {
    const sheet = this.currentSheet();
    const doc = this.doc()?.excel;
    if (!sheet || !doc) return;
    if (this.excelCalcWorkerEnabled() && excelCalcWorkerAvailable()) {
      void this.calculateExcelInWorker();
      return;
    }
    recalculateSheet(sheet, doc);
    for (const c of sheet.cells.values()) { if (!c.spillParent) this.updateCellNode(sheet, c); }
    this.afterExcelChange();
  }

  async calculateExcelInWorker(): Promise<void> {
    const sheet = this.currentSheet();
    const doc = this.doc()?.excel;
    if (!sheet || !doc) return;
    const started = performance.now();
    const result = await recalcDocumentInWorker(doc, this.selectedSheet());
    if (!result) {
      recalculateSheet(sheet, doc);
    } else {
      applyWorkerValues(sheet, result);
      this.excelCalcDurationMs.set(result.durationMs);
    }
    for (const c of sheet.cells.values()) { if (!c.spillParent) this.updateCellNode(sheet, c); }
    this.afterExcelChange();
    if (!result) this.excelCalcDurationMs.set(Math.round(performance.now() - started));
  }

  toggleExcelCalcWorker(): void {
    this.excelCalcWorkerEnabled.update((value) => !value);
  }

  calculateExcelWorkbook(): void {
    const doc = this.doc()?.excel;
    if (!doc) return;
    recalculateWorkbook(doc);
    for (const sheet of doc.sheets) {
      for (const c of sheet.cells.values()) { if (!c.spillParent) this.updateCellNode(sheet, c); }
    }
    this.afterExcelChange();
  }

  toggleExcelManualCalc(): void {
    this.excelManualCalc.update((value) => !value);
  }

  saveExcelComment(): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet || !excel) return;
    const ref = this.selectedCell();
    if (!sheet.comments) sheet.comments = new Map();
    const text = this.excelCommentDraft().trim();
    if (!text) {
      sheet.comments.delete(ref);
    } else {
      sheet.comments.set(ref, { ref, author: this.authorName(), text });
    }
    writeSheetComments(excel.packageEntries ?? new Map(), sheet);
    this.afterExcelChange();
  }

  deleteExcelComment(): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet || !excel) return;
    sheet.comments?.delete(this.selectedCell());
    this.excelCommentDraft.set('');
    writeSheetComments(excel.packageEntries ?? new Map(), sheet);
    this.afterExcelChange();
  }

  nextExcelComment(delta: number): void {
    const comments = this.excelComments();
    if (!comments.length) return;
    const next = (this.excelCommentIndex() + delta + comments.length) % comments.length;
    this.excelCommentIndex.set(next);
    this.selectedCell.set(comments[next].ref);
    this.excelCommentDraft.set(comments[next].text);
    this.drawGrid();
  }

  applyExcelFilter(): void {
    const position = parseCellRef(this.selectedCell());
    if (!position) return;
    this.excelColFilterSelected.set(null);
    this.excelFilter.set({ column: position.col, value: this.excelFilterValue() });
    this.afterExcelChange();
  }

  clearExcelFilter(): void {
    this.excelFilter.set(null);
    this.excelFilterValue.set('');
    this.excelColFilterSelected.set(null);
    this.excelColFilterSearch.set('');
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  openExcelColFilter(event: MouseEvent): void {
    const pos = parseCellRef(this.selectedCell());
    if (!pos) return;
    this.openExcelColFilterAt(pos.col);
    this.openPopover('excelColFilterMenu', event, false, 240);
  }

  /** Opens the per-column value filter for `col`, anchoring the popover at a point. */
  openExcelColFilterAt(col: number, clientX?: number, clientY?: number): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    const startRow = this.excelSortStartRow();
    const vals = uniqueColumnValues(sheet, col, startRow);
    const changingColumn = this.excelColFilterCol() !== col;
    this.excelColFilterCol.set(col);
    this.excelColFilterValues.set(vals);
    this.excelColFilterSearch.set('');
    const current = this.excelColFilterSelected();
    if (changingColumn || !current) {
      this.excelColFilterSelected.set(new Set(vals));
    } else {
      const allowed = new Set(vals.filter((value) => current.has(value)));
      this.excelColFilterSelected.set(allowed);
    }
    if (clientX !== undefined && clientY !== undefined) {
      this.openPopoverAtPoint('excelColFilterMenu', clientX, clientY, 240);
    }
  }

  /** Column letter for templates (component members are the only things templates can see). */
  // Used by the sort/filter drawer to label the active filter column (e.g. "B: 2/4").
  columnLetter(col: number): string {
    return numberToColumn(col);
  }

  /** Funnel click on a column header (emitted by the canvas grid). */
  onGridFilterMenu(event: { col: number; x: number; y: number }): void {
    if (this.excelReadOnly()) return;
    const ref = `${numberToColumn(event.col)}1`;
    this.selectedCell.set(ref);
    this.excelRange.set(ref);
    this.excelGrid?.setSelection(ref);
    this.openExcelColFilterAt(event.col, event.x, event.y);
  }

  /** Opens the column filter from the cell context menu. */
  excelContextFilter(): void {
    const menu = this.excelContextMenu();
    this.excelContextMenu.set(null);
    const pos = menu ? parseCellRef(menu.ref) : null;
    if (!menu || !pos) return;
    this.selectedCell.set(menu.ref);
    this.excelRange.set(menu.ref);
    this.openExcelColFilterAt(pos.col, menu.x, menu.y);
  }

  toggleFilterUniqueValue(value: string): void {
    const next = new Set(this.excelColFilterSelected() ?? this.excelColFilterValues());
    if (next.has(value)) next.delete(value);
    else next.add(value);
    this.excelColFilterSelected.set(next);
    this.afterExcelChange();
  }

  selectAllFilterValues(selectAll: boolean): void {
    this.excelColFilterSelected.set(selectAll ? new Set(this.excelColFilterValues()) : new Set());
    this.afterExcelChange();
  }

  applyColumnValueFilter(): void {
    // Toggling checkboxes filters live; Apply just commits the draft and closes the popover.
    // Selecting every value means "no filter", so clear it to restore all rows.
    const selected = this.excelColFilterSelected();
    if (selected && selected.size === this.excelColFilterValues().length) {
      this.excelColFilterSelected.set(null);
    }
    this.excelFilter.set(null);
    this.activePopover.set(null);
    this.afterExcelChange();
  }

  addSortLevel(): void {
    const levels = this.excelSortLevels();
    const nextCol = (levels[levels.length - 1]?.column ?? 0) + 1;
    this.excelSortLevels.set([...levels, { column: nextCol, ascending: true }]);
  }

  removeSortLevel(index: number): void {
    const levels = this.excelSortLevels();
    if (levels.length <= 1) return;
    this.excelSortLevels.set(levels.filter((_, i) => i !== index));
  }

  updateSortLevelColumn(index: number, col: number): void {
    const val = Math.max(1, Math.round(col || 1));
    this.excelSortLevels.update((list) => list.map((item, i) => (i === index ? { ...item, column: val } : item)));
  }

  updateSortLevelDir(index: number, ascending: boolean): void {
    this.excelSortLevels.update((list) => list.map((item, i) => (i === index ? { ...item, ascending } : item)));
  }

  applyMultiColumnSort(): void {
    const keys: SortKey[] = this.excelSortLevels().filter((k) => k.column >= 1);
    if (!keys.length) return;
    this.applyExcelSort(keys, this.resolveExcelSortRange());
  }

  fillExcelDirection(dir: 'down' | 'right' | 'up' | 'left'): void {
    this.activePopover.set(null);
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !excelDoc || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (dir === 'down') {
      const r2 = bounds.r2 === bounds.r1 ? bounds.r1 + 1 : bounds.r2;
      for (let c = bounds.c1; c <= bounds.c2; c++) {
        const src = sheet.cells.get(`${numberToColumn(c)}${bounds.r1}`);
        const raw = src?.formula ?? src?.value ?? '';
        for (let r = bounds.r1 + 1; r <= r2; r++) {
          const val = src?.formula ? shiftFormulaRefs(src.formula, r - bounds.r1, 0) : raw;
          this.writeGridCell(sheet, `${numberToColumn(c)}${r}`, val, excelDoc);
        }
      }
    } else if (dir === 'right') {
      const c2 = bounds.c2 === bounds.c1 ? bounds.c1 + 1 : bounds.c2;
      for (let r = bounds.r1; r <= bounds.r2; r++) {
        const src = sheet.cells.get(`${numberToColumn(bounds.c1)}${r}`);
        const raw = src?.formula ?? src?.value ?? '';
        for (let c = bounds.c1 + 1; c <= c2; c++) {
          const val = src?.formula ? shiftFormulaRefs(src.formula, 0, c - bounds.c1) : raw;
          this.writeGridCell(sheet, `${numberToColumn(c)}${r}`, val, excelDoc);
        }
      }
    } else if (dir === 'up') {
      for (let c = bounds.c1; c <= bounds.c2; c++) {
        const src = sheet.cells.get(`${numberToColumn(c)}${bounds.r2}`);
        const raw = src?.formula ?? src?.value ?? '';
        for (let r = bounds.r1; r < bounds.r2; r++) {
          const val = src?.formula ? shiftFormulaRefs(src.formula, r - bounds.r2, 0) : raw;
          this.writeGridCell(sheet, `${numberToColumn(c)}${r}`, val, excelDoc);
        }
      }
    } else {
      for (let r = bounds.r1; r <= bounds.r2; r++) {
        const src = sheet.cells.get(`${numberToColumn(bounds.c2)}${r}`);
        const raw = src?.formula ?? src?.value ?? '';
        for (let c = bounds.c1; c < bounds.c2; c++) {
          const val = src?.formula ? shiftFormulaRefs(src.formula, 0, c - bounds.c2) : raw;
          this.writeGridCell(sheet, `${numberToColumn(c)}${r}`, val, excelDoc);
        }
      }
    }
    if (!this.excelManualCalc()) recalculateWorkbook(excelDoc);
    this.afterExcelChange();
  }

  fillExcelSeries(): void {
    this.activePopover.set(null);
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !excelDoc || !bounds || this.excelReadOnly()) return;
    const srcRange = `${numberToColumn(bounds.c1)}${bounds.r1}:${numberToColumn(bounds.c1)}${bounds.r1}`;
    const dstRange = `${numberToColumn(bounds.c1)}${bounds.r1}:${numberToColumn(bounds.c2)}${bounds.r2}`;
    const updates = computeAutoFill(sheet, srcRange, dstRange);
    if (!updates.length) return;
    this.pushExcelHistory();
    for (const u of updates) this.writeGridCell(sheet, u.ref, u.formula ?? u.value, excelDoc);
    if (!this.excelManualCalc()) recalculateWorkbook(excelDoc);
    this.afterExcelChange();
  }

  flashFillExcel(): void {
    this.activePopover.set(null);
    const sheet = this.currentSheet();
    const pos = parseCellRef(this.selectedCell());
    if (!sheet || !pos || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (flashFillColumn(sheet, pos.col, pos.row) > 0) this.afterExcelChange();
  }

  goToSpecialExcel(kind: GoToSpecialKind): void {
    this.activePopover.set(null);
    const sheet = this.currentSheet();
    if (!sheet) return;
    const refs = findSpecialCells(sheet, kind, undefined, parseConditionalRules(sheet));
    if (!refs.length) return;
    this.selectedCell.set(refs[0]);
    this.excelRange.set(refs.length > 1 ? `${refs[0]}:${refs[refs.length - 1]}` : refs[0]);
    this.drawGrid();
  }

  setExcelRowHeight(): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.rowHeights) sheet.rowHeights = new Map();
    const px = Math.max(12, Math.min(400, Math.round(this.excelRowHeightDraft())));
    for (let r = bounds.r1; r <= bounds.r2; r++) sheet.rowHeights.set(r, px);
    this.afterExcelChange();
  }

  autofitExcelRows(): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    for (let r = bounds.r1; r <= bounds.r2; r++) this.excelGrid?.autofitRow(r);
  }

  setExcelColWidth(): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.colWidths) sheet.colWidths = new Map();
    const px = Math.max(20, Math.min(600, Math.round(this.excelColWidthDraft())));
    for (let c = bounds.c1; c <= bounds.c2; c++) sheet.colWidths.set(c, px);
    this.afterExcelChange();
  }

  autofitExcelCols(): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.colWidths) sheet.colWidths = new Map();
    for (let c = bounds.c1; c <= bounds.c2; c++) {
      let maxLen = 8;
      for (let r = 1; r <= sheet.maxRow; r++) {
        const cell = sheet.cells.get(`${numberToColumn(c)}${r}`);
        if (cell?.value) maxLen = Math.max(maxLen, cellDisplayValue(cell).length);
      }
      sheet.colWidths.set(c, Math.min(360, maxLen * 7 + 18));
    }
    this.afterExcelChange();
  }

  toggleHiddenExcelRows(hide: boolean): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.hiddenRows) sheet.hiddenRows = new Set();
    for (let r = bounds.r1; r <= bounds.r2; r++) {
      if (hide) sheet.hiddenRows.add(r);
      else sheet.hiddenRows.delete(r);
    }
    this.afterExcelChange();
  }

  toggleHiddenExcelCols(hide: boolean): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.hiddenCols) sheet.hiddenCols = new Set();
    if (!sheet.colWidths) sheet.colWidths = new Map();
    for (let c = bounds.c1; c <= bounds.c2; c++) {
      if (hide) {
        sheet.hiddenCols.add(c);
        sheet.colWidths.set(c, 0);
      } else {
        sheet.hiddenCols.delete(c);
        if ((sheet.colWidths.get(c) ?? 0) === 0) sheet.colWidths.set(c, 120);
      }
    }
    this.afterExcelChange();
  }

  openExcelFormulaCategory(cat: FormulaCategory, event: MouseEvent): void {
    this.excelFnCategory.set(cat);
    this.excelFnSearch.set('');
    this.openPopover('excelInsertFn', event, false, 340);
  }

  toggleEvalFormula(): void {
    if (this.evalFormulaOpen()) { this.evalFormulaOpen.set(false); return; }
    this.closeExcelPanels('evalFormula');
    this.resetEvalFormula();
    this.evalFormulaOpen.set(true);
  }

  resetEvalFormula(): void {
    const sheet = this.currentSheet();
    const ref = this.selectedCell();
    const cell = sheet?.cells.get(ref);
    const expr = cell?.formula ?? cell?.value ?? '';
    const steps = sheet ? evaluateFormulaSteps(sheet, expr, this.doc()?.excel, ref) : [];
    this.evalFormulaStepsList.set(steps);
    this.evalFormulaStepIdx.set(0);
  }

  stepEvalFormula(): void {
    const steps = this.evalFormulaStepsList();
    if (!steps.length) return;
    this.evalFormulaStepIdx.update((i) => Math.min(steps.length - 1, i + 1));
  }

  toggleWatchWindow(): void {
    if (this.watchWindowOpen()) { this.watchWindowOpen.set(false); return; }
    this.closeExcelPanels('watchWindow');
    this.watchWindowOpen.set(true);
  }

  addWatchCell(): void {
    const idx = this.selectedSheet();
    const ref = this.selectedCell();
    const list = this.excelWatchEntries();
    if (list.some((w) => w.sheetIndex === idx && w.ref === ref)) return;
    this.excelWatchEntries.set([...list, { sheetIndex: idx, ref }]);
  }

  removeWatchCell(index: number): void {
    this.excelWatchEntries.update((list) => list.filter((_, i) => i !== index));
  }

  applyTextToColumnsExcel(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    const range = normalizeRange(this.excelRange()) ?? `${this.selectedCell()}:${this.selectedCell()}`;
    if (textToColumns(sheet, range, this.excelTtcDelimiter() || ',') > 0) this.afterExcelChange();
  }

  applyRemoveDuplicatesExcel(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    const range = normalizeRange(this.excelRange()) ?? `A1:${numberToColumn(Math.max(1, sheet.maxCol))}${Math.max(1, sheet.maxRow)}`;
    removeDuplicates(sheet, range, undefined, this.excelRmDupHasHeader());
    this.afterExcelChange();
  }

  groupExcelSelection(delta: 1 | -1, axis: 'row' | 'col'): void {
    const sheet = this.currentSheet();
    const bounds = rangeBounds(normalizeRange(this.excelRange()) ?? this.selectedCell());
    if (!sheet || !bounds || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (axis === 'row') groupRows(sheet, bounds.r1, bounds.r2, delta);
    else groupCols(sheet, bounds.c1, bounds.c2, delta);
    this.afterExcelChange();
  }

  applySubtotalExcel(): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    computeSubtotal(sheet, this.excelSubtotalGroupCol(), this.excelSubtotalValCol(), this.excelSubtotalFn());
    if (excelDoc && !this.excelManualCalc()) recalculateWorkbook(excelDoc);
    this.afterExcelChange();
  }

  runGoalSeekExcel(): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    if (!sheet || !excelDoc || this.excelReadOnly()) return;
    this.pushExcelHistory();
    const goal = Number(this.excelGoalTargetVal());
    const res = goalSeek(sheet, excelDoc, this.excelGoalTargetRef(), Number.isFinite(goal) ? goal : 0, this.excelGoalChangeRef());
    this.excelGoalStatus.set(`${this.excelGoalChangeRef()}=${res.value.toFixed(4)} -> ${res.targetResult.toFixed(4)}`);
    this.afterExcelChange();
  }

  runDataTableExcel(): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    if (!sheet || !excelDoc || this.excelReadOnly()) return;
    this.pushExcelHistory();
    computeDataTable(sheet, excelDoc, this.excelDataTableRange(), this.excelDataTableRowRef() || undefined, this.excelDataTableColRef() || undefined);
    this.afterExcelChange();
  }

  exportExcelJson(): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.excelJsonPreview.set(exportSheetJson(sheet));
  }

  importExcelJson(): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (importJsonToSheet(sheet, this.excelJsonPreview()) > 0) {
      if (excelDoc && !this.excelManualCalc()) recalculateWorkbook(excelDoc);
      this.afterExcelChange();
    }
  }

  updateExcelFind(value: string): void {
    this.excelFindQuery.set(value);
    this.excelFindIndex.set(0);
  }

  nextExcelFind(delta: number): void {
    const matches = this.excelFindMatches();
    if (!matches.length) return;
    const next = (this.excelFindIndex() + delta + matches.length) % matches.length;
    this.excelFindIndex.set(next);
    this.selectedCell.set(matches[next].ref);
    this.afterExcelChange();
  }

  private afterExcelChange(): void {
    this.excelTick.update((value) => value + 1);
    this.dirty.set(true);
    setTimeout(() => this.drawGrid(), 0);
  }

  createTable(): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    if (!sheet || !excel) return;
    const table = createTableConfig(sheet, this.tableSource(), this.tableName());
    if (!table) return;
    const analysis = this.excelAnalysis();
    analysis.tables.push(table);
    saveAnalysis(excel, analysis);
    this.tableList.set([...analysis.tables]);
    this.tableName.set(`Table${analysis.tables.length + 1}`);
    this.selectTable(table);
    this.dirty.set(true);
  }

  selectTable(table: SavedTable): void {
    this.activeTableId.set(table.id);
    this.tableColumns.set(table.columns);
    this.slicerColumn.set(table.columns[0] ?? '');
    this.refreshSlicerSelection(table);
    this.refreshTablePreview(table);
  }

  chooseSlicerColumn(column: string): void {
    this.slicerColumn.set(column);
    const table = this.tableList().find((item) => item.id === this.activeTableId());
    if (table) {
      this.refreshSlicerSelection(table);
      this.refreshTablePreview(table);
    }
  }

  slicerChoices(): string[] {
    const sheet = this.currentSheet();
    const table = this.tableList().find((item) => item.id === this.activeTableId());
    if (!sheet || !table) return [];
    const column = table.columns.indexOf(this.slicerColumn());
    return column < 0 ? [] : slicerValues(sheet, table, column);
  }

  toggleSlicerValue(value: string): void {
    const sheet = this.currentSheet();
    const excel = this.doc()?.excel;
    const table = this.tableList().find((item) => item.id === this.activeTableId());
    if (!sheet || !excel || !table) return;
    const analysis = this.excelAnalysis();
    let slicer = analysis.slicers.find((item) => item.tableId === table.id && item.column === this.slicerColumn());
    if (!slicer) {
      slicer = { id: `slicer-${Date.now().toString(36)}`, tableId: table.id, column: this.slicerColumn(), selected: [] };
      analysis.slicers.push(slicer);
    }
    slicer.selected = slicer.selected.includes(value)
      ? slicer.selected.filter((item) => item !== value)
      : [...slicer.selected, value];
    saveAnalysis(excel, analysis);
    this.slicerSelected.set([...slicer.selected]);
    this.refreshTablePreview(table);
    this.dirty.set(true);
  }

  clearSlicers(): void {
    const excel = this.doc()?.excel;
    const table = this.tableList().find((item) => item.id === this.activeTableId());
    if (!excel || !table) return;
    const analysis = this.excelAnalysis();
    analysis.slicers = analysis.slicers.filter((item) => item.tableId !== table.id);
    saveAnalysis(excel, analysis);
    this.slicerSelected.set([]);
    this.refreshTablePreview(table);
    this.dirty.set(true);
  }

  private refreshSlicerSelection(table: SavedTable): void {
    const slicer = this.excelAnalysis().slicers.find((item) => item.tableId === table.id && item.column === this.slicerColumn());
    this.slicerSelected.set([...(slicer?.selected ?? [])]);
  }

  private refreshTablePreview(table: SavedTable): void {
    const sheet = this.currentSheet();
    if (!sheet) return;
    this.tablePreview.set(filterTableRows(sheet, table, this.excelAnalysis().slicers));
  }

  activeExcelTable(): SavedTable | null {
    return this.tableList().find((t) => t.id === this.activeTableId()) ?? null;
  }

  toggleExcelTableOption(key: 'showHeaderRow' | 'totalRow' | 'showBandedRows' | 'showBandedColumns' | 'showFilterButton'): void {
    const excel = this.doc()?.excel;
    const id = this.activeTableId();
    if (!excel || !id || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    const cur = analysis.tables.find((t) => t.id === id);
    if (!cur) return;
    const currentVal = key === 'showHeaderRow' || key === 'showBandedRows' || key === 'showFilterButton'
      ? cur[key] !== false
      : Boolean(cur[key]);
    const updated = applyTableStyleOptions(analysis, id, { [key]: !currentVal });
    if (updated) {
      saveAnalysis(excel, analysis);
      this.tableList.set([...analysis.tables]);
      this.refreshTablePreview(updated);
      this.dirty.set(true);
    }
  }

  setExcelTableStyle(styleName: string): void {
    const excel = this.doc()?.excel;
    const id = this.activeTableId();
    if (!excel || !id || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    const updated = applyTableStyleOptions(analysis, id, { styleName });
    if (updated) {
      saveAnalysis(excel, analysis);
      this.tableList.set([...analysis.tables]);
      this.dirty.set(true);
    }
  }

  convertActiveTableToRange(): void {
    const excel = this.doc()?.excel;
    const id = this.activeTableId();
    if (!excel || !id || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    if (convertTableToRange(analysis, id)) {
      saveAnalysis(excel, analysis);
      this.tableList.set([...analysis.tables]);
      this.activeTableId.set(analysis.tables[0]?.id ?? null);
      this.slicerSelected.set([]);
      if (analysis.tables[0]) this.selectTable(analysis.tables[0]);
      else {
        this.tableColumns.set([]);
        this.tablePreview.set([]);
      }
      this.dirty.set(true);
    }
  }

  insertExcelPicture(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    const excel = this.doc()?.excel;
    if (!file || !excel || this.excelReadOnly()) return;
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = typeof reader.result === 'string' ? reader.result : '';
      if (!dataUrl) return;
      const analysis = this.excelAnalysis();
      upsertFloatingObject(analysis, {
        id: `pic-${Date.now().toString(36)}`,
        kind: 'picture',
        sheetIndex: this.selectedSheet(),
        x: 88,
        y: 64,
        width: 220,
        height: 150,
        title: file.name,
        dataUrl,
      });
      saveAnalysis(excel, analysis);
      this.afterExcelChange();
    };
    reader.readAsDataURL(file);
  }

  addExcelFloatingShape(shapeType: FloatingShapeKind): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    upsertFloatingObject(analysis, {
      id: `shp-${Date.now().toString(36)}`,
      kind: 'shape',
      shapeType,
      sheetIndex: this.selectedSheet(),
      x: 96 + (analysis.objects?.length ?? 0) * 18,
      y: 72 + (analysis.objects?.length ?? 0) * 18,
      width: 140,
      height: 84,
      fill: '#d9ead3',
      stroke: '#107c41',
      text: '',
    });
    saveAnalysis(excel, analysis);
    this.afterExcelChange();
  }

  addExcelTextBox(): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    upsertFloatingObject(analysis, {
      id: `tb-${Date.now().toString(36)}`,
      kind: 'textbox',
      sheetIndex: this.selectedSheet(),
      x: 108,
      y: 84,
      width: 180,
      height: 88,
      text: 'Text',
    });
    saveAnalysis(excel, analysis);
    this.afterExcelChange();
  }

  addExcelFloatingSlicer(): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    let table = analysis.tables.find((t) => t.id === this.activeTableId()) ?? analysis.tables[0];
    if (!table) {
      const sheet = this.currentSheet();
      if (!sheet) return;
      const created = createTableConfig(sheet, this.excelRange() || 'A1:D4', `Table${analysis.tables.length + 1}`);
      if (!created) return;
      analysis.tables.push(created);
      this.tableList.set([...analysis.tables]);
      this.selectTable(created);
      table = created;
    }
    const col = this.slicerColumn() || table.columns[0] || '';
    upsertFloatingObject(analysis, {
      id: `sl-${Date.now().toString(36)}`,
      kind: 'slicer',
      sheetIndex: this.selectedSheet(),
      x: 340,
      y: 64,
      width: 180,
      height: 180,
      title: col || table.name,
      tableId: table.id,
      slicerCol: col,
    });
    saveAnalysis(excel, analysis);
    this.afterExcelChange();
  }

  slicerValuesForObject(obj: ExcelFloatingObject): string[] {
    const sheet = this.currentSheet();
    const table = this.excelAnalysis().tables.find((t) => t.id === obj.tableId);
    if (!sheet || !table) return [];
    const colIdx = Math.max(0, table.columns.indexOf(obj.slicerCol ?? ''));
    return slicerValues(sheet, table, colIdx);
  }

  isSlicerObjectValueSelected(obj: ExcelFloatingObject, val: string): boolean {
    const slicer = this.excelAnalysis().slicers.find((s) => s.tableId === obj.tableId && s.column === (obj.slicerCol ?? ''));
    return slicer?.selected.includes(val) ?? false;
  }

  toggleSlicerObjectValue(obj: ExcelFloatingObject, val: string): void {
    const excel = this.doc()?.excel;
    if (!excel) return;
    const analysis = this.excelAnalysis();
    const col = obj.slicerCol ?? '';
    let slicer = analysis.slicers.find((s) => s.tableId === obj.tableId && s.column === col);
    if (!slicer && obj.tableId) {
      slicer = { id: `slicer-${Date.now().toString(36)}`, tableId: obj.tableId, column: col, selected: [] };
      analysis.slicers.push(slicer);
    }
    if (!slicer) return;
    slicer.selected = slicer.selected.includes(val) ? slicer.selected.filter((v) => v !== val) : [...slicer.selected, val];
    saveAnalysis(excel, analysis);
    this.slicerSelected.set([...slicer.selected]);
    this.afterExcelChange();
  }

  updateExcelFloatText(id: string, text: string): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    const obj = analysis.objects?.find((o) => o.id === id);
    if (!obj) return;
    obj.text = text;
    saveAnalysis(excel, analysis);
    this.dirty.set(true);
  }

  deleteExcelFloatingObject(id: string): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    if (removeFloatingObject(analysis, id)) {
      saveAnalysis(excel, analysis);
      this.afterExcelChange();
    }
  }

  startExcelFloatDrag(id: string, mode: 'move' | 'resize', event: PointerEvent): void {
    if (this.excelReadOnly()) return;
    const obj = this.excelAnalysis().objects?.find((o) => o.id === id);
    if (!obj) return;
    event.preventDefault();
    event.stopPropagation();
    this.excelFloatDrag = {
      id,
      mode,
      startX: event.clientX,
      startY: event.clientY,
      origX: obj.x,
      origY: obj.y,
      origW: obj.width,
      origH: obj.height,
    };
  }

  addExcelSparkline(): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    const ref = this.selectedCell();
    upsertSparkline(analysis, {
      id: `sp-${this.selectedSheet()}-${ref}`,
      sheetIndex: this.selectedSheet(),
      ref,
      dataRange: this.excelSparklineRange() || 'B2:B5',
      kind: this.excelSparklineType(),
      color: this.excelSparklineColor() || '#107c41',
    });
    saveAnalysis(excel, analysis);
    this.afterExcelChange();
  }

  clearExcelSparkline(): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    const analysis = this.excelAnalysis();
    if (removeSparkline(analysis, this.selectedSheet(), this.selectedCell())) {
      saveAnalysis(excel, analysis);
      this.afterExcelChange();
    }
  }

  toggleExcelCheckboxOnSelection(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    for (const ref of this.selectedExcelRefs()) {
      toggleCellCheckbox(sheet, ref);
    }
    this.afterExcelChange();
  }

  onGridCheckboxToggle(ref: string): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (toggleCellCheckbox(sheet, ref)) this.afterExcelChange();
  }

  openExcelHyperlinkPopover(event?: MouseEvent): void {
    const sheet = this.currentSheet();
    const ref = this.selectedCell();
    const cell = sheet?.cells.get(ref);
    const existing = cell?.hyperlink ?? sheet?.hyperlinks?.get(ref);
    this.excelLinkTarget.set(existing?.target ?? 'https://');
    this.excelLinkLocation.set(existing?.location ?? '');
    this.excelLinkDisplay.set(existing?.display ?? cell?.value ?? '');
    this.excelLinkTooltip.set(existing?.tooltip ?? '');
    if (event) {
      this.openPopover('excelHyperlinkMenu', event, false, 290);
    } else {
      this.positionPopover('excelHyperlinkMenu', { left: 160, right: 320, top: 72, bottom: 112 }, false, 290);
    }
  }

  applyExcelHyperlink(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    const target = this.excelLinkTarget().trim();
    const location = this.excelLinkLocation().trim();
    setCellHyperlink(sheet, this.selectedCell(), {
      target: target && target !== 'https://' ? target : undefined,
      location: location || undefined,
      display: this.excelLinkDisplay().trim() || undefined,
      tooltip: this.excelLinkTooltip().trim() || undefined,
    });
    this.afterExcelChange();
    this.closePopover();
  }

  clearExcelHyperlink(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    this.pushExcelHistory();
    setCellHyperlink(sheet, this.selectedCell(), null);
    this.afterExcelChange();
    this.closePopover();
  }

  onGridHyperlinkOpen(ev: { ref: string; link: ExcelHyperlink }): void {
    const loc = ev.link.location?.trim();
    if (loc) {
      const bang = loc.indexOf('!');
      if (bang > 0) {
        const sName = loc.slice(0, bang).replace(/^'|'$/g, '');
        const targetRef = loc.slice(bang + 1).replace(/\$/g, '');
        const sIdx = this.excel()?.sheets.findIndex((s) => s.name === sName) ?? -1;
        if (sIdx >= 0) this.selectSheet(sIdx);
        if (targetRef) {
          this.selectedCell.set(targetRef);
          this.excelRange.set(targetRef);
        }
      } else {
        const clean = loc.replace(/\$/g, '');
        if (clean) {
          this.selectedCell.set(clean);
          this.excelRange.set(clean);
        }
      }
      this.drawGrid();
      return;
    }
    const target = ev.link.target ? sanitizeLinkUrl(ev.link.target) : null;
    if (target) window.open(target, '_blank', 'noopener,noreferrer');
  }

  applyExcelTheme(themeId: string): void {
    const excel = this.doc()?.excel;
    if (!excel || this.excelReadOnly()) return;
    this.excelPageTheme.set(themeId);
    setWorkbookTheme(excel, themeId);
    this.dirty.set(true);
    this.closePopover();
  }

  applyExcelMargins(preset: MarginPresetId | 'custom'): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    if (preset === 'custom') {
      setCustomPageMargins(sheet, { left: 0.5, right: 0.5, top: 0.6, bottom: 0.6 });
    } else {
      setPageMarginsPreset(sheet, preset);
    }
    this.dirty.set(true);
    this.closePopover();
  }

  applyExcelOrientation(orientation: 'portrait' | 'landscape'): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    setPageOrientation(sheet, orientation);
    this.dirty.set(true);
    this.closePopover();
  }

  applyExcelPaperSize(paperSize: number): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    setPaperSize(sheet, paperSize);
    this.dirty.set(true);
    this.closePopover();
  }

  applyExcelPrintArea(clear = false): void {
    const excel = this.doc()?.excel;
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    setPrintArea(excel, sheet, this.selectedSheet(), clear ? null : (normalizeRange(this.excelRange()) ?? this.selectedCell()));
    this.afterExcelChange();
  }

  insertExcelPageBreak(axis: 'row' | 'col'): void {
    const sheet = this.currentSheet();
    const pos = parseCellRef(this.selectedCell());
    if (!sheet || !pos || this.excelReadOnly()) return;
    insertExcelPageBreak(sheet, axis, axis === 'row' ? pos.row : pos.col);
    this.afterExcelChange();
  }

  removeExcelPageBreak(axis: 'row' | 'col'): void {
    const sheet = this.currentSheet();
    const pos = parseCellRef(this.selectedCell());
    if (!sheet || !pos || this.excelReadOnly()) return;
    removePageBreak(sheet, axis, axis === 'row' ? pos.row : pos.col);
    this.afterExcelChange();
  }

  resetExcelPageBreaks(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    resetAllPageBreaks(sheet);
    this.afterExcelChange();
  }

  applyExcelPrintTitles(): void {
    const excel = this.doc()?.excel;
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    setPrintTitles(excel, sheet, this.selectedSheet(), {
      repeatRows: this.excelPrintTitleRows().trim() || undefined,
      repeatCols: this.excelPrintTitleCols().trim() || undefined,
    });
    this.dirty.set(true);
    this.closePopover();
  }

  applyExcelScale(scale: number): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    setPageScaleToFit(sheet, { scale });
    this.afterExcelChange();
  }

  toggleExcelPrintOption(key: 'printGridLines' | 'printHeadings'): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    const cur = Boolean(sheet.pageSetup?.[key]);
    setPrintOptions(sheet, { [key]: !cur });
    this.afterExcelChange();
  }

  toggleExcelRtl(): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    setSheetRightToLeft(sheet, !(sheet.view?.rightToLeft === true));
    this.afterExcelChange();
  }

  onExcelSheetBgInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file || this.excelReadOnly()) return;
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = typeof reader.result === 'string' ? reader.result : '';
      this.excelSheetBg.set(dataUrl || null);
    };
    reader.readAsDataURL(file);
  }

  clearExcelSheetBg(): void {
    this.excelSheetBg.set(null);
  }

  polyline(points: Array<{ x: number; y: number }>): string {
    return points.map((point) => `${point.x},${point.y}`).join(' ');
  }

  zoomBy(delta: number): void {
    this.zoom.update((value) => Math.min(200, Math.max(50, value + delta)));
    this.scheduleRulerAlign();
  }

  setTab(tab: RibbonTab, fromUser = false): void {
    const same = this.activeTab() === tab;
    this.activeTab.set(tab);
    this.fileMenuOpen.set(false);
    this.fileSubmenu.set(null);
    this.caretMenu.set(null);
    this.activePopover.set(null);
    if (fromUser && this.ribbonMode() === 'tabs') {
      this.ribbonOverlayOpen.update((open) => same ? !open : true);
    } else {
      this.ribbonOverlayOpen.set(false);
    }
    this.scheduleRibbonOverflowMeasure();
  }

  openPopover(kind: WordPopoverKind, event: MouseEvent, alignRight = false, width = 264): void {
    event.stopPropagation();
    if (this.activePopover()?.kind === kind) {
      this.activePopover.set(null);
      return;
    }
    const trigger = event.currentTarget as HTMLElement | null;
    const rect = trigger?.getBoundingClientRect();
    // A trigger inside a hidden ribbon group measures 0x0; anchor the popover to
    // the ribbon overflow button instead of the viewport origin.
    const anchor = rect && (rect.width > 0 || rect.height > 0) ? rect : this.ribbonAnchorRect();
    this.positionPopover(kind, anchor, alignRight, width);
  }

  /** Opens a ribbon control's popover for an entry re-dispatched from a caret menu. */
  openPopoverAt(kind: WordPopoverKind, alignRight = true, width = 264): void {
    this.positionPopover(kind, this.ribbonAnchorRect(), alignRight, width);
  }

  /** Opens a popover anchored at an arbitrary viewport point (e.g. a canvas header funnel). */
  openPopoverAtPoint(kind: WordPopoverKind, x: number, y: number, width = 264): void {
    this.positionPopover(kind, { left: x, right: x, top: y, bottom: y }, false, width);
  }

  private ribbonAnchorRect(): DOMRect {
    const anchor = this.ribbonMenuAnchor();
    if (anchor) return new DOMRect(anchor.x, anchor.y, anchor.width, anchor.height);
    const ribbon = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-ribbon-word, .op-ribbon-excel');
    const rect = ribbon?.getBoundingClientRect();
    return rect
      ? new DOMRect(rect.right - 36, rect.bottom - 34, 30, 28)
      : new DOMRect(8, 40, 30, 28);
  }

  private positionPopover(
    kind: WordPopoverKind,
    rect: { left: number; right: number; top: number; bottom: number },
    alignRight: boolean,
    width: number,
  ): void {
    this.fileMenuOpen.set(false);
    this.fileSubmenu.set(null);
    this.caretMenu.set(null);
    this.wordContextMenu.set(null);
    if (kind === 'tableGrid') {
      this.tableGridHover.set({ rows: 0, cols: 0 });
    }
    if (kind === 'fontPicker') {
      this.fontSearchQuery.set('');
    }
    const rawX = alignRight ? rect.right - width : rect.left;
    const x = Math.round(Math.min(Math.max(8, rawX), Math.max(8, window.innerWidth - width - 8)));
    const preferAbove = kind === 'zoom' || kind === 'goToPage' || kind === 'excelAllSheets'
      || rect.top > window.innerHeight * 0.72;
    const y = preferAbove
      ? Math.max(8, Math.round(rect.top - 120))
      : Math.max(8, Math.min(Math.round(rect.bottom + 4), Math.max(8, window.innerHeight - 120)));
    this.activePopover.set({ kind, x, y, positioned: false });
    this.positionFloatingAfterRender(
      '.op-popover',
      rect,
      alignRight,
      preferAbove,
      4,
      (px, py) => {
        const cur = this.activePopover();
        if (cur?.kind === kind) this.activePopover.set({ ...cur, x: px, y: py, positioned: true });
      },
      () => this.activePopover()?.kind === kind,
      () => {
        const cur = this.activePopover();
        return cur ? { x: cur.x, y: cur.y } : null;
      },
    );
  }

  /**
   * Measures a rendered fixed floating panel (`op-popover`, `op-word-file-dropdown`,
   * `op-rb-menu`) and aligns it accurately to its trigger rect while compensating
   * for any CSS containing-block offset (e.g. transformed/filtered host ancestors).
   */
  private positionFloatingAfterRender(
    selector: string,
    anchorRect: { left: number; right: number; top: number; bottom: number },
    alignRight: boolean,
    preferAbove: boolean,
    gap: number,
    apply: (x: number, y: number, w: number, h: number) => void,
    isOpen: () => boolean,
    getPos: () => { x: number; y: number } | null,
    attempt = 0,
  ): void {
    requestAnimationFrame(() => {
      if (!isOpen()) return;
      const el = this.hostRef.nativeElement.querySelector<HTMLElement>(selector);
      const cur = getPos();
      if (!el || !cur) {
        if (attempt < 2) {
          this.positionFloatingAfterRender(selector, anchorRect, alignRight, preferAbove, gap, apply, isOpen, getPos, attempt + 1);
        }
        return;
      }
      // Measure exact containing-block origin AND true unconstrained natural size
      // at (0, 0) so browser right/bottom edge squeezing never corrupts w/h or offsetX/offsetY.
      const prevLeft = el.style.left;
      const prevTop = el.style.top;
      el.style.left = '0px';
      el.style.top = '0px';
      const originRect = el.getBoundingClientRect();
      el.style.left = prevLeft;
      el.style.top = prevTop;
      const w = originRect.width;
      const h = originRect.height;
      if (w <= 0 || h <= 0) {
        if (attempt < 2) {
          this.positionFloatingAfterRender(selector, anchorRect, alignRight, preferAbove, gap, apply, isOpen, getPos, attempt + 1);
        }
        return;
      }
      const offsetX = Math.round(originRect.left);
      const offsetY = Math.round(originRect.top);
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const rawVx = alignRight ? anchorRect.right - w : anchorRect.left;
      const vx = Math.round(Math.max(8, Math.min(rawVx, Math.max(8, vw - w - 8))));
      const spaceBelow = vh - anchorRect.bottom - 8;
      const spaceAbove = anchorRect.top - 8;
      const placeAbove = preferAbove || (h > spaceBelow && spaceAbove > spaceBelow);
      const rawVy = placeAbove ? anchorRect.top - h - gap : anchorRect.bottom + gap;
      const vy = Math.round(Math.max(8, Math.min(rawVy, Math.max(8, vh - h - 8))));
      apply(vx - offsetX, vy - offsetY, w, h);
    });
  }

  commitFontSizeInput(raw: string): void {
    const parsed = Math.round(Number(raw.trim()));
    if (Number.isFinite(parsed) && parsed >= 8 && parsed <= 72) {
      this.setWordFontSize(parsed);
    }
    if (this.activePopover()?.kind === 'fontSizePicker') {
      this.activePopover.set(null);
    }
  }

  closePopover(): void {
    this.activePopover.set(null);
  }

  insertTableDimensions(rows: number, cols: number): void {
    this.insertRows.set(Math.max(1, Math.min(10, rows)));
    this.insertCols.set(Math.max(1, Math.min(10, cols)));
    this.activePopover.set(null);
    this.insertTableNow();
    const blocks = this.word()?.blocks ?? [];
    for (let i = blocks.length - 1; i >= 0; i--) {
      if (blocks[i]?.kind === 'table') {
        this.activeWordTable.set(i);
        this.activeWordTableRow.set(0);
        this.activeWordTableCell.set(0);
        break;
      }
    }
  }

  applyPageColorSwatch(hex: string | null): void {
    if (!hex) {
      this.clearPageColor();
    } else {
      this.pageColor.set(hex);
      this.applyPageColor();
    }
    this.activePopover.set(null);
  }

  currentAlignmentIcon(): string {
    const align = this.selectedWordParagraph()?.align ?? 'left';
    if (align === 'center') return 'align-center';
    if (align === 'right') return 'align-right';
    if (align === 'justify') return 'align-justify';
    return 'align-left';
  }

  currentStyleLabelKey(): string {
    const value = this.currentWordStyle();
    return this.wordStyleOptions.find((option) => option.value === value)?.labelKey ?? 'office.word.style.normal';
  }

  fitWordPageToViewport(): void {
    const scroller = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-scroll');
    const ws = scroller ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-workspace');
    if (!ws) return;
    const navOffset = !scroller && this.navPaneOpen() && window.innerWidth > 640 ? 280 : 0;
    const commentOffset = !scroller && this.hasRightWordPanel() && window.innerWidth >= 1180 ? 320 : 0;
    const available = Math.max(260, ws.clientWidth - navOffset - commentOffset - 48);
    const firstPage = this.wordPages()[0];
    const pageW = firstPage ? this.wordPageWidth(firstPage) : 816;
    const computedZoom = Math.round((available / pageW) * 100);
    this.setWordZoom(computedZoom);
  }

  fitWholeWordPageToViewport(): void {
    const scroller = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-scroll');
    const ws = scroller ?? this.hostRef.nativeElement.querySelector<HTMLElement>('.op-workspace');
    if (!ws) return;
    const navOffset = !scroller && this.navPaneOpen() && window.innerWidth > 640 ? 280 : 0;
    const commentOffset = !scroller && this.hasRightWordPanel() && window.innerWidth >= 1180 ? 320 : 0;
    const availW = Math.max(260, ws.clientWidth - navOffset - commentOffset - 48);
    const availH = Math.max(240, ws.clientHeight - 48);
    const firstPage = this.wordPages()[0];
    const pageW = firstPage ? this.wordPageWidth(firstPage) : 816;
    const pageH = firstPage ? this.wordPageHeight(firstPage) : 1056;
    const computedZoom = Math.round(Math.min(availW / pageW, availH / pageH) * 100);
    this.setWordZoom(computedZoom);
  }

  openGoToPagePopover(): void {
    const x = Math.round(Math.max(16, Math.min(80, window.innerWidth - 200)));
    const y = Math.round(Math.max(8, window.innerHeight - 256));
    this.activePopover.set({ kind: 'goToPage', x, y });
  }

  currentWordHighlightHex(): string {
    const val = this.currentWordHighlight();
    if (!val || val === 'none') return '#ffff00';
    return this.wordHighlightSwatches.find((s) => s.value === val)?.hex ?? '#ffff00';
  }

  openShareAction(event?: MouseEvent): void {
    this.fileMenuOpen.set(false);
    if (this.erpDocId()) {
      this.openSharePanel();
      return;
    }
    if (event) {
      this.openPopover('shareMenu', event, true, 256);
    } else {
      this.activePopover.set({
        kind: 'shareMenu',
        x: Math.max(8, window.innerWidth - 268),
        y: 84,
      });
    }
  }

  copyShareLink(): void {
    this.activePopover.set(null);
    void navigator.clipboard?.writeText(location.href).catch(() => undefined);
    this.linkToast.set('copied');
    setTimeout(() => this.linkToast.set(null), 2200);
  }

  setRibbonDisplay(mode: RibbonMode): void {
    this.userPinnedRibbonMode = true;
    this.ribbonPreAutoMode = mode;
    this.ribbonMode.set(mode);
    this.activePopover.set(null);
    this.scheduleRibbonOverflowMeasure();
  }

  applyWordListStyle(kind: 'bullet' | 'number', variant: ListVariant): void {
    this.applyWordParagraphFormat({ listType: kind, listVariant: variant });
  }

  acceptOrRejectCurrentRevision(action: 'accept' | 'reject'): void {
    const revisions = this.revisions();
    if (!revisions.length) return;
    const activePara = this.selectedParagraph();
    const hit = (activePara !== null ? revisions.find((r) => r.paragraphIndex === activePara) : undefined)
      ?? revisions[Math.max(0, Math.min(this.revisionIndex(), revisions.length - 1))];
    if (!hit) return;
    if (action === 'accept') this.accept(hit.id);
    else this.reject(hit.id);
  }

  selectSimilarFormattingWord(): void {
    const word = this.word();
    if (!word) return;
    const baseStyle = this.currentWordStyle();
    const baseFont = this.currentWordFont();
    const matchedIndices: number[] = [];
    word.blocks.forEach((block, idx) => {
      if (block.kind !== 'paragraph') return;
      const pStyle = block.paragraph.style ?? 'Normal';
      const pFont = block.paragraph.runs.find((r) => r.font)?.font ?? block.paragraph.fontFamily ?? baseFont;
      if (pStyle === baseStyle && pFont === baseFont) matchedIndices.push(idx);
    });
    if (!matchedIndices.length) {
      this.selectAllWord();
      return;
    }
    const first = matchedIndices[0];
    const last = matchedIndices[matchedIndices.length - 1];
    const lastBlock = word.blocks[last];
    const endLen = lastBlock?.kind === 'paragraph' ? paragraphPlainText(lastBlock.paragraph).length : 0;
    this.selectedParagraph.set(first);
    this.wordSelection.set(null);
    this.wordMultiSelection.set({ startParagraph: first, startOffset: 0, endParagraph: last, endOffset: endLen });
    const stage = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-word-stage');
    const firstEl = stage?.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${first}"]`);
    const lastEl = stage?.querySelector<HTMLElement>(`.op-word-p[data-paragraph="${last}"]`);
    if (firstEl && lastEl) {
      const range = document.createRange();
      range.setStart(firstEl, 0);
      range.setEnd(lastEl, lastEl.childNodes.length);
      const sel = window.getSelection();
      sel?.removeAllRanges();
      sel?.addRange(range);
    }
  }

  removeHeaderFooter(kind: 'header' | 'footer'): void {
    const word = this.word();
    const secIdx = this.activeSectionIndex();
    const sec = word ? sectionAt(word, secIdx) : null;
    if (!word || !sec) return;
    this.pushWordHistory();
    if (kind === 'header') {
      sec.headers = [];
      this.headerText.set('');
      if (sec.node) sec.node.children = sec.node.children.filter((c: XmlNode) => c.name !== 'w:headerReference');
    } else {
      sec.footers = [];
      this.footerText.set('');
      if (sec.node) sec.node.children = sec.node.children.filter((c: XmlNode) => c.name !== 'w:footerReference');
    }
    this.headerFooterEdit.set(null);
    this.afterWordStructureChange();
  }

  sortActiveTableRows(): void {
    const word = this.word();
    const blockIndex = this.activeWordTable();
    if (!word || blockIndex === null) return;
    const block = word.blocks[blockIndex];
    if (block?.kind !== 'table' || block.rows.length < 2) return;
    const col = this.activeWordTableCell();
    const startRow = (block.headerRows ?? 0) > 0 ? 1 : 0;
    const bodyRows = block.rows.slice(startRow);
    if (bodyRows.length < 2) return;
    this.pushWordHistory();
    const indexed = bodyRows.map((row, idx) => ({
      row,
      style: block.cellStyles?.[startRow + idx],
      span: block.cellSpans?.[startRow + idx],
      height: block.rowHeights?.[startRow + idx],
      key: (row[col] ?? []).map((p) => acceptedText(p)).join(' '),
    }));
    indexed.sort((a, b) => a.key.localeCompare(b.key, 'vi'));
    for (let i = 0; i < indexed.length; i++) {
      block.rows[startRow + i] = indexed[i].row;
      if (block.cellStyles) block.cellStyles[startRow + i] = indexed[i].style ?? [];
      if (block.cellSpans) block.cellSpans[startRow + i] = indexed[i].span ?? [];
      if (block.rowHeights && indexed[i].height !== undefined) block.rowHeights[startRow + i] = indexed[i].height!;
    }
    this.afterWordStructureChange();
  }

  cycleRibbonMode(): void {
    this.ribbonMode.update((mode) => mode === 'classic' ? 'single' : mode === 'single' ? 'tabs' : 'classic');
  }

  setRibbonMode(mode: RibbonMode): void {
    this.ribbonMode.set(mode);
  }

  setWordMode(mode: WordMode): void {
    if (mode === 'viewing') {
      this.readingView.set(true);
      this.tracking.set(false);
      return;
    }
    this.readingView.set(false);
    this.immersive.set(false);
    this.tracking.set(mode === 'suggesting');
  }

  setWordZoom(value: number): void {
    this.zoom.set(Math.min(200, Math.max(50, Math.round(value))));
    this.scheduleRulerAlign();
  }

  pickWordImage(): void {
    this.wordImageInput?.nativeElement.click();
  }

  selectAllWord(): void {
    const sel = window.getSelection();
    const anchorEl = sel?.rangeCount
      ? (sel.getRangeAt(0).startContainer.nodeType === 1 ? sel.getRangeAt(0).startContainer as HTMLElement : sel.getRangeAt(0).startContainer.parentElement)
      : null;
    const activeTd = anchorEl?.closest<HTMLTableCellElement>('td');
    if (activeTd) {
      const range = document.createRange();
      range.selectNodeContents(activeTd);
      sel?.removeAllRanges();
      sel?.addRange(range);
      this.captureWordSelection();
      return;
    }
    const stage = this.hostRef.nativeElement.querySelector('.op-word-stage') as HTMLElement | null;
    const paragraphs = stage?.querySelectorAll<HTMLElement>('.op-word-p[data-paragraph]');
    const pages = stage?.querySelectorAll<HTMLElement>('.op-word-page');
    if (paragraphs?.length) {
      const first = paragraphs[0];
      const last = paragraphs[paragraphs.length - 1];
      const range = document.createRange();
      range.setStart(first, 0);
      range.setEnd(last, last.childNodes.length);
      const selection = window.getSelection();
      selection?.removeAllRanges();
      selection?.addRange(range);
    } else if (pages?.length) {
      const range = document.createRange();
      range.setStart(pages[0], 0);
      const last = pages[pages.length - 1];
      range.setEnd(last, last.childNodes.length);
      const selection = window.getSelection();
      selection?.removeAllRanges();
      selection?.addRange(range);
    } else {
      return;
    }
    const blocks = this.word()?.blocks ?? [];
    const firstP = blocks.findIndex((b) => b.kind === 'paragraph');
    let lastP = -1;
    for (let i = blocks.length - 1; i >= 0; i--) {
      if (blocks[i]?.kind === 'paragraph') { lastP = i; break; }
    }
    if (firstP >= 0 && lastP > firstP) {
      const lastBlock = blocks[lastP];
      const endLen = lastBlock?.kind === 'paragraph' ? paragraphPlainText(lastBlock.paragraph).length : 0;
      this.selectedParagraph.set(firstP);
      this.wordSelection.set(null);
      this.wordMultiSelection.set({ startParagraph: firstP, startOffset: 0, endParagraph: lastP, endOffset: endLen });
    } else if (firstP >= 0) {
      const onlyBlock = blocks[firstP];
      const text = onlyBlock?.kind === 'paragraph' ? paragraphPlainText(onlyBlock.paragraph) : '';
      this.selectedParagraph.set(firstP);
      this.wordMultiSelection.set(null);
      if (text.length) this.wordSelection.set({ paragraphIndex: firstP, start: 0, end: text.length, text });
    }
  }

  addBlankPage(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    const afterIndex = this.selectedParagraph() ?? undefined;
    const blankIndex = insertBlankPage(word, afterIndex);
    this.afterWordStructureChange();
    if (blankIndex >= 0) this.selectedParagraph.set(blankIndex);
  }

  ribbonIcon(id: string): string[] {
    return wordIconPaths(id);
  }

  /** Office SVG markup for a ribbon command, sanitized once and cached. */
  private readonly iconHtmlCache = new Map<string, SafeHtml>();
  iconHtml(id: string): SafeHtml {
    const cached = this.iconHtmlCache.get(id);
    if (cached) return cached;
    const html = this.sanitizer.bypassSecurityTrustHtml(wordIconSvg(id));
    this.iconHtmlCache.set(id, html);
    return html;
  }

  /** Layered two-tone Fluent SVG (base glyph + swatch-tinted accent layer). */
  layeredIcon(baseKey: string, accentKey: string): SafeHtml {
    const cacheKey = `layer:${baseKey}:${accentKey}`;
    const cached = this.iconHtmlCache.get(cacheKey);
    if (cached) return cached;
    const html = this.sanitizer.bypassSecurityTrustHtml(wordLayeredIconSvg(baseKey, accentKey));
    this.iconHtmlCache.set(cacheKey, html);
    return html;
  }

  onWordAnchor(event: Event, link: string, run?: WordRun): void {
    const word = this.word();
    if (!word) return;
    if (link.startsWith('#')) {
      event.preventDefault();
      const bookmark = parseBookmarks(word).find((item) => item.name === link.slice(1));
      if (bookmark) this.jumpToParagraph(bookmark.paragraphIndex);
      return;
    }
    event.preventDefault();
    event.stopPropagation();
    const mouse = event as MouseEvent;
    if (mouse.ctrlKey || mouse.metaKey || this.wordLocked()) {
      const safe = sanitizeLinkUrl(link);
      if (safe) window.open(safe, '_blank', 'noopener,noreferrer');
      return;
    }
    const ctx = run ? this.findRunContext(run) : null;
    if (!run || !ctx) return;
    const rect = (event.currentTarget as HTMLElement | null)?.getBoundingClientRect();
    const x = Math.min(Math.max(8, rect ? rect.left : mouse.clientX), Math.max(8, window.innerWidth - 300));
    const y = Math.min(Math.max(8, rect ? rect.bottom + 6 : mouse.clientY + 6), Math.max(8, window.innerHeight - 170));
    this.activeLinkPopover.set({
      run,
      paragraph: ctx.paragraph,
      blockIndex: ctx.blockIndex,
      x,
      y,
      url: link,
      text: run.text,
      editing: false,
    });
  }

  openActiveLink(): void {
    const pop = this.activeLinkPopover();
    if (!pop) return;
    const safe = sanitizeLinkUrl(pop.url);
    this.activeLinkPopover.set(null);
    if (safe) window.open(safe, '_blank', 'noopener,noreferrer');
  }

  saveActiveLinkEdit(nextUrl: string, nextText: string): void {
    const pop = this.activeLinkPopover();
    const word = this.word();
    if (!pop || !word) return;
    const safe = sanitizeLinkUrl(nextUrl);
    if (!safe && !nextUrl.trim().startsWith('#')) return;
    this.pushWordHistory();
    updateHyperlink(word, pop.paragraph, pop.run, safe || nextUrl.trim(), nextText);
    this.activeLinkPopover.set(null);
    this.afterWordTextChange();
  }

  removeActiveLink(): void {
    const pop = this.activeLinkPopover();
    const word = this.word();
    if (!pop || !word) return;
    this.pushWordHistory();
    removeHyperlink(word, pop.paragraph, pop.run);
    this.activeLinkPopover.set(null);
    this.afterWordTextChange();
  }

  toggleCover(): void {
    const open = !this.coverOpen();
    if (open) this.closeRightWordPanels('cover');
    this.coverOpen.set(open);
    this.scheduleRulerAlign();
    if (!open) return;
    this.coverTitle.set((this.doc()?.fileName ?? '').replace(/\.[^.]+$/, ''));
    this.coverSubtitle.set(this.authorName());
  }

  applyCoverPage(): void {
    const word = this.word();
    if (!word) return;
    const title = this.coverTitle().trim() || (this.doc()?.fileName ?? '').replace(/\.[^.]+$/, '') || 'Document';
    const subtitle = this.coverSubtitle().trim() || this.authorName();
    const date = new Date().toLocaleDateString('vi-VN');
    this.pushWordHistory();
    if (!insertCoverPage(word, title, subtitle, date)) return;
    this.coverOpen.set(false);
    this.afterWordStructureChange();
  }

  toggleTextBox(): void {
    const open = !this.textBoxOpen();
    if (open) this.closeRightWordPanels('textBox');
    this.textBoxOpen.set(open);
    this.scheduleRulerAlign();
  }

  applyTextBox(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (!insertTextBox(word, this.textBoxDraft().trim(), 320, 120, this.selectedParagraph() ?? undefined)) return;
    this.textBoxOpen.set(false);
    this.textBoxDraft.set('');
    this.afterWordStructureChange();
  }

  toggleCaption(): void {
    const open = !this.captionOpen();
    if (open) this.closeRightWordPanels('caption');
    this.captionOpen.set(open);
    this.scheduleRulerAlign();
  }

  applyCaption(): void {
    const word = this.word();
    const text = this.captionText().trim();
    if (!word || !text) return;
    const label = this.i18n.t(this.captionLabel() === 'table' ? 'office.rb.caption.table' : 'office.rb.caption.figure');
    this.pushWordHistory();
    if (!insertCaption(word, label, text)) return;
    this.captionOpen.set(false);
    this.captionText.set('');
    this.afterWordStructureChange();
  }

  toggleWatermark(): void {
    const open = !this.watermarkOpen();
    if (open) this.closeRightWordPanels('watermark');
    this.watermarkOpen.set(open);
    this.scheduleRulerAlign();
    if (!open) return;
    this.watermarkDraft.set(this.word()?.watermark ?? 'DRAFT');
  }

  applyWatermark(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    setWatermark(word, this.watermarkDraft());
    this.doc.set({ ...(this.doc() as OfficeDocument) });
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  clearWatermark(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    setWatermark(word, null);
    this.doc.set({ ...(this.doc() as OfficeDocument) });
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  openNewWindow(): void {
    const opened = window.open(location.href, '_blank', 'noopener');
    this.newWindowHint.set(opened ? 'ok' : 'blocked');
    setTimeout(() => this.newWindowHint.set(null), 4000);
  }

  private refreshWordSignal(): void {
    const doc = this.doc();
    if (!doc?.word) return;
    this.doc.set({ ...doc, word: { ...doc.word } });
  }

  toggleShowMarks(): void {
    this.showMarks.update((value) => !value);
  }

  sortSelectedParagraphs(): void {
    const word = this.word();
    const index = this.selectedParagraph();
    if (!word || index === null) return;
    this.pushWordHistory();
    if (sortBodyParagraphs(word, index)) this.afterWordFormatChange();
  }

  applyParagraphShading(color: string): void {
    this.applyWordParagraphFormat({ shading: color });
  }

  currentParagraphShading(): string {
    return this.selectedWordParagraph()?.shading ?? '#FFF2CC';
  }

  toggleShapes(): void {
    const open = !this.shapesOpen();
    if (open) this.closeRightWordPanels('shapes');
    this.shapesOpen.set(open);
    this.scheduleRulerAlign();
  }

  insertShapeNow(shape: 'rect' | 'roundRect' | 'ellipse' | 'line'): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (!insertWordShape(word, { shape, widthPx: shape === 'line' ? 320 : 220, heightPx: shape === 'line' ? 6 : 120 }, this.selectedParagraph() ?? undefined)) return;
    this.shapesOpen.set(false);
    this.wordMediaUrls.clear();
    this.afterWordStructureChange();
  }

  toggleSmartArtPanel(): void {
    const open = !this.wordSmartArtOpen();
    if (open) this.closeRightWordPanels('wordSmartArt');
    this.wordSmartArtOpen.set(open);
    this.scheduleRulerAlign();
    if (!open) return;
    const selected = this.selectedWordObject();
    this.wordSmartArtDraft.set(selected?.smartArt?.nodes.map((node) => node.text).join('\n') ?? 'Ý tưởng\nTriển khai\nKết quả');
  }

  applyWordSmartArt(): void {
    const word = this.word();
    if (!word) return;
    const texts = this.wordSmartArtDraft().split(/\r?\n/).map((text) => text.trim()).filter(Boolean);
    if (!texts.length) return;
    const selected = this.selectedWordObject();
    this.pushWordHistory();
    if (selected?.smartArt) {
      updateWordSmartArt(selected, texts);
      this.selectedWordInline.set(selected);
    } else {
      const block = insertWordSmartArt(word, texts);
      const run = block?.kind === 'paragraph' ? block.paragraph.runs[0] : null;
      if (!run) return;
      this.selectedWordInline.set(run);
    }
    this.wordSmartArtOpen.set(false);
    this.wordMediaUrls.clear();
    this.afterWordStructureChange();
  }

  toggleIcons(): void {
    const open = !this.iconsOpen();
    if (open) this.closeRightWordPanels('icons');
    this.iconsOpen.set(open);
    this.scheduleRulerAlign();
  }

  iconDataUrl(svg: string): string {
    return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
  }

  insertIconNow(icon: { id: string; svg: string }): void {
    const word = this.word();
    if (!word) return;
    const bytes = new TextEncoder().encode(icon.svg);
    this.pushWordHistory();
    if (!insertWordImage(word, {
      bytes, extension: 'svg', widthPx: 32, heightPx: 32, fileName: `icon-${icon.id}.svg`,
    })) return;
    this.iconsOpen.set(false);
    this.wordMediaUrls.clear();
    this.afterWordStructureChange();
  }

  toggleWordChart(): void {
    const open = !this.wordChartOpen();
    if (open) this.closeRightWordPanels('wordChart');
    this.wordChartOpen.set(open);
    this.scheduleRulerAlign();
  }

  async insertWordChart(): Promise<void> {
    const word = this.word();
    if (!word) return;
    const points = this.wordChartData().split(/[,\n;]/)
      .map((part) => part.split(':'))
      .filter((pair) => pair.length === 2 && Number.isFinite(Number(pair[1].trim())))
      .map((pair) => ({ label: pair[0].trim(), value: Number(pair[1].trim()) }));
    if (!points.length) return;
    const canvas = document.createElement('canvas');
    canvas.width = 480;
    canvas.height = 300;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, 480, 300);
    const palette = ['#1F4E79', '#2E75B6', '#8EAADB', '#F2A900', '#C00000'];
    const max = Math.max(...points.map((point) => point.value), 1);
    if (this.wordChartType() === 'pie') {
      const total = points.reduce((sum, point) => sum + point.value, 0) || 1;
      let angle = -Math.PI / 2;
      points.forEach((point, index) => {
        const slice = (point.value / total) * Math.PI * 2;
        ctx.beginPath();
        ctx.moveTo(150, 150);
        ctx.arc(150, 150, 100, angle, angle + slice);
        ctx.closePath();
        ctx.fillStyle = palette[index % palette.length];
        ctx.fill();
        angle += slice;
      });
    } else {
      const chartWidth = 400;
      const chartHeight = 210;
      const step = chartWidth / points.length;
      ctx.strokeStyle = '#9ca3af';
      ctx.beginPath();
      ctx.moveTo(40, 250);
      ctx.lineTo(460, 250);
      ctx.stroke();
      points.forEach((point, index) => {
        const value = (point.value / max) * chartHeight;
        const x = 50 + index * step;
        if (this.wordChartType() === 'bar') {
          ctx.fillStyle = palette[index % palette.length];
          ctx.fillRect(x, 250 - value, step * 0.6, value);
        } else {
          ctx.strokeStyle = palette[0];
          ctx.lineWidth = 2;
          ctx.beginPath();
          const px = x + step * 0.3;
          const py = 250 - value;
          if (index === 0) ctx.moveTo(px, py); else ctx.lineTo(px, py);
          ctx.stroke();
          ctx.fillStyle = palette[0];
          ctx.beginPath();
          ctx.arc(px, py, 3, 0, Math.PI * 2);
          ctx.fill();
        }
        ctx.fillStyle = '#374151';
        ctx.font = '11px sans-serif';
        ctx.fillText(point.label.slice(0, 10), x, 265);
      });
    }
    ctx.fillStyle = '#111827';
    ctx.font = 'bold 14px sans-serif';
    ctx.fillText(this.wordChartType() === 'pie' ? 'Biểu đồ tròn' : this.wordChartType() === 'line' ? 'Biểu đồ đường' : 'Biểu đồ cột', 20, 24);
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/png'));
    if (!blob) return;
    const bytes = new Uint8Array(await blob.arrayBuffer());
    this.pushWordHistory();
    if (!insertWordImage(word, {
      bytes, extension: 'png', widthPx: 480, heightPx: 300, fileName: `chart-${this.wordChartType()}.png`,
    })) return;
    this.wordChartOpen.set(false);
    this.wordMediaUrls.clear();
    this.afterWordStructureChange();
  }

  toggleThemes(): void {
    const open = !this.themesOpen();
    if (open) this.closeRightWordPanels('themes');
    this.themesOpen.set(open);
    this.scheduleRulerAlign();
  }

  applyThemePreset(id: string): void {
    const word = this.word();
    const preset = WORD_THEMES.find((theme) => theme.id === id);
    if (!word || !preset) return;
    this.pushWordHistory();
    if (!applyWordTheme(word, preset)) return;
    this.refreshWordSignal();
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  toggleStyleSets(): void {
    const open = !this.styleSetsOpen();
    if (open) this.closeRightWordPanels('styleSets');
    this.styleSetsOpen.set(open);
    this.scheduleRulerAlign();
  }

  applyStyleSetPreset(id: string): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (!applyStyleSet(word, id)) return;
    this.refreshWordSignal();
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  toggleThesaurus(): void {
    const open = !this.thesaurusOpen();
    if (open) this.closeRightWordPanels('thesaurus');
    this.thesaurusOpen.set(open);
    this.scheduleRulerAlign();
    if (!open) return;
    const selection = this.wordSelection()?.text;
    const paragraph = this.selectedWordParagraph();
    const text = selection || (paragraph ? paragraph.runs.map((run) => run.text).join(' ') : '');
    const word = text.split(/[^\p{L}]+/u).filter(Boolean).sort((a, b) => b.length - a.length)[0] ?? '';
    this.thesaurusQuery.set(word);
  }

  toggleRestrictEditing(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    setDocumentProtection(word, !word.protected);
    this.refreshWordSignal();
    this.wordRenderKey.update((value) => value + 1);
    this.dirty.set(true);
  }

  insertTableOfFiguresNow(): void {
    const word = this.word();
    if (!word) return;
    this.pushWordHistory();
    if (!insertTableOfFigures(word, 'Hình')) return;
    this.afterWordStructureChange();
  }

  toggleHelp(): void {
    if (this.helpOpen()) {
      this.helpOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('help');
    this.helpOpen.set(true);
    this.scheduleRulerAlign();
  }

  toggleWordCount(): void {
    if (this.wordCountOpen()) {
      this.wordCountOpen.set(false);
      this.scheduleRulerAlign();
      return;
    }
    this.closeRightWordPanels('wordCount');
    this.wordCountOpen.set(true);
    this.scheduleRulerAlign();
  }

  insertWordNote(kind: NoteKind): void {
    const word = this.word();
    const notes = this.wordNotes();
    const index = this.selectedParagraph();
    if (!word || !notes || index === null) return;
    this.pushWordHistory();
    const offset = this.wordCaretOffset()?.paragraphIndex === index ? this.wordCaretOffset()!.offset : undefined;
    ensureNote(word, notes, kind, '', index, offset);
    this.notesTick.update((value) => value + 1);
    if (!this.notesPanelOpen()) this.toggleNotes();
    this.dirty.set(true);
  }

  nextWordNote(): void {
    const notes = [...this.footnotes(), ...this.endnotes()];
    if (!notes.length) return;
    const current = this.selectedParagraph() ?? -1;
    const next = notes.find((note) => note.refParagraph > current) ?? notes[0];
    this.selectParagraph(next.refParagraph);
    const element = this.hostRef.nativeElement.querySelector(`[data-paragraph="${next.refParagraph}"]`) as HTMLElement | null;
    element?.scrollIntoView({ block: 'center', behavior: 'smooth' });
  }

  deleteSelectedComment(): void {
    const index = this.selectedParagraph();
    const threads = this.commentThreads();
    const thread = threads.find((item) => item.root.paragraphIndex === index)
      ?? threads.find((item) => !item.root.resolved);
    if (thread) this.removeThread(thread.root);
  }

  cycleMarkup(): void {
    this.setMarkupMode(this.markupMode() === 'all' ? 'simple' : this.markupMode() === 'simple' ? 'none' : 'all');
  }

  applyWordMargins(value: string): void {
    if (value === 'custom') {
      if (!this.layoutOpen()) this.toggleLayout();
      else this.loadLayout();
      this.pageMargin.set('custom');
      return;
    }
    this.setPageMarginPreset(value);
    this.applyPageSetup();
  }

  setPageMarginPreset(value: string): void {
    const preset = value === 'narrow' ? 'narrow' : value === 'wide' ? 'wide' : 'normal';
    const cm = preset === 'narrow' ? 1.27 : preset === 'wide' ? 5.08 : 2.54;
    this.pageMargin.set(preset);
    this.marginTop.set(cm);
    this.marginRight.set(cm);
    this.marginBottom.set(cm);
    this.marginLeft.set(cm);
  }

  setCustomMargin(side: 'top' | 'right' | 'bottom' | 'left', value: string): void {
    const cm = Math.max(0, Math.min(20, Number(value) || 0));
    this.pageMargin.set('custom');
    if (side === 'top') this.marginTop.set(cm);
    else if (side === 'right') this.marginRight.set(cm);
    else if (side === 'bottom') this.marginBottom.set(cm);
    else this.marginLeft.set(cm);
  }

  applyWordHyphenation(value: string): void {
    const mode = value === 'automatic' ? 'automatic' : 'none';
    if (this.hyphenationMode() === mode) return;
    const word = this.word();
    if (word) this.pushWordHistory();
    this.hyphenationMode.set(mode);
    if (word) setAutoHyphenation(word, mode === 'automatic');
    this.resetWordHeights();
    this.wordRenderKey.update((tick) => tick + 1);
    this.scheduleWordMeasure(120);
    this.dirty.set(Boolean(word));
  }

  applyWordOrientation(value: string): void {
    this.pageOrientation.set(value === 'landscape' ? 'landscape' : 'portrait');
    this.applyPageSetup();
  }

  applyWordPageSize(value: string): void {
    this.pageSize.set(value === 'Letter' ? 'Letter' : 'A4');
    this.applyPageSetup();
  }

  applyWordColumns(value: number): void {
    const word = this.word();
    const section = word ? (sectionAt(word, this.activeSectionIndex()) ?? sectionAt(word, 0)) : null;
    if (!section) return;
    this.pushWordHistory();
    const count = Math.max(1, Math.min(3, Math.round(value)));
    this.columnCount.set(count);
    setColumns(section, count, this.columnSpace());
    this.resetWordHeights();
    this.refreshWordDocument();
    this.scheduleWordMeasure(80);
    this.dirty.set(true);
  }

  applyWordLineNumbers(value: string): void {
    this.lineNumberingMode.set(value === 'newPage' ? 'newPage' : value === 'newSection' ? 'newSection'
      : value === 'continuous' ? 'continuous' : 'off');
    this.applyLineNumbering();
  }

  async toggleWordFullscreen(): Promise<void> {
    try {
      if (document.fullscreenElement) {
        await document.exitFullscreen();
        this.wordFullscreen.set(false);
      } else {
        await this.hostRef.nativeElement.requestFullscreen();
        this.wordFullscreen.set(true);
      }
    } catch {
      // fullscreen may be blocked by the host; the toolbar state still reflects the attempt
      this.wordFullscreen.set(Boolean(document.fullscreenElement));
    }
  }

  exitReadingAndImmersive(): void {
    this.stopImmersiveSpeech();
    this.readingView.set(false);
    this.immersive.set(false);
  }

  wordCommandActive(id: string): boolean {
    switch (id) {
      case 'painter': return Boolean(this.wordPainter());
      case 'simpleFrame': case 'beveledMatte': case 'metalFrame': case 'dropShadow': case 'reflectedRounded':
        return this.selectedWordObject()?.pictureStyle === id;
      case 'tableStyleWordGrid': return this.tableStylePreset() === 'tableGrid';
      case 'tableStyleGridLight': return this.tableStylePreset() === 'gridLight';
      case 'tableStyleNone': return this.tableStylePreset() === 'none';
      case 'tableStylePlain2': return this.tableStylePreset() === 'plain2';
      case 'tableStylePlain3': return this.tableStylePreset() === 'plain3';
      case 'tableStylePlain4': return this.tableStylePreset() === 'plain4';
      case 'bold': case 'italic': case 'underline': case 'strike': return this.isRunActive(id as 'bold' | 'italic' | 'underline' | 'strike');
      case 'superscript': return this.selectedWordRun()?.vertAlign === 'superscript';
      case 'subscript': return this.selectedWordRun()?.vertAlign === 'subscript';
      case 'tableBorderTop': return this.borderPen()?.edge === 'top';
      case 'tableBorderBottom': return this.borderPen()?.edge === 'bottom';
      case 'tableBorderLeft': return this.borderPen()?.edge === 'left';
      case 'tableBorderRight': return this.borderPen()?.edge === 'right';
      case 'tableBorderDiagDown': return this.borderPen()?.edge === 'tl2br';
      case 'tableBorderDiagUp': return this.borderPen()?.edge === 'tr2bl';
      case 'bullets': return this.selectedWordParagraph()?.listType === 'bullet';
      case 'numbering': return this.selectedWordParagraph()?.listType === 'number';
      case 'multilevelList': return this.selectedWordParagraph()?.listNumId === '9003';
      case 'textDirectionRtl': return Boolean(this.selectedWordParagraph()?.rtl);
      case 'textDirectionLtr': return this.selectedWordParagraph() !== null && !this.selectedWordParagraph()?.rtl;
      case 'alignLeft': return (this.selectedWordParagraph()?.align ?? 'left') === 'left';
      case 'alignCenter': return this.selectedWordParagraph()?.align === 'center';
      case 'alignRight': return this.selectedWordParagraph()?.align === 'right';
      case 'alignJustify': return this.selectedWordParagraph()?.align === 'justify';
      case 'find': return this.findOpen() || (this.navPaneOpen() && this.navTab() === 'find');
      case 'replace': return this.findOpen() || (this.navPaneOpen() && this.navTab() === 'replace');
      case 'table': return this.insertTableOpen() || this.activePopover()?.kind === 'tableGrid';
      case 'link': return this.linkOpen();
      case 'symbol': return this.symbolOpen();
      case 'video': return this.videoOpen();
      case 'equation': return this.equationOpen();
      case 'insertToc': case 'insertTocInsert': case 'bookmark': case 'bookmarkRef': case 'crossReference': case 'crossRef': return this.tocOpen();
      case 'insertCitation': return this.citationsOpen();
      case 'header': case 'footer': case 'pageNumber': return this.headerFooterOpen();
      case 'newComment': case 'reviewCommentNew': return this.commentsOpen();
      case 'spelling': return this.spellOpen();
      case 'wordCount': return this.wordCountOpen();
      case 'accessibility': return this.accessOpen();
      case 'trackChanges': return this.tracking();
      case 'reviewPane': return this.revisionsOpen();
      case 'readMode': return this.readingView();
      case 'printLayout': return !this.readingView() && !this.immersive() && this.separatePages() && !this.webLayout();
      case 'webLayout': return this.webLayout() && !this.readingView();
      case 'immersive': return this.immersive();
      case 'darkMode': return this.wordChromeDark();
      case 'ruler': return this.rulerOpen();
      case 'navigation': return this.navPaneOpen();
      case 'drawPen': return this.inkOpen() && this.inkStyle() === 'pen' && this.inkTool() === 'pen';
      case 'drawHighlighter': return this.inkOpen() && this.inkStyle() === 'highlighter';
      case 'drawEraser': return this.inkTool() === 'eraser';
      case 'eraserSmall': return this.inkTool() === 'eraser' && this.inkEraserSize() === 8;
      case 'eraserMedium': return this.inkTool() === 'eraser' && this.inkEraserSize() === 20;
      case 'lassoSelect': return this.inkTool() === 'lasso';
      case 'drawInkMode': return this.inkInputMode() === 'mouse';
      case 'fingerPainting': return this.inkInputMode() === 'touch';
      case 'drawRuler': return this.rulerOpen();
      case 'inkStart': return this.inkOpen();
      case 'inkHide': return this.inkHidden();
      case 'pageColor': case 'pageBorders': case 'layoutPageColor': case 'layoutPageBorders': return this.pageSetupOpen();
      case 'showComments': return this.commentsOpen();
      case 'filterComments': return this.commentFilter() !== 'all';
      case 'separatePages': return this.separatePages();
      case 'switchBackground': return this.wordDark();
      case 'zoom100': return this.zoom() === 100;
      case 'columnsMore': return this.layoutOpen();
      case 'fullscreen': return this.wordFullscreen();
      case 'coverPage': return this.coverOpen();
      case 'textBox': return this.textBoxOpen();
      case 'watermark': return this.watermarkOpen();
      case 'insertCaption': return this.captionOpen();
      case 'showMarks': return this.showMarks();
      case 'shapes': return this.shapesOpen();
      case 'icons': return this.iconsOpen();
      case 'chart': return this.wordChartOpen();
      case 'themes': return this.themesOpen();
      case 'styleSets': return this.styleSetsOpen();
      case 'thesaurus': return this.thesaurusOpen();
      case 'restrictEditing': return this.wordProtected();
      case 'position': return this.arrangePanel() === 'position';
      case 'wrapText': return this.arrangePanel() === 'wrap';
      case 'alignObjects': return this.arrangePanel() === 'align';
      case 'rotateObjects': return this.arrangePanel() === 'rotate';
      case 'selectionPane': return this.arrangePanel() === 'selection';
      case 'altText': return this.altTextOpen();
      case 'objectSize': return this.objectSizeOpen();
      case 'shapeFill': return this.shapeFillOpen();
      case 'shapeOutline': return this.shapeOutlineOpen();
      case 'smartArt': return this.wordSmartArtOpen();
      case 'paragraphOptions': return this.paragraphOptionsOpen();
      case 'emoji': return this.emojiOpen();
      case 'viewHeaderFooter': return this.headerFooterOpen();
      case 'viewFootnotes': return this.notesPanelOpen() && this.noteKind() === 'footnote';
      case 'viewEndnotes': return this.notesPanelOpen() && this.noteKind() === 'endnote';
      case 'markEntry': case 'insertIndex': case 'updateIndex': return this.indexOpen();
      case 'startMailMerge': case 'selectRecipients': case 'editRecipients': case 'addressBlock':
      case 'greetingLine': case 'insertMergeField': case 'mergeRules': case 'findRecipient':
      case 'finishMerge': case 'envelopes': case 'labels': return this.mailMergeOpen();
      case 'highlightMergeFields': return this.mailMerge().highlight;
      case 'previewResults': return this.mailMerge().previewIndex !== null;
      case 'help': case 'shortcuts': return this.helpOpen();
      default: return false;
    }
  }

  private static readonly WORD_MUTATING_COMMANDS = new Set([
    'undo', 'redo', 'cut', 'paste', 'pasteKeep', 'pastePlain', 'bold', 'italic', 'underline', 'strike',
    'superscript', 'subscript', 'clearFormat', 'changeCase', 'growFont', 'shrinkFont',
    'bullets', 'numbering', 'multilevelList', 'checklist', 'textDirectionLtr', 'textDirectionRtl',
    'indentDec', 'indentInc', 'layoutIndentDec', 'layoutIndentInc',
    'alignLeft', 'alignCenter', 'alignRight', 'alignJustify', 'paragraphBorders',
    'blankPage', 'pageBreak', 'breakPage', 'breakSection', 'table', 'picture', 'video', 'link',
    'newComment', 'reviewCommentNew', 'reviewCommentDelete', 'equation', 'symbol',
    'coverPage', 'textBox', 'watermark', 'insertCaption', 'sortParagraphs', 'shapes', 'icons',
    'chart', 'themes', 'styleSets', 'tableOfFigures', 'markEntry', 'insertIndex', 'updateIndex',
    'insertToc', 'insertTocInsert', 'updateToc', 'insertFootnote', 'insertEndnote',
    'acceptAll', 'rejectAll', 'acceptCurrent', 'rejectCurrent', 'acceptPrev', 'acceptNext', 'rejectPrev', 'rejectNext',
    'removeHeader', 'removeFooter',
    'drawClear', 'inkDeleteAll', 'deleteObject', 'resetPicture', 'pictureCrop',
    'groupObjects', 'bringForward', 'sendBackward', 'tableInsertRowAbove', 'tableInsertRowBelow',
    'tableInsertColumnLeft', 'tableInsertColumnRight', 'tableDeleteRow', 'tableDeleteColumn',
    'tableDelete', 'tableHeaderRow', 'tableDistributeColumns', 'tablePinRows', 'tableUnpinRows',
    'tableCellTop', 'tableCellCenter', 'tableCellBottom', 'tableAlignLeft', 'tableAlignCenter',
    'tableAlignRight', 'tableMergeCells', 'tableSplitCells', 'tableBorderTop', 'tableBorderBottom',
    'tableBorderLeft', 'tableBorderRight', 'tableBorderNone', 'tableBorderDiagDown', 'tableBorderDiagUp',
  ]);

  private static readonly WORD_MUTATING_PREFIXES = [
    'table', 'insert', 'shape', 'picture', 'simpleFrame', 'beveledMatte', 'metalFrame', 'dropShadow',
    'reflectedRounded', 'draw', 'ink', 'eraser', 'lasso', 'metric', 'paste', 'align', 'style', 'font',
  ];

  private isWordMutatingCommand(id: string): boolean {
    const commands = OfficeWebappComponent;
    if (commands.WORD_MUTATING_COMMANDS.has(id)) return true;
    if (commands.WORD_MUTATING_PREFIXES.some((prefix) => id.startsWith(prefix))) return true;
    return /^(header|footer|pageNumber|headerFooter|headerFooterMenu|viewHeaderFooter|emoji|emojis|bookmark|bookmarks|bookmarkRef|crossReference|crossRef|bibliography|citations|formatPicture|objectSize|altText|shapeFill|shapeOutline|position|wrapText|alignObjects|rotateObjects|groupObjects|lockAspectRatio|coverPage|watermark|textBox|blankPage|pageBreak|breakPage|breakSection|link|video|chart|smartArt|equation|symbols?|icons|pageBackground|pageBackgroundLayout|pageColor|pageColorMenu|pageBorders|columns|columnsMore|lineNumbers|lineNumbersMenu|margins|marginsMenu|orientation|pageSize|pageSizeMenu|pageSetup|pageWidth|hyphenation|paragraphOptions|paragraphBorders|specialIndent|spacing|spacingMenu|bordersMenu|shading|cellShading|highlight|painter|protect|restrictEditing|markEntry|insertIndex|updateIndex|insertToc|tocInsert|updateToc|tableOfFigures|sortParagraphs|accept|reject|tracking|trackChanges|newComment|reviewComment|mailStart|mailFields|mailFinish|mailPreview|addressBlock|greetingLine|insertMergeField|mergeRules|editRecipients|selectRecipients|highlightMergeFields|startMailMerge|previewResults|finishMerge|checkErrors|labels|envelopes|markAllRead)$/.test(id);
  }

  wordCommandDisabled(id: string): boolean {
    if (!this.doc()) return true;
    if (this.wordLocked() && this.isWordMutatingCommand(id)) return true;
    if (id === 'undo') return !this.canUndoWord();
    if (id === 'redo') return !this.canRedoWord();
    if (id === 'reviewCommentDelete') {
      return !this.commentThreads().length;
    }
    if (['acceptAll', 'rejectAll', 'acceptCurrent', 'rejectCurrent', 'reviewPane', 'acceptPrev', 'acceptNext', 'rejectPrev', 'rejectNext'].includes(id)) {
      return this.revisions().length === 0;
    }
    if (id === 'filterComments') return this.commentThreads().length === 0;
    if (id === 'nextNote') return !this.footnotes().length && !this.endnotes().length;
    if (id === 'groupObjects') return this.selectedWordFloats().length < 2;
    if (id === 'tableMergeCells') {
      const selection = this.wordCellSelection();
      return this.activeWordTable() === null || !selection
        || (selection.row === selection.row2 && selection.cell === selection.cell2);
    }
    if (id === 'tablePinRows' || id === 'tableUnpinRows') {
      const blockIndex = this.activeWordTable();
      const block = blockIndex === null ? null : this.word()?.blocks[blockIndex];
      if (block?.kind !== 'table') return true;
      const header = (block.headerRows ?? 0) > 0;
      return id === 'tablePinRows' ? header : !header;
    }
    if (id === 'altText' || id === 'resetPicture' || id === 'deleteObject' || id === 'objectSize') {
      return !this.selectedWordObject();
    }
    if (id === 'shapeFill' || id === 'shapeOutline') return !this.selectedWordObject()?.textBox;
    if (id === 'position' || id === 'wrapText' || id === 'alignObjects' || id === 'rotateObjects'
      || id === 'bringForward' || id === 'sendBackward') {
      return !this.selectedWordObject();
    }
    return false;
  }

  runWordCommand(id: string): void {
    if (this.wordLocked() && this.isWordMutatingCommand(id)) return;
    this.flushPendingWordDomSync(false);
    // Word's imported table styles: one command per style (family + accent).
    const accentStyle = /^tableStyleWord([A-Za-z0-9]+Accent[1-6])$/.exec(id);
    if (accentStyle) {
      const name = accentStyle[1];
      this.applyWordTableStyle(`${name[0].toLowerCase()}${name.slice(1)}` as WordTableStylePreset);
      return;
    }
    // Picture Styles gallery: every gallery id is a command.
    const picturePreset = PICTURE_STYLE_CATALOG.find((preset) => preset.id === id);
    if (picturePreset) {
      this.applyWordPictureStyle(picturePreset.id);
      return;
    }
    switch (id) {
      case 'undo': this.undoWord(); break;
      case 'redo': this.redoWord(); break;
      case 'paste': void this.pasteWordText('default'); break;
      case 'pasteKeep': void this.pasteWordText('keep'); break;
      case 'pastePlain': void this.pasteWordText('plain'); break;
      case 'pasteSpecial': {
        const next = !this.clipboardPaneOpen();
        if (next) this.closeRightWordPanels('clipboardPane');
        this.clipboardPaneOpen.set(next);
        this.scheduleRulerAlign();
        break;
      }
      case 'superscript': this.toggleWordVertAlign('superscript'); break;
      case 'subscript': this.toggleWordVertAlign('subscript'); break;
      case 'changeCase': this.changeWordCase(this.lastCaseMode()); break;
      case 'tableStyleHeader': this.applyWordTableStyle('header'); break;
      case 'tableStyleGrid': this.applyWordTableStyle('grid'); break;
      case 'tableStyleBanded': this.applyWordTableStyle('banded'); break;
      case 'tableStyleList': this.applyWordTableStyle('list'); break;
      case 'tableStyleShaded': this.applyWordTableStyle('shaded'); break;
      case 'tableStyleNone': this.applyWordTableStyle('none'); break;
      case 'tableStylePlain2': this.applyWordTableStyle('plain2'); break;
      case 'tableStylePlain3': this.applyWordTableStyle('plain3'); break;
      case 'tableStylePlain4': this.applyWordTableStyle('plain4'); break;
      case 'tableStylePlain5': this.applyWordTableStyle('plain5'); break;
      case 'tableStyleGridLight': this.applyWordTableStyle('gridLight'); break;
      case 'tableStyleAccentHeader': this.applyWordTableStyle('accentHeader'); break;
      case 'tableStyleAccentStriped': this.applyWordTableStyle('accentStriped'); break;
      case 'tableStyleOutline': this.applyWordTableStyle('outline'); break;
      case 'tableStyleBandedColumns': this.applyWordTableStyle('bandedColumns'); break;
      case 'tableStyleFirstCol': this.applyWordTableStyle('firstCol'); break;
      case 'tableStyleLastRow': this.applyWordTableStyle('lastRow'); break;
      case 'tableStyleGridThick': this.applyWordTableStyle('gridThick'); break;
      case 'tableStyleWordGrid': this.applyWordTableStyle('tableGrid'); break;
      case 'tableBordersMenu': case 'tableSelectMenu': case 'tableDeleteMenu':
      case 'tableInsertMenu': case 'tableAlignMenu':
        this.openRibbonCaret(id); break;
      case 'tableBorderTop': this.toggleTableCellBorder('top'); break;
      case 'tableBorderBottom': this.toggleTableCellBorder('bottom'); break;
      case 'tableBorderLeft': this.toggleTableCellBorder('left'); break;
      case 'tableBorderRight': this.toggleTableCellBorder('right'); break;
      case 'tableBorderNone': this.clearTableCellBorders(); break;
      case 'tableBorderDiagDown': this.toggleTableCellBorder('tl2br'); break;
      case 'tableBorderDiagUp': this.toggleTableCellBorder('tr2bl'); break;
      case 'cut': void this.cutWordText(); break;
      case 'copy': void this.copyWordText(); break;
      case 'painter': if (this.wordPainter()) this.wordPainter.set(null); else this.copyWordFormat(); break;
      case 'growFont': this.growWordFont(1); break;
      case 'shrinkFont': this.growWordFont(-1); break;
      case 'bold': case 'italic': case 'underline': case 'strike':
        this.toggleWordRunProperty(id as 'bold' | 'italic' | 'underline' | 'strike'); break;
      case 'clearFormat': this.clearWordFormatting(); break;
      case 'bullets': this.toggleWordList('bullet'); break;
      case 'numbering': this.toggleWordList('number'); break;
      case 'multilevelList': this.applyWordMultilevelList(); break;
      case 'textDirectionLtr': this.setWordParagraphDirection(false); break;
      case 'textDirectionRtl': this.setWordParagraphDirection(true); break;
      case 'indentDec': this.indentWordParagraph(-720); break;
      case 'indentInc': this.indentWordParagraph(720); break;
      case 'alignLeft': this.applyWordAlignment('left'); break;
      case 'alignCenter': this.applyWordAlignment('center'); break;
      case 'alignRight': this.applyWordAlignment('right'); break;
      case 'alignJustify': this.applyWordAlignment('justify'); break;
      case 'find': this.openNavTab('find'); break;
      case 'replace': this.openNavTab('replace'); break;
      case 'fontColor': case 'highlight': case 'shading': this.closeRightWordPanels('format'); this.formatOpen.set(true); break;
      case 'style': this.closeRightWordPanels('stylesPane'); this.stylesPaneOpen.set(true); break;
      case 'spacing': this.closeRightWordPanels('paragraphOptions'); this.paragraphOptionsOpen.set(true); break;
      case 'layoutSpacing': this.closeRightWordPanels('paragraphOptions'); this.paragraphOptionsOpen.set(true); break;
      case 'margins': case 'orientation': case 'pageSize': case 'columns': this.closeRightWordPanels('layout'); this.loadLayout(); this.layoutOpen.set(true); break;
      case 'zoom': this.setWordZoom(100); break;
      case 'selectAll': this.selectAllWord(); break;
      case 'blankPage': this.addBlankPage(); break;
      case 'pageBreak': this.addPageBreak(); break;
      case 'table': this.toggleInsertTable(); break;
      case 'tableInsertRowAbove': case 'tableInsertRowBelow':
      case 'tableInsertColumnLeft': case 'tableInsertColumnRight':
      case 'tableDeleteRow': case 'tableDeleteColumn': case 'tableDelete':
      case 'tableHeaderRow': case 'tableDistributeColumns':
      case 'tablePinRows': case 'tableUnpinRows':
      case 'selectTableRow': case 'selectTableColumn': case 'selectTable':
      case 'tableCellTop': case 'tableCellCenter': case 'tableCellBottom':
      case 'tableAlignLeft': case 'tableAlignCenter': case 'tableAlignRight':
      case 'tableMergeCells': case 'tableSplitCells': case 'tableSplit':
        this.runWordTableCommand(id);
        break;
      case 'picture': this.pickWordImage(); break;
      case 'drawing': this.toggleInk(); break;
      case 'video': this.toggleVideo(); break;
      case 'link': this.toggleLink(); break;
      case 'bookmark': case 'bookmarkRef': this.toggleToc(); break;
      case 'crossReference': case 'crossRef': this.toggleToc(); break;
      case 'newComment': case 'reviewCommentNew': this.openCommentCompose(); break;
      case 'header': case 'footer': case 'pageNumber': this.toggleHeaderFooter(); break;
      case 'headerFooterMenu': this.openRibbonCaret('headerFooterMenu'); break;
      case 'removeHeader': this.removeHeaderFooter('header'); break;
      case 'removeFooter': this.removeHeaderFooter('footer'); break;
      case 'tableSort': this.sortActiveTableRows(); break;
      case 'tableAutoFit': this.runWordTableCommand('tableDistributeColumns'); break;
      case 'tableProperties': this.toggleTableProperties(); break;
      case 'acceptCurrent': this.acceptOrRejectCurrentRevision('accept'); break;
      case 'rejectCurrent': this.acceptOrRejectCurrentRevision('reject'); break;
      case 'selectSimilarFormatting': this.selectSimilarFormattingWord(); break;
      case 'equation': this.toggleEquation(); break;
      case 'symbol': this.toggleSymbol(); break;
      case 'drawSelect': this.inkOpen.set(false); break;
      case 'drawPen': this.setInkTool('pen'); break;
      case 'drawHighlighter': this.setInkStyle('highlighter'); break;
      case 'drawRuler': this.toggleRuler(); break;
      case 'drawEraser': this.setInkTool('eraser'); break;
      case 'eraserSmall': this.setInkTool('eraser'); this.inkEraserSize.set(8); break;
      case 'eraserMedium': this.setInkTool('eraser'); this.inkEraserSize.set(20); break;
      case 'lassoSelect': this.setInkTool('lasso'); break;
      case 'drawInkMode': this.setInkTool('pen'); this.setInkInputMode('mouse'); break;
      case 'fingerPainting': this.setInkTool('pen'); this.setInkInputMode('touch'); break;
      case 'penFavorite': this.applyPenFavorite(); break;
      case 'addPenFavorite': this.savePenFavorite(); break;
      case 'drawClear': this.clearInkStrokes(); break;
      case 'inkStart': this.startInkReview(); break;
      case 'inkHide': this.toggleInkHidden(); break;
      case 'inkDeleteAll': this.clearInkStrokes(); break;
      case 'pageColor': case 'pageBorders': case 'layoutPageColor': case 'layoutPageBorders': this.togglePageSetup(); break;
      case 'breakPage': this.addPageBreak(); break;
      case 'breakColumn': this.insertWordColumnBreak(); break;
      case 'breakSection': this.addSectionBreak('nextPage'); break;
      case 'breakSectionContinuous': this.addSectionBreak('continuous'); break;
      case 'breakSectionEven': this.addSectionBreak('evenPage'); break;
      case 'breakSectionOdd': this.addSectionBreak('oddPage'); break;
      case 'columnsMore': this.toggleLayout(); break;
      case 'layoutIndentDec': this.indentWordParagraph(-720); break;
      case 'layoutIndentInc': this.indentWordParagraph(720); break;
      case 'insertToc': case 'insertTocInsert': case 'updateToc': this.buildToc(); break;
      case 'insertFootnote': this.insertWordNote('footnote'); break;
      case 'insertEndnote': this.insertWordNote('endnote'); break;
      case 'nextNote': this.nextWordNote(); break;
      case 'insertCitation': this.toggleCitations(); break;
      case 'bibliography': this.insertBibliography(); break;
      case 'spelling': this.toggleSpell(); break;
      case 'wordCount': this.toggleWordCount(); break;
      case 'accessibility': this.toggleAccessibility(); break;
      case 'reviewCommentDelete': this.deleteSelectedComment(); break;
      case 'reviewCommentPrev': this.gotoComment(-1); break;
      case 'reviewCommentNext': this.gotoComment(1); break;
      case 'showComments': this.toggleComments(); break;
      case 'filterComments': this.cycleCommentFilter(); break;
      case 'trackChanges': this.toggleTracking(); break;
      case 'markup': this.cycleMarkup(); break;
      case 'reviewPane': this.toggleRevisions(); break;
      case 'acceptAll': this.acceptEveryRevision(); break;
      case 'rejectAll': this.rejectEveryRevision(); break;
      case 'acceptPrev': this.stepRevision(-1, 'accept'); break;
      case 'acceptNext': this.stepRevision(1, 'accept'); break;
      case 'rejectPrev': this.stepRevision(-1, 'reject'); break;
      case 'rejectNext': this.stepRevision(1, 'reject'); break;
      case 'readMode': this.toggleReadingView(); break;
      case 'printLayout': this.applyWordView('print'); break;
      case 'webLayout': this.applyWordView('web'); break;
      case 'immersive': this.toggleImmersive(); break;
      case 'darkMode': this.toggleWordDark(); break;
      case 'separatePages': this.toggleSeparatePages(); break;
      case 'switchBackground': this.switchBackground(); break;
      case 'zoom100': this.setWordZoom(100); break;
      case 'ruler': this.toggleRuler(); break;
      case 'navigation': this.toggleNavPane(); break;
      case 'pageWidth': this.fitWordPageToViewport(); break;
      case 'wholePage': this.fitWholeWordPageToViewport(); break;
      case 'fullscreen': void this.toggleWordFullscreen(); break;
      case 'coverPage': this.toggleCover(); break;
      case 'textBox': this.toggleTextBox(); break;
      case 'watermark': this.toggleWatermark(); break;
      case 'insertCaption': this.toggleCaption(); break;
      case 'newWindow': this.openNewWindow(); break;
      case 'sortParagraphs': this.sortSelectedParagraphs(); break;
      case 'showMarks': this.toggleShowMarks(); break;
      case 'shapes': this.toggleShapes(); break;
      case 'icons': this.toggleIcons(); break;
      case 'chart': this.toggleWordChart(); break;
      case 'themes': this.toggleThemes(); break;
      case 'styleSets': this.toggleStyleSets(); break;
      case 'tableOfFigures': this.insertTableOfFiguresNow(); break;
      case 'thesaurus': this.toggleThesaurus(); break;
      case 'markEntry': this.toggleIndex(); break;
      case 'insertIndex': this.closeRightWordPanels('index'); this.indexOpen.set(true); this.insertIndexNow(); break;
      case 'updateIndex': this.updateIndexNow(); break;
      case 'restrictEditing': this.toggleRestrictEditing(); break;
      case 'position': this.toggleArrangePanel('position'); break;
      case 'wrapText': this.toggleArrangePanel('wrap'); break;
      case 'alignObjects': this.toggleArrangePanel('align'); break;
      case 'rotateObjects': this.toggleArrangePanel('rotate'); break;
      case 'selectionPane': this.toggleArrangePanel('selection'); break;
      case 'altText': this.openAltText(); break;
      case 'resetPicture': void this.resetWordObjectSize(); break;
      case 'pictureCrop': this.togglePictureCropMode(); break;
      case 'deleteObject': this.deleteWordObject(); break;
      case 'objectSize': this.openObjectSize(); break;
      case 'formatPicture': this.openPictureCropPanel(); break;
      case 'shapeFill': this.openShapeFill(); break;
      case 'shapeOutline': this.openShapeOutline(); break;
      case 'smartArt': this.toggleSmartArtPanel(); break;
      case 'groupObjects': this.groupSelectedFloats(); break;
      case 'bringForward': this.bringFloatForward(); break;
      case 'sendBackward': this.sendFloatBackward(); break;
      case 'checklist': this.toggleChecklist(); break;
      case 'paragraphBorders': this.toggleParagraphBordersNow(); break;
      case 'paragraphOptions': this.toggleParagraphOptions(); break;
      case 'emoji': this.toggleEmoji(); break;
      case 'markAllRead': this.markAllCommentsRead(); break;
      case 'viewHeaderFooter': this.openViewHeaderFooter(); break;
      case 'viewFootnotes': this.openViewNotes('footnote'); break;
      case 'viewEndnotes': this.openViewNotes('endnote'); break;
      case 'startMailMerge': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.mergePanelMode.set('start'); break;
      case 'selectRecipients': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.pickMergeData(); break;
      case 'editRecipients': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.mergePanelMode.set('main'); break;
      case 'highlightMergeFields': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.toggleMergeHighlight(); break;
      case 'addressBlock': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.insertAddressBlockNow(); break;
      case 'greetingLine': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.insertGreetingLineNow(); break;
      case 'insertMergeField': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); break;
      case 'mergeRules': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.mergePanelMode.set('rules'); break;
      case 'previewResults': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); this.toggleMergePreview(); break;
      case 'findRecipient': this.closeRightWordPanels('mailMerge'); this.mailMergeOpen.set(true); break;
      case 'checkErrors': this.checkMergeErrorsNow(); break;
      case 'finishMerge': this.finishMergeNow(); break;
      case 'envelopes': this.mailMergeOpen.set(true); this.setMergeTarget('envelopes'); break;
      case 'labels': this.mailMergeOpen.set(true); this.setMergeTarget('labels'); this.insertLabelsNow(); break;
      case 'help': case 'shortcuts': this.toggleHelp(); break;
      case 'feedback': this.toggleInfo(); break;
      default: break;
    }
  }

  selectSheet(index: number): void {
    this.selectedSheet.set(index);
    this.selectedCell.set('A1');
    this.excelRange.set('A1');
    this.excelFormulaDraftText.set(null);
    this.pointPickSpan = null;
    this.excelTraceArrows.set([]);
    this.renamingSheetIndex.set(null);
    this.sheetTabMenu.set(null);
    this.excelContextMenu.set(null);
    setTimeout(() => this.drawGrid(), 0);
  }

  addExcelSheet(): void {
    const doc = this.doc();
    const excel = doc?.excel;
    if (!doc || !excel || this.excelReadOnly()) return;
    this.pushExcelHistory();
    let idx = excel.sheets.length + 1;
    const used = new Set(excel.sheets.map((s) => s.name));
    while (used.has(`Sheet${idx}`)) idx += 1;
    const sheets = [...excel.sheets, { name: `Sheet${idx}`, cells: new Map(), maxRow: 0, maxCol: 0, merges: [] }];
    const nextExcel = { ...excel, sheets };
    ensureWorkbookXmlStructure(nextExcel);
    this.doc.set({ ...doc, excel: nextExcel });
    this.selectSheet(sheets.length - 1);
    this.afterExcelChange();
  }

  duplicateExcelSheet(index = this.selectedSheet()): void {
    const doc = this.doc();
    const excel = doc?.excel;
    const src = excel?.sheets[index];
    if (!doc || !excel || !src || this.excelReadOnly()) return;
    this.sheetTabMenu.set(null);
    this.pushExcelHistory();
    const used = new Set(excel.sheets.map((s) => s.name));
    let n = 2;
    while (used.has(`${src.name} (${n})`)) n += 1;
    const copy: ExcelSheet = {
      name: `${src.name} (${n})`,
      cells: new Map([...src.cells.entries()].map(([k, v]) => [k, { ...v, style: v.style ? { ...v.style } : undefined }])),
      maxRow: src.maxRow,
      maxCol: src.maxCol,
      merges: [...src.merges],
      colWidths: src.colWidths ? new Map(src.colWidths) : undefined,
      rowHeights: src.rowHeights ? new Map(src.rowHeights) : undefined,
      freeze: src.freeze ? { ...src.freeze } : undefined,
      tabColor: src.tabColor,
    };
    const sheets = [...excel.sheets];
    sheets.splice(index + 1, 0, copy);
    const nextExcel = { ...excel, sheets };
    ensureWorkbookXmlStructure(nextExcel);
    this.doc.set({ ...doc, excel: nextExcel });
    this.selectSheet(index + 1);
    this.afterExcelChange();
  }

  deleteExcelSheet(index = this.selectedSheet()): void {
    const doc = this.doc();
    const excel = doc?.excel;
    if (!doc || !excel || excel.sheets.length <= 1 || this.excelReadOnly()) return;
    this.sheetTabMenu.set(null);
    this.pushExcelHistory();
    const sheets = excel.sheets.filter((_, i) => i !== index);
    const nextExcel = { ...excel, sheets };
    ensureWorkbookXmlStructure(nextExcel);
    this.doc.set({ ...doc, excel: nextExcel });
    const next = Math.max(0, Math.min(this.selectedSheet(), sheets.length - 1));
    this.selectSheet(next);
    this.afterExcelChange();
  }

  startRenameSheet(index: number): void {
    if (this.excelReadOnly()) return;
    const sheet = this.doc()?.excel?.sheets[index];
    if (!sheet) return;
    this.sheetTabMenu.set(null);
    this.renamingSheetIndex.set(index);
    this.sheetNameDraft.set(sheet.name);
    setTimeout(() => {
      const input = this.hostRef.nativeElement.querySelector<HTMLInputElement>('.op-sheet-rename-input');
      input?.focus();
      input?.select();
    }, 0);
  }

  commitRenameSheet(): void {
    const idx = this.renamingSheetIndex();
    const doc = this.doc();
    const excel = doc?.excel;
    if (idx === null || !doc || !excel || this.excelReadOnly()) {
      this.renamingSheetIndex.set(null);
      return;
    }
    const target = excel.sheets[idx];
    const trimmed = this.sheetNameDraft().trim();
    this.renamingSheetIndex.set(null);
    if (!target || !trimmed || trimmed === target.name) return;
    if (excel.sheets.some((s, i) => i !== idx && s.name.toLowerCase() === trimmed.toLowerCase())) return;
    this.pushExcelHistory();
    target.name = trimmed;
    ensureWorkbookXmlStructure(excel);
    this.afterExcelChange();
  }

  cancelRenameSheet(): void {
    this.renamingSheetIndex.set(null);
  }

  setExcelSheetTabColor(index: number, color: string | undefined): void {
    if (this.excelReadOnly()) return;
    const sheet = this.doc()?.excel?.sheets[index];
    this.sheetTabMenu.set(null);
    if (!sheet) return;
    this.pushExcelHistory();
    sheet.tabColor = color;
    this.afterExcelChange();
  }

  openSheetTabMenu(index: number, event: MouseEvent): void {
    event.preventDefault();
    event.stopPropagation();
    const width = 200;
    const height = 250;
    const x = Math.max(4, Math.min(window.innerWidth - width - 4, event.clientX));
    const y = Math.max(4, Math.min(window.innerHeight - height - 4, event.clientY - height));
    this.sheetTabMenu.set({ x, y, index });
  }

  scrollSheetTabs(delta: number): void {
    const list = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-sheet-tabs');
    if (list) list.scrollBy({ left: delta, behavior: 'smooth' });
  }

  selectSlide(index: number): void {
    this.selectedSlide.set(index);
    this.selectedShapeId.set(null);
    this.pptSelectedShapeIds.set([]);
    const slide = this.currentSlide();
    this.pptNotesDraft.set(slide?.notes ?? '');
    this.pptBackground.set(slide?.background ?? '#ffffff');
    this.pptCommentIndex.set(0);
    this.pptCommentsOpen.set(false);
    this.pptSetupOpen.set(false);
  }

  addPptSlide(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    addSlide(ppt);
    this.selectedSlide.set(ppt.slides.length - 1);
    this.selectSlide(ppt.slides.length - 1);
    this.pptTick.update((value) => value + 1);
    this.dirty.set(true);
  }

  duplicatePptSlide(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    addSlide(ppt, this.selectedSlide());
    this.selectSlide(ppt.slides.length - 1);
    this.pptTick.update((value) => value + 1);
    this.dirty.set(true);
  }

  deletePptSlide(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    const index = this.selectedSlide();
    this.pushPptHistory();
    if (!deleteSlide(ppt, index)) return;
    this.selectedSlide.set(Math.min(index, ppt.slides.length - 1));
    this.selectSlide(this.selectedSlide());
    this.pptTick.update((value) => value + 1);
    this.dirty.set(true);
  }

  movePptSlide(delta: number): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    const target = this.selectedSlide() + delta;
    this.pushPptHistory();
    if (!moveSlide(ppt, this.selectedSlide(), target)) return;
    this.selectedSlide.set(target);
    this.pptTick.update((value) => value + 1);
    this.dirty.set(true);
  }

  togglePptHidden(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    if (toggleSlideHidden(ppt, this.selectedSlide())) {
      this.pptTick.update((value) => value + 1);
      this.dirty.set(true);
    }
  }

  togglePptNotes(): void {
    this.pptNotesOpen.update((value) => !value);
    this.pptCommentsOpen.set(false);
    this.pptSetupOpen.set(false);
    this.pptNotesDraft.set(this.currentSlide()?.notes ?? '');
  }

  savePptNotes(): void {
    const ppt = this.ppt();
    if (!ppt) return;
    const index = this.selectedSlide();
    if (setSlideNotes(ppt, index, this.pptNotesDraft())) {
      this.pptTick.update((value) => value + 1);
      this.dirty.set(true);
    }
  }

  togglePptComments(): void {
    this.pptCommentsOpen.update((value) => !value);
    this.pptNotesOpen.set(false);
    this.pptSetupOpen.set(false);
    this.pptCommentIndex.set(0);
  }

  addPptComment(): void {
    const ppt = this.ppt();
    if (!ppt) return;
    const text = this.pptCommentDraft().trim();
    if (!text) return;
    if (addSlideComment(ppt, this.selectedSlide(), text, this.authorName(), new Date().toISOString())) {
      this.pptCommentDraft.set('');
      this.pptCommentIndex.update((value) => Math.max(0, this.slideComments().length - 1));
      this.pptTick.update((value) => value + 1);
      this.dirty.set(true);
    }
  }

  deletePptComment(id: number): void {
    const ppt = this.ppt();
    if (!ppt) return;
    if (deleteSlideComment(ppt, this.selectedSlide(), id)) {
      this.pptCommentIndex.set(0);
      this.pptTick.update((value) => value + 1);
      this.dirty.set(true);
    }
  }

  nextPptComment(delta: number): void {
    const comments = this.slideComments();
    if (!comments.length) return;
    this.pptCommentIndex.set((this.pptCommentIndex() + delta + comments.length) % comments.length);
  }

  togglePptSetup(): void {
    this.pptSetupOpen.update((value) => !value);
    this.pptNotesOpen.set(false);
    this.pptCommentsOpen.set(false);
    this.pptBackground.set(this.currentSlide()?.background ?? '#ffffff');
    this.pptSize.set(this.ppt()?.width === 960 ? '4:3' : '16:9');
  }

  applyPptBackground(color: string): void {
    const ppt = this.ppt();
    if (!ppt) return;
    this.pptBackground.set(color);
    if (setSlideBackground(ppt, this.selectedSlide(), color)) {
      this.pptTick.update((value) => value + 1);
      this.dirty.set(true);
    }
  }

  clearPptBackground(): void {
    const ppt = this.ppt();
    if (!ppt) return;
    if (setSlideBackground(ppt, this.selectedSlide(), null)) {
      this.pptBackground.set('#ffffff');
      this.pptTick.update((value) => value + 1);
      this.dirty.set(true);
    }
  }

  applyPptSize(value: string): void {
    const ppt = this.ppt();
    if (!ppt) return;
    this.pptSize.set(value === '4:3' ? '4:3' : '16:9');
    setSlideSize(ppt, this.pptSize() === '4:3' ? 960 : 1280, 720);
    this.pptTick.update((value) => value + 1);
    this.dirty.set(true);
  }

  selectShape(shape: PptShape): void {
    this.selectedShapeId.set(shape.id);
    if (shape.kind === 'smartart' && shape.smartArtNodes?.length) {
      this.smartArtShape.set(shape);
      this.smartArtDraft.set(shape.smartArtNodes.map((item) => item.text));
      this.smartArtOpen.set(true);
      this.pptEffectsOpen.set(false);
    } else {
      this.smartArtShape.set(null);
      this.smartArtOpen.set(false);
    }
  }

  updateSmartArtDraft(index: number, value: string): void {
    this.smartArtDraft.update((list) => list.map((item, position) => position === index ? value : item));
  }

  applySmartArt(): void {
    const shape = this.smartArtShape();
    if (!shape?.smartArtNodes) return;
    const draft = this.smartArtDraft();
    shape.smartArtNodes.forEach((item, index) => {
      const text = draft[index] ?? item.text;
      item.text = text;
      if (item.node) item.node.text = text;
    });
    shape.text = shape.smartArtNodes.map((item) => item.text).filter(Boolean).join(' · ') || '[SmartArt]';
    this.markPptDirty();
  }

  toggleSmartArt(): void {
    this.smartArtOpen.update((open) => !open);
  }

  mediaUrlFor(shape: PptShape): string | null {
    if (!shape.mediaPath || (shape.kind !== 'video' && shape.kind !== 'audio')) return null;
    const cached = this.mediaUrls.get(shape.mediaPath);
    if (cached) return cached;
    const bytes = this.doc()?.ppt?.packageEntries?.get(shape.mediaPath);
    if (!bytes) return null;
    const url = URL.createObjectURL(new Blob([bytes as BlobPart], { type: mediaMimeType(shape.mediaPath) }));
    this.mediaUrls.set(shape.mediaPath, url);
    return url;
  }

  private revokeMedia(): void {
    this.mediaUrls.forEach((url) => URL.revokeObjectURL(url));
    this.mediaUrls.clear();
    this.wordMediaUrls.forEach((url) => URL.revokeObjectURL(url));
    this.wordMediaUrls.clear();
  }

  private headerImagesCache = new WeakMap<XmlNode, Array<{ path: string; width: number; height: number; alt?: string }>>();

  wordHeaderImages(ref: { path: string; xmlRoot?: XmlNode } | null): Array<{ path: string; width: number; height: number; alt?: string }> {
    if (!ref?.xmlRoot) return [];
    const hit = this.headerImagesCache.get(ref.xmlRoot);
    if (hit) return hit;
    const entries = this.word()?.packageEntries;
    if (!entries) return [];
    const slash = ref.path.lastIndexOf('/');
    const dir = ref.path.slice(0, slash);
    const relsPath = `${dir}/_rels/${ref.path.slice(slash + 1)}.rels`;
    const relsBytes = entries.get(relsPath);
    const relMap = new Map<string, string>();
    if (relsBytes) {
      const rels = parseXml(new TextDecoder('utf-8').decode(relsBytes));
      for (const rel of descendants(rels, 'Relationship')) {
        const id = attr(rel, 'Id');
        const target = attr(rel, 'Target');
        if (id && target) relMap.set(id, target);
      }
    }
    const result = descendants(ref.xmlRoot, 'w:drawing').flatMap((drawing) => {
      const blip = descendants(drawing, 'a:blip')[0];
      const embed = attr(blip, 'r:embed');
      const target = embed ? relMap.get(embed) : undefined;
      if (!target) return [];
      const targetPath = target.startsWith('/') ? target.slice(1) : target.startsWith('..')
        ? new URL(target, `http://x/${dir}/`).pathname.slice(1)
        : `${dir}/${target}`;
      const ext = descendants(drawing, 'wp:extent')[0];
      const width = Math.round(Number(attr(ext, 'cx') ?? 0) / 9525) || 96;
      const height = Math.round(Number(attr(ext, 'cy') ?? 0) / 9525) || 32;
      const docPr = descendants(drawing, 'wp:docPr')[0];
      return [{ path: targetPath, width, height, alt: attr(docPr, 'descr') ?? undefined }];
    });
    this.headerImagesCache.set(ref.xmlRoot, result);
    return result;
  }

  wordImageUrl(path: string | undefined): string | null {
    if (!path) return null;
    const cached = this.wordMediaUrls.get(path);
    if (cached) return cached;
    const bytes = this.word()?.packageEntries?.get(path);
    if (!bytes) return null;
    const mime = mediaMimeType(path);
    const payload = mime === 'image/svg+xml' ? sanitizeSvgBytes(bytes) : bytes;
    const url = URL.createObjectURL(new Blob([payload as BlobPart], { type: mime }));
    this.wordMediaUrls.set(path, url);
    return url;
  }

  private swipeStartX = 0;

  onSwipeStart(event: TouchEvent): void {
    this.swipeStartX = event.changedTouches[0]?.clientX ?? 0;
  }

  onSwipeEnd(event: TouchEvent, target: 'slide' | 'sheet'): void {
    const end = event.changedTouches[0]?.clientX ?? this.swipeStartX;
    const delta = end - this.swipeStartX;
    if (Math.abs(delta) < 40) return;
    if (target === 'slide') {
      if (delta < 0) this.nextSlide();
      else this.prevSlide();
      return;
    }
    const sheets = this.excel()?.sheets.length ?? 0;
    if (!sheets) return;
    const next = Math.min(sheets - 1, Math.max(0, this.selectedSheet() + (delta < 0 ? 1 : -1)));
    this.selectSheet(next);
  }

  togglePptEffects(): void {
    this.pptEffectsOpen.update((open) => !open);
  }

  applyTransitionToSlide(): void {
    const slide = this.currentSlide();
    if (!slide?.xmlRoot) return;
    const transition: PptTransition = {
      type: this.transitionType(), durationMs: this.transitionDuration(),
    };
    applyTransition(slide.xmlRoot, transition);
    slide.transition = transition;
    this.markPptDirty();
  }

  applyTransitionEverywhere(): void {
    const ppt = this.ppt();
    if (!ppt) return;
    const transition: PptTransition = {
      type: this.transitionType(), durationMs: this.transitionDuration(),
    };
    for (const slide of ppt.slides) {
      if (!slide.xmlRoot) continue;
      applyTransition(slide.xmlRoot, transition);
      slide.transition = { ...transition };
    }
    this.markPptDirty();
  }

  addShapeAnimation(): void {
    const slide = this.currentSlide();
    const shapeId = this.selectedShapeId();
    this.pptEffectStatus.set(`add:${shapeId ?? 'null'}:${slide ? (slide.xmlRoot ? 'root' : 'noroot') : 'noslide'}`);
    if (!slide?.xmlRoot || !shapeId) return;
    const animation: PptAnimation = {
      targetId: shapeId,
      effect: this.animationEffect(),
      durationMs: 500,
      delayMs: 0,
      trigger: this.animationTrigger(),
    };
    const next = [...(slide.animations ?? []), animation];
    applyAnimations(slide.xmlRoot, next);
    slide.animations = next;
    this.pptEffectStatus.set(`added:${next.length}`);
    this.markPptDirty();
  }

  removeShapeAnimation(index: number): void {
    const slide = this.currentSlide();
    if (!slide?.xmlRoot) return;
    const next = (slide.animations ?? []).filter((_, position) => position !== index);
    applyAnimations(slide.xmlRoot, next);
    slide.animations = next;
    this.markPptDirty();
  }

  shapeAnimation(shapeId: string): PptAnimation | undefined {
    return this.slideAnimations().find((animation) => animation.targetId === shapeId);
  }

  animationClass(shapeId: string): string {
    if (!this.presenting()) return '';
    const animation = this.shapeAnimation(shapeId);
    return animation ? animationCss(animation.effect) : '';
  }

  animationDelay(shapeId: string): string {
    const animation = this.shapeAnimation(shapeId);
    if (!animation || !this.presenting()) return '0ms';
    return `${animation.delayMs}ms`;
  }

  slideTransitionClass(): string {
    const transition = this.currentSlide()?.transition;
    return transition ? transitionCss(transition.type) : '';
  }

  slideTransitionDuration(): string {
    return `${this.currentSlide()?.transition?.durationMs ?? 500}ms`;
  }

  private markPptDirty(): void {
    const doc = this.doc();
    if (doc) this.doc.set({ ...doc });
    this.dirty.set(true);
  }

  readonly pptPanel = signal<PptPanelId>('none');
  readonly pptViewMode = signal<PptViewMode>('normal');
  readonly pptSelectedShapeIds = signal<string[]>([]);
  readonly pptPaneWidth = signal(256);
  readonly pptInkTool = signal<PptInkTool>('none');
  readonly pptInkColor = signal('#dc2626');
  readonly pptInkWidth = signal(3);
  readonly pptShowRuler = signal(false);
  readonly pptPreviewActive = signal(false);
  readonly pptPresentStep = signal(0);
  readonly pptCustomSequence = signal<number[] | null>(null);
  private readonly pptHistory = new PptHistoryStack(50);
  private presenterChannel: BroadcastChannel | null = null;
  private pptGeomSnapshotTaken = false;
  readonly pptTr = (key: string): string => this.i18n.t(key);
  readonly pptReadOnly = computed(() => Boolean(this.ppt()?.readOnlyLegacy) || this.readingView());
  readonly canUndoPpt = computed(() => { this.pptTick(); return this.pptHistory.canUndo; });
  readonly canRedoPpt = computed(() => { this.pptTick(); return this.pptHistory.canRedo; });
  readonly selectedPptShape = computed<PptShape | null>(() => {
    this.pptTick();
    const id = this.pptSelectedShapeIds()[0];
    return id ? (this.currentSlide()?.shapes.find((s) => s.id === id) ?? null) : null;
  });

  private pushPptHistory(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pptHistory.push(ppt, this.selectedSlide());
  }

  undoPpt(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    const nextIdx = this.pptHistory.undo(ppt, this.selectedSlide());
    if (nextIdx === null) return;
    this.selectedSlide.set(nextIdx);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  redoPpt(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    const nextIdx = this.pptHistory.redo(ppt, this.selectedSlide());
    if (nextIdx === null) return;
    this.selectedSlide.set(nextIdx);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  togglePptShapeBold(): void {
    const s = this.selectedPptShape();
    if (s) this.handlePptShapeStyleApply({ bold: !s.bold });
  }

  togglePptShapeItalic(): void {
    const s = this.selectedPptShape();
    if (s) this.handlePptShapeStyleApply({ italic: !s.italic });
  }

  togglePptShapeUnderline(): void {
    const s = this.selectedPptShape();
    if (s) this.handlePptShapeStyleApply({ underline: !s.underline });
  }

  setPptShapeFont(fontFamily: string): void {
    if (this.selectedPptShape()) this.handlePptShapeStyleApply({ fontFamily });
  }

  setPptShapeFontSize(fontSizePt: number): void {
    if (this.selectedPptShape() && Number.isFinite(fontSizePt) && fontSizePt > 0) {
      this.handlePptShapeStyleApply({ fontSizePt });
    }
  }

  setPptShapeAlign(align: 'left' | 'center' | 'right'): void {
    if (this.selectedPptShape()) this.handlePptShapeStyleApply({ align });
  }

  onPptQuickPictureInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) {
      void this.handlePptInsertObject({ kind: 'picture', file });
      input.value = '';
    }
  }

  applyQuickPptTransition(type: PptTransitionType): void {
    this.handlePptTransitionApply({ type, durationMs: 500, all: false });
  }

  applyQuickPptAnimation(effect: 'appear' | 'fade' | 'fly-in'): void {
    const targetId = this.pptSelectedShapeIds()[0];
    if (!targetId) return;
    this.handlePptAnimationAdd({ targetId, effect, direction: effect === 'fly-in' ? 'bottom' : undefined, durationMs: 500, delayMs: 0, trigger: 'click' });
  }

  togglePptViewingMode(): void {
    this.readingView.update((v) => !v);
    if (this.readingView()) this.pptSelectedShapeIds.set([]);
  }

  togglePptPanel(panel: PptPanelId): void {
    this.pptPanel.update((cur) => (cur === panel ? 'none' : panel));
  }

  onPptPaneWidthChange(width: number): void {
    this.pptPaneWidth.set(width);
    try {
      const url = new URL(location.href);
      url.searchParams.set('pane', String(width));
      history.replaceState(null, '', url.toString());
    } catch { /* ignore */ }
  }

  onPptNotesToggle(): void {
    this.pptNotesOpen.update((v) => !v);
    this.pptNotesDraft.set(this.currentSlide()?.notes ?? '');
    try {
      const url = new URL(location.href);
      url.searchParams.set('notes', this.pptNotesOpen() ? '1' : '0');
      history.replaceState(null, '', url.toString());
    } catch { /* ignore */ }
  }

  onPptNotesChange(text: string): void {
    this.pptNotesDraft.set(text);
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    if (setSlideNotes(ppt, this.selectedSlide(), text)) {
      this.dirty.set(true);
    }
  }

  onPptSelectionChange(ids: string[]): void {
    this.pptSelectedShapeIds.set(ids);
    this.selectedShapeId.set(ids[0] ?? null);
  }

  onPptShapeGeomChange(ev: PptShapeGeomEvent): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    if (!this.pptGeomSnapshotTaken) {
      this.pushPptHistory();
      this.pptGeomSnapshotTaken = true;
    }
    updatePptShapeGeometry(slide, ev.shapeId, ev);
    this.pptTick.update((v) => v + 1);
  }

  onPptShapeGeomCommit(): void {
    this.pptGeomSnapshotTaken = false;
    if (this.pptReadOnly()) return;
    this.dirty.set(true);
    this.pptTick.update((v) => v + 1);
  }

  onPptShapeTextCommit(ev: PptShapeTextEvent): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    this.pushPptHistory();
    updatePptShapeText(slide, ev.shapeId, ev.text);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  onPptTableCellCommit(ev: PptTableCellEvent): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    this.pushPptHistory();
    updatePptTableCell(slide, ev.shapeId, ev.row, ev.col, ev.value);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptSlideAction(ev: PptSlideActionEvent): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    if (ev.action === 'add') {
      addSlideWithLayout(ppt, 'TITLE_CONTENT');
      this.selectedSlide.set(ppt.slides.length - 1);
    } else if (ev.action === 'duplicate') {
      addSlide(ppt, ev.index);
      this.selectedSlide.set(ppt.slides.length - 1);
    } else if (ev.action === 'delete') {
      if (deleteSlide(ppt, ev.index)) {
        this.selectedSlide.set(Math.min(ev.index, ppt.slides.length - 1));
      }
    } else if (ev.action === 'toggleHide') {
      toggleSlideHidden(ppt, ev.index);
    }
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptSlideReorder(ev: { from: number; to: number }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    if (moveSlide(ppt, ev.from, ev.to)) {
      this.selectedSlide.set(ev.to);
      this.pptTick.update((v) => v + 1);
      this.dirty.set(true);
    }
  }

  handlePptShapeAction(ev: PptShapeActionEvent): void {
    const slide = this.currentSlide();
    if (!slide || !ev.shapeIds.length || this.pptReadOnly()) return;
    this.pushPptHistory();
    if (ev.action === 'duplicate') {
      const copies = duplicatePptShapes(slide, ev.shapeIds);
      this.onPptSelectionChange(copies.map((c) => c.id));
    } else if (ev.action === 'delete') {
      deletePptShapes(slide, ev.shapeIds);
      this.onPptSelectionChange([]);
    } else if (ev.action === 'group') {
      const g = groupPptShapes(slide, ev.shapeIds);
      if (g) this.onPptSelectionChange([g.id]);
    } else if (ev.action === 'ungroup') {
      const kids = ungroupPptShape(slide, ev.shapeIds[0]);
      if (kids.length) this.onPptSelectionChange(kids.map((k) => k.id));
    } else {
      reorderPptShapeZ(slide, ev.shapeIds[0], ev.action);
    }
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptInkEvent(ev: PptInkEvent): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    if (ev.type === 'add' && ev.stroke) {
      this.pushPptHistory();
      addSlideInkStroke(ppt, this.selectedSlide(), ev.stroke);
      this.pptTick.update((v) => v + 1);
      this.dirty.set(true);
    } else if (ev.type === 'erase' && ev.x !== undefined && ev.y !== undefined) {
      if (eraseSlideInkAt(ppt, this.selectedSlide(), ev.x, ev.y) > 0) {
        this.pptTick.update((v) => v + 1);
        this.dirty.set(true);
      }
    }
  }

  clearCurrentPptInk(): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    clearSlideInk(ppt, this.selectedSlide());
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptLayoutApply(ev: { layoutId: Parameters<typeof applySlideLayout>[2]; addNew: boolean }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    if (ev.addNew) {
      addSlideWithLayout(ppt, ev.layoutId);
      this.selectedSlide.set(ppt.slides.length - 1);
    } else {
      applySlideLayout(ppt, this.selectedSlide(), ev.layoutId);
    }
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  async handlePptInsertObject(ev: PptInsertEvent): Promise<void> {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    const idx = this.selectedSlide();
    let created: PptShape | null = null;
    if (ev.kind === 'shape' && ev.shapeType) {
      created = insertPptShape(ppt, idx, ev.shapeType);
    } else if (ev.kind === 'icon' && ev.iconId) {
      created = insertPptIcon(ppt, idx, ev.iconId, ev.color ?? '#1D4ED8');
    } else if (ev.kind === 'table') {
      created = insertPptTable(ppt, idx, ev.rows ?? 3, ev.cols ?? 3);
    } else if (ev.kind === 'smartart' && ev.smartArtLayout) {
      created = insertPptSmartArt(ppt, idx, ev.smartArtLayout, ev.smartArtItems ?? [], ev.color ?? '#1D4ED8');
    } else if (ev.kind === 'chart') {
      created = await insertPptChart(ppt, idx, {
        type: ev.chartType ?? 'column',
        title: ev.chartTitle ?? 'Chart',
        categories: ['Q1', 'Q2', 'Q3', 'Q4'],
        series: [{ label: 'Series 1', values: [42, 68, 54, 82], color: '#2563EB' }],
        showLegend: true,
      });
    } else if (ev.kind === 'picture' && ev.file) {
      const bytes = new Uint8Array(await ev.file.arrayBuffer());
      created = insertPptPicture(ppt, idx, bytes, ev.file.type || 'image/png', ev.file.name);
    } else if ((ev.kind === 'video' || ev.kind === 'audio') && ev.file) {
      const bytes = new Uint8Array(await ev.file.arrayBuffer());
      created = insertPptMedia(ppt, idx, ev.kind, bytes, ev.file.type, ev.file.name);
    } else if (ev.kind === 'link' && ev.link && this.pptSelectedShapeIds()[0]) {
      setPptShapeLink(ppt, idx, this.pptSelectedShapeIds()[0], ev.link);
    }
    if (created) this.onPptSelectionChange([created.id]);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptThemeApply(ev: { themeId: string; variantId: string }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    applyPptTheme(ppt, ev.themeId, ev.variantId);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptBgSolid(ev: { color: string; all: boolean }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    if (ev.all) {
      ppt.slides.forEach((_, i) => setSlideBackground(ppt, i, ev.color));
    } else {
      setSlideBackground(ppt, this.selectedSlide(), ev.color);
    }
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptBgGradient(ev: { start: string; end: string }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    setSlideBackgroundGradient(ppt, this.selectedSlide(), ev.start, ev.end);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptHeaderFooter(ev: { opts: Parameters<typeof applyPptHeaderFooter>[2]; all: boolean }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    applyPptHeaderFooter(ppt, this.selectedSlide(), ev.opts, ev.all);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptTransitionApply(ev: { type: PptTransitionType; durationMs: number; advanceAfterMs?: number; all: boolean }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    const transition: PptTransition = { type: ev.type, durationMs: ev.durationMs, advanceAfterMs: ev.advanceAfterMs };
    const targets = ev.all ? ppt.slides : [this.currentSlide()].filter(Boolean);
    for (const s of targets) {
      if (s!.xmlRoot) applyTransition(s!.xmlRoot, transition);
      s!.transition = { ...transition };
    }
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptAnimationAdd(anim: PptAnimation): void {
    const slide = this.currentSlide();
    if (!slide?.xmlRoot || this.pptReadOnly()) return;
    this.pushPptHistory();
    const next = [...(slide.animations ?? []), anim];
    applyAnimations(slide.xmlRoot, next);
    slide.animations = next;
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptAnimationMove(ev: { index: number; delta: -1 | 1 }): void {
    const slide = this.currentSlide();
    if (!slide?.xmlRoot || this.pptReadOnly()) return;
    this.pushPptHistory();
    slide.animations = moveAnimationAt(slide.xmlRoot, slide.animations ?? [], ev.index, ev.delta);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptShapeAlign(mode: PptAlignMode): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    alignPptShapes(ppt, this.selectedSlide(), this.pptSelectedShapeIds(), mode);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptShapeDistribute(axis: 'horizontal' | 'vertical'): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    this.pushPptHistory();
    distributePptShapes(slide, this.pptSelectedShapeIds(), axis);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptShapeRename(ev: { shapeId: string; name: string }): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    this.pushPptHistory();
    renamePptShape(slide, ev.shapeId, ev.name);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptShapeToggleHide(shapeId: string): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    this.pushPptHistory();
    togglePptShapeHidden(slide, shapeId);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptShapeStyleApply(patch: Partial<PptShape>): void {
    const slide = this.currentSlide();
    if (!slide || this.pptReadOnly()) return;
    this.pushPptHistory();
    for (const id of this.pptSelectedShapeIds()) {
      updatePptShapeStyle(slide, id, patch);
    }
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptReplaceAll(ev: { query: string; replacement: string; caseSensitive: boolean }): void {
    const ppt = this.ppt();
    if (!ppt || this.pptReadOnly()) return;
    this.pushPptHistory();
    replaceInPpt(ppt, ev.query, ev.replacement, ev.caseSensitive);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptCommentAdd(text: string): void {
    const ppt = this.ppt();
    if (!ppt) return;
    addSlideComment(ppt, this.selectedSlide(), text, this.authorName(), new Date().toISOString());
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptCommentReply(ev: { commentId: number; text: string }): void {
    const ppt = this.ppt();
    if (!ppt) return;
    replyToSlideComment(ppt, this.selectedSlide(), ev.commentId, ev.text, this.authorName(), new Date().toISOString());
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptCommentResolve(commentId: number): void {
    const ppt = this.ppt();
    if (!ppt) return;
    toggleResolveSlideComment(ppt, this.selectedSlide(), commentId);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptCustomShowSave(ev: { name: string; slideIndexes: number[] }): void {
    const ppt = this.ppt();
    if (!ppt) return;
    saveCustomShow(ppt, ev.name, ev.slideIndexes);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  handlePptCustomShowDelete(showId: number): void {
    const ppt = this.ppt();
    if (!ppt) return;
    deleteCustomShow(ppt, showId);
    this.pptTick.update((v) => v + 1);
    this.dirty.set(true);
  }

  previewCurrentSlideEffects(): void {
    this.pptPreviewActive.set(false);
    setTimeout(() => this.pptPreviewActive.set(true), 20);
    setTimeout(() => this.pptPreviewActive.set(false), 1800);
  }

  async exportPptJpeg(): Promise<void> {
    const ppt = this.ppt();
    const slide = this.currentSlide();
    if (!ppt || !slide) return;
    const bytes = await exportPptSlideJpeg(slide, ppt, Math.max(1280, ppt.width), Math.max(720, ppt.height));
    const base = (this.doc()?.fileName ?? 'slide').replace(/\.[^.]+$/, '');
    this.triggerDownload(bytes, `${base}-slide-${this.selectedSlide() + 1}.jpg`, 'image/jpeg');
  }

  async exportPptPdf(): Promise<void> {
    const ppt = this.ppt();
    if (!ppt) return;
    const bytes = await exportPptToPdf(ppt);
    const base = (this.doc()?.fileName ?? 'presentation').replace(/\.[^.]+$/, '');
    this.triggerDownload(bytes, `${base}.pdf`, 'application/pdf');
  }

  private triggerDownload(bytes: Uint8Array, fileName: string, mime: string): void {
    const url = URL.createObjectURL(new Blob([bytes as BlobPart], { type: mime }));
    const a = document.createElement('a');
    a.href = url;
    a.download = fileName;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }

  private postPresenterSync(): void {
    const ppt = this.ppt();
    if (!ppt || !this.presenterChannel) return;
    const idx = this.selectedSlide();
    const nextIdx = Math.min(ppt.slides.length - 1, idx + 1);
    const slide = ppt.slides[idx];
    const nextSlide = ppt.slides[nextIdx];
    this.presenterChannel.postMessage({
      slideIndex: idx,
      total: ppt.slides.length,
      title: slide?.shapes[0]?.text ?? '',
      notes: slide?.notes ?? '',
      nextTitle: nextSlide?.shapes[0]?.text ?? '',
    });
  }

  openPresenterView(): void {
    const ppt = this.ppt();
    if (!ppt) return;
    try {
      const win = window.open('', 'ppt-presenter', 'width=960,height=640');
      if (!win) {
        this.pptNotesOpen.set(true);
        void this.present(this.selectedSlide());
        return;
      }
      const nextIdx = Math.min(ppt.slides.length - 1, this.selectedSlide() + 1);
      const slide = ppt.slides[this.selectedSlide()];
      const nextSlide = ppt.slides[nextIdx];
      const esc = (v: string) => v.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
      win.document.write(
        `<!doctype html><html><head><title>Presenter View</title>`
        + `<style>body{font-family:system-ui;background:#141414;color:#f3f2f1;margin:0;padding:20px;display:grid;grid-template-columns:2fr 1fr;gap:16px}`
        + `.card{background:#252423;padding:16px;border:1px solid #3b3a39}`
        + `.timer{font-variant-numeric:tabular-nums;font-size:20px;color:#f07152;margin-bottom:8px}</style></head><body>`
        + `<div class="card"><div class="timer" id="timer">00:00</div><h3 id="head">Slide ${this.selectedSlide() + 1} / ${ppt.slides.length}</h3><p id="title">${esc(slide?.shapes[0]?.text ?? '')}</p>`
        + `<h4>Notes</h4><p id="notes">${esc(slide?.notes ?? '')}</p></div>`
        + `<div class="card"><h4 id="nextHead">Next (${nextIdx + 1})</h4><p id="nextTitle">${esc(nextSlide?.shapes[0]?.text ?? '')}</p></div>`
        + `<script>const t0=Date.now();setInterval(()=>{const s=Math.floor((Date.now()-t0)/1000);document.getElementById('timer').textContent=String(Math.floor(s/60)).padStart(2,'0')+':'+String(s%60).padStart(2,'0');},1000);`
        + `if(typeof BroadcastChannel!=='undefined'){const ch=new BroadcastChannel('office-ppt-presenter');ch.onmessage=(e)=>{const d=e.data||{};`
        + `document.getElementById('head').textContent='Slide '+(d.slideIndex+1)+' / '+d.total;`
        + `document.getElementById('title').textContent=d.title||'';document.getElementById('notes').textContent=d.notes||'';`
        + `document.getElementById('nextHead').textContent='Next ('+Math.min(d.total,d.slideIndex+2)+')';document.getElementById('nextTitle').textContent=d.nextTitle||'';};}</script>`
        + `</body></html>`,
      );
      win.document.close();
      if (typeof BroadcastChannel !== 'undefined') {
        this.presenterChannel?.close();
        this.presenterChannel = new BroadcastChannel('office-ppt-presenter');
      }
      void this.present(this.selectedSlide());
    } catch {
      this.pptNotesOpen.set(true);
      void this.present(this.selectedSlide());
    }
  }

  advancePresent(delta: 1 | -1): void {
    const ppt = this.ppt();
    if (!ppt) return;
    const seq = this.pptCustomSequence();
    const clickAnims = (this.currentSlide()?.animations ?? []).filter((a) => a.trigger === 'click').length;
    if (delta > 0 && this.pptPresentStep() < clickAnims) {
      this.pptPresentStep.update((s) => s + 1);
      return;
    }
    this.pptPresentStep.set(0);
    if (seq?.length) {
      const pos = Math.max(0, seq.indexOf(this.selectedSlide()));
      const nextPos = Math.max(0, Math.min(seq.length - 1, pos + delta));
      this.selectedSlide.set(seq[nextPos]);
      this.postPresenterSync();
      return;
    }
    let idx = this.selectedSlide() + delta;
    while (idx >= 0 && idx < ppt.slides.length && ppt.slides[idx].hidden) idx += delta;
    if (idx >= 0 && idx < ppt.slides.length) {
      this.selectedSlide.set(idx);
      this.postPresenterSync();
    }
  }

  async present(startIndex?: number, customSequence?: number[]): Promise<void> {
    const ppt = this.ppt();
    if (!ppt) return;
    this.pptCustomSequence.set(customSequence?.length ? customSequence : null);
    this.pptPresentStep.set(0);
    if (customSequence?.length) {
      this.selectedSlide.set(customSequence[0]);
    } else if (startIndex !== undefined) {
      this.selectedSlide.set(Math.max(0, Math.min(ppt.slides.length - 1, startIndex)));
    }
    // Skip hidden starting slide
    if (ppt.slides[this.selectedSlide()]?.hidden) {
      const firstVisible = ppt.slides.findIndex((s) => !s.hidden);
      if (firstVisible >= 0) this.selectedSlide.set(firstVisible);
    }
    this.presenting.set(true);
    try {
      await this.hostRef.nativeElement.requestFullscreen();
    } catch {
      /* Browser may deny fullscreen; in-tab presentation overlay still works cleanly. */
    }
  }

  exitPresent(): void {
    this.presenting.set(false);
    this.pptCustomSequence.set(null);
    this.presenterChannel?.close();
    this.presenterChannel = null;
    if (document.fullscreenElement) {
      void document.exitFullscreen().catch(() => undefined);
    }
  }

  nextSlide(): void {
    const slides = this.ppt()?.slides ?? [];
    if (!slides.length) return;
    this.selectedSlide.update((index) => Math.min(slides.length - 1, index + 1));
  }

  prevSlide(): void {
    this.selectedSlide.update((index) => Math.max(0, index - 1));
  }

  @HostListener('document:fullscreenchange')
  onFullscreenChange(): void {
    this.pdfFullscreen.set(Boolean(document.fullscreenElement));
    if (!document.fullscreenElement && this.presenting()) this.presenting.set(false);
  }

  onGridMoveRange(event: { source: string; target: string }): void {
    const sheet = this.currentSheet();
    if (!sheet || this.excelReadOnly()) return;
    const src = rangeBounds(normalizeRange(event.source) ?? event.source);
    const tgt = parseCellRef(event.target);
    if (!src || !tgt) return;
    const snapshot: Array<{ row: number; col: number; cell: ExcelCell }> = [];
    for (let row = src.r1; row <= src.r2; row += 1) {
      for (let col = src.c1; col <= src.c2; col += 1) {
        const cell = sheet.cells.get(`${numberToColumn(col)}${row}`);
        if (cell) snapshot.push({ row, col, cell });
      }
    }
    if (!snapshot.length) return;
    const dRow = tgt.row - src.r1;
    const dCol = tgt.col - src.c1;
    this.pushExcelHistory();
    for (const entry of snapshot) sheet.cells.delete(`${numberToColumn(entry.col)}${entry.row}`);
    let maxRow = 0;
    let maxCol = 0;
    for (const entry of snapshot) {
      const row = tgt.row + (entry.row - src.r1);
      const col = tgt.col + (entry.col - src.c1);
      const ref = `${numberToColumn(col)}${row}`;
      sheet.cells.set(ref, {
        ...entry.cell,
        ref,
        row,
        col,
        spillParent: undefined,
        spillRange: undefined,
      });
      maxRow = Math.max(maxRow, row);
      maxCol = Math.max(maxCol, col);
    }
    sheet.maxRow = Math.max(sheet.maxRow, maxRow);
    sheet.maxCol = Math.max(sheet.maxCol, maxCol);
    // External formulas that referenced the moved cells follow them, like Excel.
    const movedRefs = new Set(snapshot.map((entry) => `${numberToColumn(tgt.col + (entry.col - src.c1))}${tgt.row + (entry.row - src.r1)}`));
    for (const [ref, cell] of sheet.cells) {
      if (movedRefs.has(ref) || !cell.formula) continue;
      cell.formula = rewriteFormulaForRangeMove(cell.formula, src, dRow, dCol);
    }
    if (!this.excelManualCalc()) {
      const excelDoc = this.doc()?.excel;
      if (excelDoc) recalculateWorkbook(excelDoc);
      else recalculateSheet(sheet);
    }
    const startRef = `${numberToColumn(tgt.col)}${tgt.row}`;
    const endRef = `${numberToColumn(tgt.col + (src.c2 - src.c1))}${tgt.row + (src.r2 - src.r1)}`;
    this.excelRange.set(startRef === endRef ? startRef : `${startRef}:${endRef}`);
    this.selectedCell.set(startRef);
    this.afterExcelChange();
    this.excelGrid?.redraw();
  }

  onGridSelection(range: string): void {
    this.excelRange.set(range);
    this.excelFormulaDraftText.set(null);
    this.cellError.set(null);
    this.excelContextMenu.set(null);
    this.sheetTabMenu.set(null);
    const painter = this.excelFormatPainter();
    if (painter && !this.excelReadOnly()) {
      this.excelFormatPainter.set(null);
      this.applyExcelFormat(painter);
    }
  }

  goToExcelRef(value: string): void {
    const trimmed = value.trim().toUpperCase();
    const range = normalizeRange(trimmed) ?? (parseCellRef(trimmed) ? trimmed : null);
    if (!range) {
      this.cellError.set('INVALID_REFERENCE');
      return;
    }
    this.excelRange.set(range);
    const active = range.split(':').pop() ?? range;
    this.selectedCell.set(active);
    this.excelFormulaDraftText.set(null);
    this.excelCommentDraft.set(this.currentSheet()?.comments?.get(active)?.text ?? '');
    this.excelGrid?.setSelection(range);
    this.excelGrid?.focus();
    this.cellError.set(null);
  }

  onGridActive(ref: string): void {
    if (this.ribbonOverlayOpen()) this.ribbonOverlayOpen.set(false);
    if (this.selectedCell() === ref) return;
    this.selectedCell.set(ref);
    this.excelFormulaDraftText.set(null);
    this.excelCommentDraft.set(this.currentSheet()?.comments?.get(ref)?.text ?? '');
  }

  onGridEditingText(text: string): void {
    this.pointPickSpan = null;
    this.excelFormulaDraftText.set(text);
    this.excelFormulaAcIndex.set(0);
  }

  onGridFormulaCursor(cursor: number): void {
    this.excelFormulaCursor.set(cursor);
  }

  onGridFormulaRefPick(pickedRef: string): void {
    const text = this.formulaBarValue();
    if (!text.startsWith('=')) return;
    const span = this.pointPickSpan ?? { start: Math.min(text.length, this.excelFormulaCursor()), end: Math.min(text.length, this.excelFormulaCursor()) };
    const next = text.slice(0, span.start) + pickedRef + text.slice(span.end);
    const nextEnd = span.start + pickedRef.length;
    this.pointPickSpan = { start: span.start, end: nextEnd };
    this.excelFormulaDraftText.set(next);
    this.excelFormulaCursor.set(nextEnd);
    if (this.excelEditing() && this.excelGrid) {
      this.excelGrid.setEditorText(next, nextEnd);
    } else {
      setTimeout(() => {
        const input = this.formulaInputEl();
        if (input) {
          input.focus();
          input.setSelectionRange(nextEnd, nextEnd);
        }
      }, 0);
    }
  }

  onGridFillRange(event: { source: string; target: string }): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    if (!sheet || !excelDoc || this.excelReadOnly()) return;
    const updates = computeAutoFill(sheet, event.source, event.target);
    if (!updates.length) return;
    this.pushExcelHistory();
    for (const u of updates) {
      const cell: ExcelCell = {
        ref: u.ref,
        row: u.row,
        col: u.col,
        formula: u.formula,
        value: u.formula ? evaluateFormulaDetailed(sheet, u.formula, excelDoc, u.ref).value : u.value,
        type: u.type,
        style: u.style,
      };
      sheet.cells.set(u.ref, cell);
      if (u.style) applyCellStyle(excelDoc, sheet, u.ref, u.style);
      sheet.maxRow = Math.max(sheet.maxRow, u.row);
      sheet.maxCol = Math.max(sheet.maxCol, u.col);
      this.updateCellNode(sheet, cell);
    }
    if (!this.excelManualCalc()) {
      recalculateWorkbook(excelDoc);
      for (const updated of sheet.cells.values()) {
        if (!updated.spillParent) this.updateCellNode(sheet, updated);
      }
    }
    this.excelRange.set(event.target);
    this.excelGrid?.setSelection(event.target);
    this.afterExcelChange();
  }

  onGridValidationPick(item: string): void {
    this.commitFormula(item);
  }

  onGridCommit(edit: ExcelGridEdit): void {
    this.selectedCell.set(edit.ref);
    this.excelFormulaDraftText.set(null);
    this.pointPickSpan = null;
    if (!this.excelCellEditable(edit.ref)) return;
    if (edit.fillSelection) {
      this.commitFormula(edit.value, this.selectedExcelRefs());
    } else {
      this.commitFormula(edit.value);
    }
    this.excelGrid?.redraw();
  }

  onGridClear(refs: string[]): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    if (!sheet || !refs.length || this.excelReadOnly()) return;
    if (!refs.every((ref) => this.excelCellEditable(ref))) return;
    this.pushExcelHistory();
    for (const ref of refs) clearCell(sheet, ref, 'contents');
    if (!this.excelManualCalc()) {
      if (excelDoc) recalculateWorkbook(excelDoc);
      else recalculateSheet(sheet);
    }
    this.excelFormulaDraftText.set(null);
    this.afterExcelChange();
  }

  onGridPaste(event: { ref: string; rows: string[][] }): void {
    const sheet = this.currentSheet();
    const excelDoc = this.doc()?.excel;
    const start = parseCellRef(event.ref);
    if (!sheet || !start || !event.rows.length || this.excelReadOnly()) return;
    if (!this.excelCellEditable(event.ref)) return;
    this.pushExcelHistory();
    const src = this.excelClipboardSourceCell;
    const dRowBase = src ? start.row - src.row : 0;
    const dColBase = src ? start.col - src.col : 0;
    for (let rowOffset = 0; rowOffset < event.rows.length; rowOffset++) {
      const values = event.rows[rowOffset];
      for (let colOffset = 0; colOffset < values.length; colOffset++) {
        const ref = `${numberToColumn(start.col + colOffset)}${start.row + rowOffset}`;
        let rawVal = values[colOffset];
        if (src && rawVal.startsWith('=')) {
          rawVal = shiftFormulaRefs(rawVal, dRowBase, dColBase);
        }
        this.writeGridCell(sheet, ref, rawVal, excelDoc);
      }
    }
    if (!this.excelManualCalc()) {
      if (excelDoc) recalculateWorkbook(excelDoc);
      else recalculateSheet(sheet);
      for (const updated of sheet.cells.values()) {
        if (!updated.spillParent) this.updateCellNode(sheet, updated);
      }
    }
    this.excelFormulaDraftText.set(null);
    this.afterExcelChange();
  }

  onGridColumnResize(event: ExcelGridResize): void {
    const sheet = this.currentSheet();
    if (!sheet || !event.col || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.colWidths) sheet.colWidths = new Map();
    sheet.colWidths.set(event.col, Math.max(8, Math.min(1000, Math.round(event.size))));
    this.dirty.set(true);
    this.excelGrid?.redraw();
  }

  onGridRowResize(event: ExcelGridResize): void {
    const sheet = this.currentSheet();
    if (!sheet || !event.row || this.excelReadOnly()) return;
    this.pushExcelHistory();
    if (!sheet.rowHeights) sheet.rowHeights = new Map();
    sheet.rowHeights.set(event.row, Math.max(8, Math.min(1000, Math.round(event.size))));
    this.dirty.set(true);
    this.excelGrid?.redraw();
  }

  onGridContextMenu(event: { ref: string; x: number; y: number }): void {
    const margin = 4;
    const width = 236;
    const x = Math.max(margin, Math.min(window.innerWidth - width - margin, event.x));
    const y = Math.max(margin, event.y);
    this.excelContextMenu.set({ x, y, ref: event.ref });
    // The menu height depends on the actual item list, so clamp with the
    // rendered rect instead of a guessed constant; a fixed 360 px estimate let
    // the last item run past the viewport at the bottom-right corner (BUG-280).
    setTimeout(() => {
      const el = this.hostRef.nativeElement.querySelector<HTMLElement>('.op-excel-ctx');
      const current = this.excelContextMenu();
      if (!el || !current) return;
      const maxHeight = Math.max(0, window.innerHeight - margin * 2);
      if (el.getBoundingClientRect().height > maxHeight) {
        el.style.maxHeight = `${maxHeight}px`;
        el.style.overflowY = 'auto';
      }
      const rect = el.getBoundingClientRect();
      const clampedX = Math.max(margin, Math.min(window.innerWidth - rect.width - margin, event.x));
      const clampedY = Math.max(margin, Math.min(window.innerHeight - rect.height - margin, event.y));
      if (clampedX !== current.x || clampedY !== current.y) {
        this.excelContextMenu.set({ ...current, x: clampedX, y: clampedY });
      }
    }, 0);
  }

  onGridEditState(editing: boolean): void {
    this.excelEditing.set(editing);
    if (!editing) this.excelFormulaDraftText.set(null);
  }

  /** Opens one of the existing Excel popovers at the context-menu position. */
  excelContextOpenPopover(kind: 'excelPasteSpecial' | 'excelInsertMenu' | 'excelDeleteMenu' | 'excelClear'): void {
    const menu = this.excelContextMenu();
    this.excelContextMenu.set(null);
    const x = menu?.x ?? 120;
    const y = menu?.y ?? 72;
    const width = kind === 'excelPasteSpecial' ? 224 : 208;
    this.positionPopover(kind, { left: x, right: x, top: y, bottom: y + 22 }, false, width);
  }

  excelContextCut(): void {
    this.excelContextMenu.set(null);
    this.cutExcelSelection();
  }

  excelContextCopy(): void {
    this.excelContextMenu.set(null);
    this.copyExcelSelection();
  }

  async excelContextPaste(): Promise<void> {
    this.excelContextMenu.set(null);
    await this.pasteExcelSelection();
  }

  excelContextInsertRow(): void {
    this.excelContextMenu.set(null);
    this.insertExcelRow();
  }

  excelContextDeleteRow(): void {
    this.excelContextMenu.set(null);
    this.deleteExcelRow();
  }

  excelContextInsertColumn(): void {
    this.excelContextMenu.set(null);
    this.insertExcelColumn();
  }

  excelContextDeleteColumn(): void {
    this.excelContextMenu.set(null);
    this.deleteExcelColumn();
  }

  excelContextClear(): void {
    this.excelContextMenu.set(null);
    this.clearExcelCell('contents');
  }

  excelContextFormat(): void {
    this.excelContextMenu.set(null);
    this.toggleExcelFormat();
  }

  excelContextComment(): void {
    this.excelContextMenu.set(null);
    this.toggleExcelComments();
  }

  private writeGridCell(sheet: ExcelSheet, ref: string, value: string, excelDoc?: ExcelDocument): void {
    const parsed = parseCellRef(ref);
    if (!parsed) return;
    const isFormula = value.startsWith('=');
    const existing = sheet.cells.get(ref);
    const cell: ExcelCell = existing ?? { ref, row: parsed.row, col: parsed.col, value: '', type: 'empty' };
    delete cell.spillParent;
    if (isFormula) {
      const res = evaluateFormulaDetailed(sheet, value, excelDoc, ref);
      cell.formula = value;
      cell.value = res.value;
      cell.type = res.type;
    } else {
      const p = parseUserCellInput(value);
      cell.formula = undefined;
      cell.value = p.value;
      cell.type = p.type;
      if (p.suggestedFormat && excelDoc && !cell.style?.numberFormat) {
        sheet.cells.set(ref, cell);
        applyCellStyle(excelDoc, sheet, ref, { numberFormat: p.suggestedFormat });
      }
    }
    sheet.cells.set(ref, cell);
    sheet.maxRow = Math.max(sheet.maxRow, parsed.row);
    sheet.maxCol = Math.max(sheet.maxCol, parsed.col);
    this.updateCellNode(sheet, cell);
  }

  selectedCellValue(): string {
    const cell = this.currentSheet()?.cells.get(this.selectedCell());
    if (!cell) return '';
    if (cell.formula) return cell.formula;
    if (cell.type === 'number' && isDateOrTimeFormat(cell.style?.numberFormat)) {
      return cellDisplayValue(cell);
    }
    return cell.value;
  }

  isEditableShape(shape: PptShape): boolean {
    return !shape.kind || shape.kind === 'text';
  }

  shapeStyle(shape: PptShape): Record<string, string> {
    const size = this.ppt();
    const scale = size && size.width ? this.stageWidth / size.width : 1;
    return {
      left: `${Math.round(shape.x * scale)}px`,
      top: `${Math.round(shape.y * scale)}px`,
      width: `${Math.max(24, Math.round(shape.width * scale))}px`,
      height: `${Math.max(20, Math.round(shape.height * scale))}px`,
      'font-size': `${Math.max(10, Math.round((shape.fontSizePt ?? 18) * 1.333 * scale))}px`,
      color: shape.color ?? 'inherit',
      'font-weight': shape.bold ? '700' : '400',
    };
  }

  /** The dark canvas background the document body is painted on. */
  private static readonly WORD_DARK_PAGE_BG = '#292929';

  /** A document colour lifted to AA against the dark page (BUG-250). */
  private wordDarkRunColor(color: string | undefined): string | undefined {
    if (!this.wordDark() || !color) return color;
    return ensureContrast(color, OfficeWebappComponent.WORD_DARK_PAGE_BG, 4.5);
  }

  /** Heading colour binding: the model colour stays, the view maps it in dark mode. */
  wordParagraphColor(paragraph: WordParagraph): string | null {
    if (!paragraph.headingLevel) return null;
    const color = paragraph.runs[0]?.color;
    if (!color) return null;
    return this.wordDark() ? ensureContrast(color, OfficeWebappComponent.WORD_DARK_PAGE_BG, 4.5) : color;
  }

  runStyle(run: { bold?: boolean; italic?: boolean; underline?: boolean; underlineStyle?: string; strike?: boolean; caps?: boolean; smallCaps?: boolean; vertAlign?: 'superscript' | 'subscript'; color?: string; shading?: string; sizePt?: number; font?: string; highlight?: string }): Record<string, string> {
    const highlight: Record<string, string> = {
      yellow: '#fef08a', green: '#bbf7d0', cyan: '#bae6fd', magenta: '#fbcfe8', red: '#fecaca', blue: '#bfdbfe',
    };
    const darkAdjustedColor = !run.highlight && !run.shading && this.wordDark()
      ? this.wordDarkRunColor(run.color)
      : run.color;
    const style: Record<string, string> = {
      'font-weight': run.bold ? '700' : (run.bold === false ? '400' : 'inherit'),
      'font-style': run.italic ? 'italic' : (run.italic === false ? 'normal' : 'inherit'),
      'text-decoration': [run.underline ? 'underline' : '', run.strike ? 'line-through' : ''].filter(Boolean).join(' ') || 'none',
      color: darkAdjustedColor ?? 'inherit',
      'font-size': run.sizePt ? `${Math.round(run.sizePt * 1.333)}px` : run.vertAlign ? '0.65em' : 'inherit',
      'font-family': run.font ? `'${run.font}', sans-serif` : 'inherit',
      'text-transform': run.caps ? 'uppercase' : 'none',
      'font-variant': run.smallCaps ? 'small-caps' : 'normal',
      'vertical-align': run.vertAlign === 'superscript' ? 'super' : run.vertAlign === 'subscript' ? 'sub' : 'baseline',
      background: run.highlight ? highlight[run.highlight] ?? run.highlight : (run.shading ?? 'transparent'),
    };
    if (run.underline && run.underlineStyle && run.underlineStyle !== 'single') {
      style['text-decoration-style'] = run.underlineStyle;
    }
    return style;
  }

  paragraphClass(block: WordBlock): string {
    if (block.kind !== 'paragraph') return '';
    const level = block.paragraph.headingLevel;
    return level ? `op-word-heading op-word-h${level}` : '';
  }

  segmentsFor(index: number): MarkupSegment[] {
    this.revisionTick();
    const block = this.word()?.blocks[index];
    return block?.kind === 'paragraph' ? paragraphSegments(block.paragraph, this.markupMode()) : [];
  }

  hasRevision(index: number): boolean {
    this.revisionTick();
    const block = this.word()?.blocks[index];
    return block?.kind === 'paragraph' ? paragraphHasRevision(block.paragraph) : false;
  }

  markupClass(index: number): string {
    return this.markupMode() === 'simple' && this.hasRevision(index) ? 'op-markup-bar' : '';
  }

  segmentClass(kind: MarkupSegment['kind']): string {
    return revisionStyle(kind);
  }

  markupHtml(index: number, charStart?: number, charEnd?: number): SafeHtml {
    const segments = this.segmentsFor(index);
    let pos = 0;
    const html = segments
      .map((segment) => {
        const segStart = pos;
        const segEnd = pos + segment.text.length;
        pos = segEnd;
        if (charStart !== undefined && charEnd !== undefined) {
          const from = Math.max(segStart, charStart);
          const to = Math.min(segEnd, charEnd);
          if (to <= from) return '';
          return `<span class="${revisionStyle(segment.kind)}">${this.escapeHtml(segment.text.slice(from - segStart, to - segStart))}</span>`;
        }
        return `<span class="${revisionStyle(segment.kind)}">${this.escapeHtml(segment.text)}</span>`;
      })
      .join('');
    const block = this.word()?.blocks[index];
    const showMedia = charStart === undefined || charStart === 0;
    const images = showMedia && block?.kind === 'paragraph'
      ? block.paragraph.runs
        .filter((run) => run.imagePath)
        .map((run) => {
          const url = this.wordImageUrl(run.imagePath);
          return url
            ? `<img class="op-word-image" src="${this.escapeHtml(url)}" alt="${this.escapeHtml(run.alt ?? '')}" contenteditable="false">`
            : '';
        })
        .join('')
      : '';
    const videos = showMedia && block?.kind === 'paragraph'
      ? block.paragraph.runs
        .filter((run) => run.videoUrl)
        .map((run) => {
          const safeUrl = sanitizeLinkUrl(run.videoUrl);
          return safeUrl
            ? `<a class="op-word-video" href="${this.escapeHtml(safeUrl)}" target="_blank" rel="noopener noreferrer">[video]</a>`
            : '';
        })
        .join('')
      : '';
    return this.sanitizer.bypassSecurityTrustHtml(html + images + videos);
  }

  markupVisibleText(index: number): string {
    return this.segmentsFor(index).map((segment) => segment.text).join('');
  }

  setMarkupMode(mode: MarkupMode): void {
    this.markupMode.set(mode);
  }

  trackBlock(index: number, block: WordBlock): string {
    return block.kind === 'paragraph' ? `p-${index}-${block.paragraph.style ?? ''}` : `t-${index}`;
  }

  private patchParagraphText(node: XmlNode, text: string): void {
    const texts: XmlNode[] = [];
    const walk = (n: XmlNode): void => {
      if (n.name === 'w:txbxContent' || n.name === 'w:drawing' || n.name === 'w:pict') return;
      if (n.name === 'w:t') { texts.push(n); return; }
      for (const ch of n.children) walk(ch);
    };
    walk(node);
    if (texts.length > 0) {
      texts[0].text = text;
      texts[0].attrs['xml:space'] = 'preserve';
      for (let index = 1; index < texts.length; index++) texts[index].text = '';
      return;
    }
    node.children.push({
      name: 'w:r',
      attrs: {},
      text: '',
      children: [{ name: 'w:t', attrs: { 'xml:space': 'preserve' }, text, children: [] }],
    });
  }

  erpDocTypeKey(docType: string | null | undefined): string {
    const norm = String(docType ?? '').trim().toLowerCase();
    if (norm === 'word' || norm === 'excel' || norm === 'ppt' || norm === 'pdf') return `office.app.${norm}`;
    return 'office.app.word';
  }

  erpPermissionKey(permission: string | null | undefined): string {
    const norm = String(permission ?? '').trim().toUpperCase();
    if (norm === 'READ') return 'office.share.permission.read';
    if (norm === 'WRITE') return 'office.share.permission.write';
    return 'office.share.permission.admin';
  }

  erpSubjectTypeKey(subjectType: string | null | undefined): string {
    const norm = String(subjectType ?? '').trim().toUpperCase();
    if (norm === 'ROLE') return 'office.share.subjectType.role';
    if (norm === 'TENANT') return 'office.share.subjectType.tenant';
    return 'office.share.subjectType.user';
  }

  private recomputeWordCount(): void {
    const doc = this.doc();
    if (!doc?.word) return;
    const countWords = (text: string): number => {
      const trimmed = text.trim();
      return trimmed ? trimmed.split(/\s+/).length : 0;
    };
    const countParagraph = (p: WordParagraph): number => countWords(paragraphPlainText(p));
    const countRowsAndNested = (rows: WordParagraph[][][], nested?: WordNestedTable[]): number => {
      let sum = 0;
      for (const row of rows) for (const cell of row) for (const p of cell) sum += countParagraph(p);
      for (const item of nested ?? []) sum += countRowsAndNested(item.rows, item.nested);
      return sum;
    };
    doc.word.wordCount = doc.word.blocks.reduce((sum, block) => {
      if (block.kind === 'paragraph') return sum + countParagraph(block.paragraph);
      return sum + countRowsAndNested(block.rows, block.nested);
    }, 0);
    this.wordStatsTick.update((value) => value + 1);
  }

  private updateCellNode(sheet: ExcelSheet, cell: ExcelCell): void {
    if (!sheet.xmlRoot) return;
    const sheetData = findChild(sheet.xmlRoot, 'sheetData');
    if (!sheetData) return;
    let rowNode = sheetData.children.find((child) => child.name === 'row' && child.attrs['r'] === String(cell.row));
    if (!rowNode) {
      rowNode = { name: 'row', attrs: { r: String(cell.row) }, text: '', children: [] };
      sheetData.children.push(rowNode);
    }
    let cellNode = rowNode.children.find((child) => child.name === 'c' && child.attrs['r'] === cell.ref);
    if (!cellNode) {
      cellNode = { name: 'c', attrs: { r: cell.ref }, text: '', children: [] };
      rowNode.children.push(cellNode);
    }
    cellNode.children = cellNode.children.filter((child) => !['f', 'v', 'is'].includes(child.name));
    if (cell.formula) {
      cellNode.children.push({ name: 'f', attrs: {}, text: cell.formula.slice(1), children: [] });
    }
    if (cell.type === 'boolean') {
      cellNode.attrs['t'] = 'b';
      cellNode.children.push({ name: 'v', attrs: {}, text: cell.value.toUpperCase() === 'TRUE' ? '1' : '0', children: [] });
    } else if (cell.type === 'error') {
      cellNode.attrs['t'] = 'e';
      cellNode.children.push({ name: 'v', attrs: {}, text: cell.value || '#VALUE!', children: [] });
    } else if (cell.type === 'string') {
      cellNode.attrs['t'] = 'str';
      if (cell.value !== '') cellNode.children.push({ name: 'v', attrs: {}, text: cell.value, children: [] });
    } else {
      delete cellNode.attrs['t'];
      if (cell.value !== '') cellNode.children.push({ name: 'v', attrs: {}, text: cell.value, children: [] });
    }
    cell.xmlNode = cellNode;
  }

  private applyDocument(doc: OfficeDocument, buffer: ArrayBuffer): void {
    this.revokePdf();
    this.revokeMedia();
    this.wordStoredBreaksValid = true;
    this.erpDocId.set(null);
    this.erpVersion.set(0);
    this.doc.set(doc);
    this.buffers.set(buffer);
    this.dirty.set(false);
    this.warningsDismissed.set(false);
    if (doc.word) doc.word.comments = doc.word.comments ?? [];
    this.hyphenationMode.set(doc.word?.autoHyphenation ? 'automatic' : 'none');
    this.comments.set(doc.word?.comments ?? []);
    const firstPara = doc.word?.blocks.findIndex((block) => block.kind === 'paragraph') ?? -1;
    this.selectedParagraph.set(firstPara >= 0 ? firstPara : null);
    this.revisions.set(doc.word ? listRevisions(doc.word) : []);
    this.markupMode.set('all');
    this.revisionTick.update((value) => value + 1);
    this.wordRenderKey.update((value) => value + 1);
    this.tracking.set(false);
    this.commentsOpen.set(false);
    this.revisionsOpen.set(false);
    this.headerFooterOpen.set(false);
    this.headerFooterEdit.set(null);
    this.notesPanelOpen.set(false);
    this.citationsOpen.set(false);
    this.tocOpen.set(false);
    this.layoutOpen.set(false);
    this.accessOpen.set(false);
    this.altDrafts.set({});
    this.findOpen.set(false);
    this.findQuery.set('');
    this.findReplacement.set('');
    this.findIndex.set(0);
    this.insertTableOpen.set(false);
    this.formatOpen.set(false);
    this.wordSelection.set(null);
    this.wordPainter.set(null);
    this.wordClipboardStatus.set(null);
    this.wordUndoStack = [];
    this.wordRedoStack = [];
    this.wordHistoryTick.update((value) => value + 1);
    this.pdfSearchOpen.set(false);
    this.pdfSearchQuery.set('');
    this.pdfSearchHits.set([]);
    this.pdfSearchIndex.set(0);
    this.wordNotes.set(doc.word?.notes ?? null);
    this.sources.set([...(doc.word?.sources ?? [])]);
    this.bookmarks.set(doc.word ? parseBookmarks(doc.word) : []);
    this.tocList.set(doc.word ? tocEntries(doc.word) : []);
    this.equations.set(doc.word?.equations ?? []);
    this.inkStrokes.set([...(doc.word?.inkStrokes ?? [])]);
    this.inkOpen.set(false);
    this.equationOpen.set(false);
    this.smartArtOpen.set(false);
    this.smartArtShape.set(null);
    this.smartArtDraft.set([]);
    this.excelTraceArrows.set([]);
    this.excelClipboardRange.set(null);
    this.pointPickSpan = null;
    if (doc.word) this.loadHeaderFooter();
    this.resetView();
    if (doc.app === 'pdf') {
      const bytes = new Uint8Array(buffer);
      this.disposePdfEngine();
      this.pdfRuns.set([]);
      this.pdfRenderError.set(null);
      this.pdfThumbImages.set({});
      this.pdfThumbQueue = [];
      this.pdfThumbPending.clear();
      this.pdfThumbBusy = false;
      this.pdfPage.set(1);
      this.pdfRotation.set(0);
      this.pdfFullscreen.set(false);
      this.annotationTool.set('select');
      this.pendingNote.set(null);
      this.noteDraft.set('');
      this.annotationKey = annotationsStorageKey(doc.fileName, bytes.length);
      const embedded = parseEmbeddedAnnotations(bytes);
      const local = parseAnnotations(localStorage.getItem(this.annotationKey));
      this.annotations.set(embedded.length ? embedded : local);
      this.dirty.set(false);
      this.pdfTextPages.set([]);
      this.pdfHasTextLayer.set(true);
      this.pdfIndexStarted = false;
      this.pdfIndexing.set(false);
      this.pdfIndexProgress.set(null);
      this.pdfSearchOpen.set(false);
      this.pdfSearchQuery.set('');
      this.pdfSearchHits.set([]);
      this.pdfSearchIndex.set(0);
      // Parsing and page rendering run in the worker when available. Text
      // search is indexed lazily on first Ctrl+F so large PDFs open without a
      // multi-second extraction pass.
      this.openPdfForDocument(buffer);
    }
    if (doc.app === 'excel') {
      this.excelAnalysis.set(doc.excel?.analysis ?? { pivots: [], charts: [], tables: [], slicers: [], objects: [], sparklines: [] });
      this.excelUndoStack = [];
      this.excelRedoStack = [];
      this.excelHistoryTick.update((v) => v + 1);
      const urlRibbon = new URLSearchParams(location.search).get('ribbon');
      if (!urlRibbon && !this.userPinnedRibbonMode) {
        this.ribbonMode.set('classic');
        this.ribbonPreAutoMode = 'classic';
      }
      setTimeout(() => this.drawGrid(), 0);
    }
    if (doc.app === 'word') {
      this.refreshAccessibility();
      this.scheduleWordMeasure();
    }
    this.confirmDeleteOpen.set(false);
    this.erpRowMenu.set(null);
    this.recentRowMenu.set(null);
    this.shareRowMenu.set(null);
    if (!this.erpDocId()) this.recordRecentFile(doc, buffer.byteLength);
    if (this.pendingDeepLinkParams) {
      const params = this.pendingDeepLinkParams;
      this.pendingDeepLinkParams = null;
      this.applyUrlState(params);
    }
  }

  readonly buffers = signal<ArrayBuffer | null>(null);

  private pdfSource(): ArrayBuffer | null {
    return this.buffers();
  }

  private resetView(): void {
    this.resetWordHeights();
    this.closeRightWordPanels();
    this.scrolledWordPage.set(null);
    this.wordScrollLeft.set(0);
    this.wordCaretOffset.set(null);
    this.wordSelection.set(null);
    this.wordMultiSelection.set(null);
    this.rulerLeftPx.set(null);
    this.ribbonOverlayOpen.set(false);
    this.wordTypingUndoPushed = false;
    this.selectedSheet.set(0);
    this.selectedSlide.set(0);
    this.selectedCell.set('A1');
    this.excelRange.set('A1');
    this.excelFormulaDraftText.set(null);
    this.renamingSheetIndex.set(null);
    this.sheetTabMenu.set(null);
    this.excelFormatPainter.set(null);
    this.excelClipboardCut.set(null);
    this.excelCommentsOpen.set(false);
    this.excelStatsOpen.set(false);
    this.excelFormatOpen.set(false);
    this.excelDataOpen.set(false);
    this.activeTab.set('home');
    this.infoOpen.set(false);
    this.fileMenuOpen.set(false);
    this.fileSubmenu.set(null);
    this.activePopover.set(null);
    this.caretMenu.set(null);
    this.commentComposeOpen.set(false);
    this.chartOpen.set(false);
    this.pivotOpen.set(false);
    this.cellError.set(null);
    this.pptNotesOpen.set(false);
    this.pptCommentsOpen.set(false);
    this.pptSetupOpen.set(false);
    this.pptNotesDraft.set('');
    this.pptCommentDraft.set('');
    this.navPaneOpen.set(false);
    this.linkOpen.set(false);
    this.symbolOpen.set(false);
    this.videoOpen.set(false);
    this.spellOpen.set(false);
    this.headerFooterOpen.set(false);
    this.notesPanelOpen.set(false);
    this.citationsOpen.set(false);
    this.tocOpen.set(false);
    this.layoutOpen.set(false);
    this.accessOpen.set(false);
    this.equationOpen.set(false);
    this.inkOpen.set(false);
    this.excelAnalysis.set({ pivots: [], charts: [], tables: [], slicers: [], objects: [], sparklines: [] });
    this.cfOpen.set(false);
    this.dvOpen.set(false);
    this.tableOpen.set(false);
    if (this.app() !== 'pdf') {
      this.pdfUrl.set(null);
      this.pdfBaseUrl = null;
    }
  }

  private revokePdf(): void {
    if (this.pdfObjectUrl) {
      URL.revokeObjectURL(this.pdfObjectUrl);
      this.pdfObjectUrl = null;
    }
    this.pdfThumbCache.clear();
    this.pdfPageUrl.set(null);
    this.pdfBaseUrl = null;
    this.disposePdfEngine();
    this.pdfRuns.set([]);
    this.pdfRenderError.set(null);
    this.pdfIndexStarted = false;
    this.pdfIndexing.set(false);
    this.pdfIndexProgress.set(null);
    this.pdfThumbImages.set({});
    this.pdfThumbQueue = [];
    this.pdfThumbPending.clear();
    this.pdfThumbBusy = false;
  }

  private describeError(error: unknown): string {
    if (error && typeof error === 'object') {
      const httpErr = error as { error?: { code?: unknown }; code?: unknown };
      if (httpErr.error && typeof httpErr.error === 'object' && typeof httpErr.error.code === 'string' && httpErr.error.code) {
        return httpErr.error.code;
      }
      if (typeof httpErr.code === 'string' && httpErr.code) {
        return httpErr.code;
      }
    }
    return error instanceof Error ? error.message : 'OFFICE_OPEN_FAILED';
  }

  drawGrid(): void {
    this.excelGrid?.redraw();
  }
}

function extensionOf(fileName: string): string {
  const parts = fileName.split('.');
  return parts.length > 1 ? parts.pop()!.toLowerCase() : 'bin';
}

/** One numbering level rendered the way Word shows it ("A", "IV", "3.1", …). */
function formatNumberingLabel(
  level: { format: string; text: string },
  counts: number[],
  levels?: ReadonlyMap<number, { format: string; text: string }>,
): string {
  const one = (value: number, format: string): string => {
    if (format === 'upperLetter' || format === 'lowerLetter') {
      let remainder = Math.max(1, value);
      let label = '';
      while (remainder > 0) {
        const digit = (remainder - 1) % 26;
        label = String.fromCharCode(97 + digit) + label;
        remainder = Math.floor((remainder - 1) / 26);
      }
      return format === 'upperLetter' ? label.toUpperCase() : label;
    }
    if (format === 'upperRoman' || format === 'lowerRoman') {
      const table: Array<[number, string]> = [[1000, 'M'], [900, 'CM'], [500, 'D'], [400, 'CD'],
      [100, 'C'], [90, 'XC'], [50, 'L'], [40, 'XL'], [10, 'X'], [9, 'IX'], [5, 'V'], [4, 'IV'], [1, 'I']];
      let remainder = Math.max(1, value);
      let label = '';
      for (const [amount, symbol] of table) {
        while (remainder >= amount) { label += symbol; remainder -= amount; }
      }
      return format === 'lowerRoman' ? label.toLowerCase() : label;
    }
    if (format === 'bullet' || format === 'none') return '';
    return String(value);
  };
  if (level.format === 'bullet') return (level.text || '•').trim();
  const text = level.text || `%${counts.length}`;
  const label = text.replace(/%(\d)/g, (_match, index: string) => {
    const position = Number(index) - 1;
    return one(counts[position] ?? 1, levels?.get(position)?.format ?? level.format);
  });
  return label.trim();
}

function escapeHtml(value: string): string {
  return escapeHtmlAttr(value);
}

function readAuthorName(): string {
  if (typeof localStorage !== 'undefined') {
    const stored = localStorage.getItem('openerp_user_name') ?? localStorage.getItem('openerp_full_name');
    if (stored && stored.trim()) return stored.trim();
  }
  return 'ERP User';
}

function initialsOf(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (!parts.length) return 'EU';
  const letters = parts.length === 1 ? parts[0].slice(0, 2) : `${parts[0][0]}${parts[parts.length - 1][0]}`;
  return letters.toUpperCase();
}

function docTypeOf(fileName: string): string {
  const ext = extensionOf(fileName);
  if (ext === 'docx' || ext === 'dotx' || ext === 'doc' || ext === 'rtf' || ext === 'odt' || ext === 'xml') return 'WORD';
  if (ext === 'xlsx' || ext === 'xls') return 'EXCEL';
  if (ext === 'pptx') return 'POWERPOINT';
  if (ext === 'csv') return 'CSV';
  if (ext === 'pdf') return 'PDF';
  return 'WORD';
}

function mimeOf(fileName: string): string {
  const ext = extensionOf(fileName);
  if (ext === 'docx') return 'application/vnd.openxmlformats-officedocument.wordprocessingml.document';
  if (ext === 'dotx') return 'application/vnd.openxmlformats-officedocument.wordprocessingml.template';
  if (ext === 'doc') return 'application/msword';
  if (ext === 'rtf') return 'application/rtf';
  if (ext === 'odt') return 'application/vnd.oasis.opendocument.text';
  if (ext === 'xml') return 'application/xml';
  if (ext === 'xlsx') return 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet';
  if (ext === 'xls') return 'application/vnd.ms-excel';
  if (ext === 'pptx') return 'application/vnd.openxmlformats-officedocument.presentationml.presentation';
  if (ext === 'csv') return 'text/csv';
  if (ext === 'pdf') return 'application/pdf';
  return 'application/octet-stream';
}
