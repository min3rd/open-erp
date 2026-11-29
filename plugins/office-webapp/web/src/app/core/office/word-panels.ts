/**
 * Metadata for the docked right-side panels of the Word shell.
 *
 * One registry drives three things that used to drift apart:
 *  - which panels reserve canvas width (and how much),
 *  - which panels are mutually exclusive (closeRightWordPanels),
 *  - which panels are addressable through `?drawer=<id>`.
 */
export interface WordPanelSpec {
  /** Stable id, also used as the `?drawer=` value. */
  readonly id: string;
  /** Reserved canvas width in CSS px at >= 1180 px viewport width. */
  readonly width: number;
  /** Right inset of a floating rail that is not docked flush to the shell edge. */
  readonly inset?: number;
  /** Whether the panel participates in the `?drawer=` URL state. */
  readonly url: boolean;
}

/** Default docked width of a Word task pane. */
export const WORD_PANEL_WIDTH = 344;

export const WORD_RIGHT_PANELS: readonly WordPanelSpec[] = [
  { id: 'info', width: 320, url: true },
  { id: 'comments', width: 320, inset: 12, url: true },
  { id: 'revisions', width: WORD_PANEL_WIDTH, url: true },
  { id: 'find', width: WORD_PANEL_WIDTH, url: true },
  { id: 'insertTable', width: WORD_PANEL_WIDTH, url: false },
  { id: 'format', width: WORD_PANEL_WIDTH, url: true },
  { id: 'layout', width: WORD_PANEL_WIDTH, url: true },
  { id: 'tableProps', width: WORD_PANEL_WIDTH, url: true },
  { id: 'pageSetup', width: WORD_PANEL_WIDTH, url: true },
  { id: 'headerFooter', width: WORD_PANEL_WIDTH, url: true },
  { id: 'notes', width: WORD_PANEL_WIDTH, url: true },
  { id: 'citations', width: WORD_PANEL_WIDTH, url: true },
  { id: 'toc', width: WORD_PANEL_WIDTH, url: true },
  { id: 'mailMerge', width: WORD_PANEL_WIDTH, url: true },
  { id: 'access', width: WORD_PANEL_WIDTH, url: true },
  { id: 'link', width: WORD_PANEL_WIDTH, url: true },
  { id: 'symbol', width: WORD_PANEL_WIDTH, url: true },
  { id: 'video', width: WORD_PANEL_WIDTH, url: true },
  { id: 'spell', width: WORD_PANEL_WIDTH, url: true },
  { id: 'clipboardPane', width: WORD_PANEL_WIDTH, url: true },
  { id: 'stylesPane', width: WORD_PANEL_WIDTH, url: true },
  { id: 'cover', width: WORD_PANEL_WIDTH, url: true },
  { id: 'textBox', width: WORD_PANEL_WIDTH, url: true },
  { id: 'watermark', width: WORD_PANEL_WIDTH, url: true },
  { id: 'caption', width: WORD_PANEL_WIDTH, url: true },
  { id: 'shapes', width: WORD_PANEL_WIDTH, url: true },
  { id: 'icons', width: WORD_PANEL_WIDTH, url: true },
  { id: 'wordChart', width: WORD_PANEL_WIDTH, url: true },
  { id: 'themes', width: WORD_PANEL_WIDTH, url: true },
  { id: 'styleSets', width: WORD_PANEL_WIDTH, url: true },
  { id: 'thesaurus', width: WORD_PANEL_WIDTH, url: true },
  { id: 'index', width: WORD_PANEL_WIDTH, url: true },
  { id: 'arrange', width: WORD_PANEL_WIDTH, url: false },
  { id: 'altText', width: WORD_PANEL_WIDTH, url: true },
  { id: 'objectSize', width: WORD_PANEL_WIDTH, url: true },
  { id: 'shapeFill', width: WORD_PANEL_WIDTH, url: true },
  { id: 'shapeOutline', width: WORD_PANEL_WIDTH, url: true },
  { id: 'formatPicture', width: 321, url: false },
  { id: 'settings', width: 321, url: true },
  { id: 'versionHistory', width: 360, url: true },
  { id: 'wordSmartArt', width: WORD_PANEL_WIDTH, url: true },
  { id: 'paragraphOptions', width: WORD_PANEL_WIDTH, url: true },
  { id: 'emoji', width: WORD_PANEL_WIDTH, url: true },
  { id: 'help', width: WORD_PANEL_WIDTH, url: true },
  { id: 'wordCount', width: WORD_PANEL_WIDTH, url: true },
  { id: 'splitCells', width: WORD_PANEL_WIDTH, url: false },
  { id: 'erp', width: 560, url: true },
  { id: 'share', width: 560, url: true },
  { id: 'equation', width: WORD_PANEL_WIDTH, url: true },
  { id: 'ink', width: WORD_PANEL_WIDTH, url: true },
] as const;

/** Panel ids in declaration order (used by the shell for close/URL loops). */
export const WORD_PANEL_IDS: readonly string[] = WORD_RIGHT_PANELS.map((panel) => panel.id);

/** Reserved canvas width for a panel id, falling back to the default pane width. */
export function wordPanelWidth(id: string | null): number {
  if (!id) return WORD_PANEL_WIDTH;
  return WORD_RIGHT_PANELS.find((panel) => panel.id === id)?.width ?? WORD_PANEL_WIDTH;
}

/** Width the canvas must reserve for a panel, including a floating rail's right inset. */
export function wordPanelReserve(id: string | null): number {
  if (!id) return WORD_PANEL_WIDTH;
  const panel = WORD_RIGHT_PANELS.find((entry) => entry.id === id);
  return panel ? panel.width + (panel.inset ?? 0) : WORD_PANEL_WIDTH;
}
