import { existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

/**
 * Vendors the ribbon/shell glyphs the Office WebApp draws from the Fluent UI
 * System Icons package (MIT, microsoft/fluentui-system-icons) as inline SVG
 * data on their native pixel grid. Run after changing the map:
 *
 *   npm run icons:word
 *
 * Why: the previous ribbon artwork came from Word's 2048 (and, for a few
 * commands, pixel-traced 13x14) viewBoxes, which turns into grey mush at the
 * 16 px ribbon box. Fluent's 16 px grid keeps strokes on whole pixels.
 */
const ICONS_DIR = join('src', 'frontend', 'web', 'node_modules', '@fluentui', 'svg-icons', 'icons');
const OUT_FILE = join('plugins', 'office-webapp', 'web', 'src', 'app', 'core', 'office', 'word-ribbon-icons.ts');
const SOURCES = [
  join('plugins', 'office-webapp', 'web', 'src', 'app', 'office-webapp.component.html'),
  join('plugins', 'office-webapp', 'web', 'src', 'app', 'office-webapp.component.ts'),
];

/** Ribbon command id -> Fluent icon base name (Word's own ribbon semantics). */
const RIBBON_ICONS = {
  undo: 'arrow_undo',
  redo: 'arrow_redo',
  paste: 'clipboard_paste',
  cut: 'cut',
  copy: 'copy',
  painter: 'paint_brush',
  fontName: 'text_font',
  fontSize: 'text_font_size',
  growFont: 'font_increase',
  shrinkFont: 'font_decrease',
  bold: 'text_bold',
  italic: 'text_italic',
  underline: 'text_underline',
  strike: 'text_strikethrough',
  subscript: 'text_subscript',
  superscript: 'text_superscript',
  changeCase: 'text_change_case',
  clearFormat: 'text_clear_formatting',
  highlight: 'highlight',
  fontColor: 'text_color',
  bullets: 'text_bullet_list_ltr',
  numbering: 'text_number_list_ltr',
  checklist: 'task_list_square_ltr',
  indentDec: 'text_indent_decrease_ltr',
  indentInc: 'text_indent_increase_ltr',
  alignMenu: 'text_align_left',
  alignLeft: 'text_align_left',
  alignCenter: 'text_align_center',
  alignRight: 'text_align_right',
  alignJustify: 'text_align_justify',
  spacingMenu: 'text_line_spacing',
  bordersMenu: 'border_all',
  paragraphBorders: 'border_outside',
  shading: 'paint_bucket',
  table: 'table',
  tableColor: 'color_fill',
  cellShading: 'paint_bucket',
  pictureBorder: 'image_border',
  pictureCrop: 'crop',
  marginsMenu: 'document_margins',
  orientationMenu: 'rectangle_landscape',
  pageSizeMenu: 'arrow_autofit_width',
  columnsMenu: 'layout_column_three',
  breaksMenu: 'document_page_break',
  multilevelList: 'text_bullet_list_tree',
  specialIndent: 'arrow_paragraph',
  sortParagraphs: 'arrow_sort',
  showMarks: 'text_paragraph',
  switchBackground: 'color_background',
  moreHome: 'more_horizontal',
  find: 'search',
  replace: 'arrow_swap',
  selectAll: 'select_all_on',
  spelling: 'text_grammar_wand',
  accessibility: 'accessibility',
  readMode: 'book_open',
  webLayout: 'globe',
  separatePages: 'document_one_page_multiple',
  markup: 'comment_multiple',
  filterComments: 'filter',
  newComment: 'comment_add',
  stylePicker: 'text_edit_style',
  styleOptions: 'table_settings',
  paragraphOptions: 'settings',
  textDirectionLtr: 'text_direction_horizontal_left',
  textDirectionRtl: 'text_direction_horizontal_right',
  pageBreak: 'split_vertical',
  picture: 'image',
  drawing: 'pen',
  video: 'video',
  link: 'link',
  insertTocInsert: 'document_bullet_list',
  insertToc: 'document_bullet_list',
  bookmark: 'bookmark',
  pageNumber: 'number_symbol',
  equation: 'math_formula',
  symbol: 'symbols',
  emoji: 'emoji',
  insertFootnote: 'text_footnote',
  insertEndnote: 'text_footnote',
  viewFootnotes: 'book_open',
  viewEndnotes: 'book_open',
  insertCitation: 'text_quote',
  wordCount: 'text_description',
  markAllRead: 'comment_checkmark',
  reviewCommentNew: 'comment_add',
  reviewCommentDelete: 'comment_off',
  reviewCommentPrev: 'comment_arrow_left',
  reviewCommentNext: 'comment_arrow_right',
  showComments: 'comment_multiple',
  trackChanges: 'document_edit',
  acceptAll: 'checkmark',
  rejectAll: 'dismiss',
  layoutPageBorders: 'border_outside',
};

const SIZES = [16, 20, 24];
const files = new Set(readdirSync(ICONS_DIR));

/** Shell ids whose Word/MDL2 name differs from Fluent's. */
const UI_ALIASES = { find: 'search', refresh: 'arrow_clockwise' };

const readIcon = (name) => {
  for (const size of SIZES) {
    const file = `${name}_${size}_regular.svg`;
    if (!files.has(file)) continue;
    const svg = readFileSync(join(ICONS_DIR, file), 'utf8');
    const box = /viewBox="([^"]+)"/.exec(svg)?.[1] ?? `0 0 ${size} ${size}`;
    const body = svg.slice(svg.indexOf('>', svg.indexOf('<svg')) + 1, svg.lastIndexOf('</svg>'))
      .replace(/\sfill="(?!none)[^"]*"/g, '')
      .replace(/\sstroke="[^"]*"/g, '')
      .replace(/\s+/g, ' ')
      .trim();
    return { box, body, size };
  }
  return null;
};

const missing = [];
const ribbon = {};
for (const [id, name] of Object.entries(RIBBON_ICONS)) {
  const icon = readIcon(name);
  if (!icon) {
    missing.push(`${id} -> ${name}`);
    continue;
  }
  ribbon[id] = icon;
}

// Shell glyphs: same names as the Fluent 20 px artwork already in word-office-icons,
// re-read on the 16 px grid the UI actually renders them at.
const uiNames = new Set();
for (const source of SOURCES) {
  for (const match of readFileSync(source, 'utf8').matchAll(/uiIcon\('([A-Za-z0-9_]+)'\)/g)) {
    uiNames.add(match[1]);
  }
}
const ui = {};
for (const name of [...uiNames].sort()) {
  const icon = readIcon(UI_ALIASES[name] ?? name);
  if (icon) ui[name] = icon;
}

if (missing.length) {
  console.error('Unknown Fluent icon names:', missing.join(', '));
  process.exit(1);
}

const serialize = (record) => Object.entries(record)
  .map(([id, icon]) => `  ${JSON.stringify(id)}: { box: ${JSON.stringify(icon.box)}, body: ${JSON.stringify(icon.body)} },`)
  .join('\n');

const file = `/**
 * GENERATED FILE — do not edit by hand. Run \`npm run icons:word\`.
 *
 * Fluent UI System Icons (MIT, microsoft/fluentui-system-icons) vendored as data
 * on their native pixel grid (16 px first, 20/24 where Fluent ships no 16 px
 * variant). Monochrome paths inherit \`currentColor\`, so the ribbon keeps one
 * contrast level in light and dark mode.
 */
export interface WordRibbonIcon {
  box: string;
  body: string;
}

export const WORD_RIBBON_ICONS: Readonly<Record<string, WordRibbonIcon>> = {
${serialize(ribbon)}
};

export const WORD_UI_ICONS: Readonly<Record<string, WordRibbonIcon>> = {
${serialize(ui)}
};
`;

writeFileSync(OUT_FILE, file, 'utf8');
const offGrid = Object.entries(ribbon).filter(([, icon]) => icon.size !== 16).map(([id]) => id);
console.log(`wrote ${Object.keys(ribbon).length} ribbon icons + ${Object.keys(ui).length} shell icons to ${OUT_FILE}`);
if (offGrid.length) console.log(`no 16 px variant (20/24 px grid used): ${offGrid.join(', ')}`);
