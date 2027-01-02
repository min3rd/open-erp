import { ChangeDetectionStrategy, Component, EventEmitter, Input, Output, signal } from '@angular/core';
import {
  PPT_LAYOUT_TEMPLATES,
  type PptLayoutTemplate,
} from '../../core/office/ppt-edit';
import {
  PPT_BUILTIN_ICONS,
  PPT_BUILTIN_THEMES,
  PPT_THEME_VARIANTS,
  checkPptAccessibility,
  checkPptSpelling,
  findInPpt,
  type PptAccessibilityIssue,
  type PptFindMatch,
  type PptSpellIssue,
} from '../../core/office/ppt-objects';
import type {
  PptAnimation,
  PptAnimationDirection,
  PptAnimationEffect,
  PptAnimationTrigger,
  PptTransitionType,
} from '../../core/office/ppt-effects';
import type { PptAlignMode } from '../../core/office/ppt-geometry';
import type {
  PptDocument,
  PptHeaderFooter,
  PptLayoutId,
  PptShape,
  PptShapeType,
  PptSmartArtLayout,
} from '../../core/office/types';

export type PptPanelId =
  | 'none' | 'layouts' | 'insert' | 'design' | 'effects'
  | 'selection' | 'find' | 'comments' | 'review' | 'customShow' | 'headerFooter' | 'cameo';

export interface PptInsertEvent {
  kind: 'shape' | 'icon' | 'table' | 'smartart' | 'chart' | 'picture' | 'video' | 'audio' | 'link';
  shapeType?: PptShapeType;
  iconId?: string;
  color?: string;
  rows?: number;
  cols?: number;
  smartArtLayout?: PptSmartArtLayout;
  smartArtItems?: string[];
  chartType?: 'column' | 'bar' | 'line' | 'pie';
  chartTitle?: string;
  file?: File;
  link?: string;
}

@Component({
  selector: 'op-ppt-panels',
  standalone: true,
  templateUrl: './ppt-panels.component.html',
  styleUrl: './ppt-panels.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PptPanelsComponent {
  @Input({ required: true }) ppt!: PptDocument;
  @Input() tick = 0;
  @Input() panel: PptPanelId = 'none';
  @Input() selectedSlide = 0;
  @Input() selectedShapeIds: string[] = [];
  @Input() readOnly = false;
  @Input() tr: (key: string) => string = (k) => k;

  @Output() panelClose = new EventEmitter<void>();
  @Output() layoutApply = new EventEmitter<{ layoutId: PptLayoutId; addNew: boolean }>();
  @Output() insertObject = new EventEmitter<PptInsertEvent>();
  @Output() themeApply = new EventEmitter<{ themeId: string; variantId: string }>();
  @Output() bgSolidApply = new EventEmitter<{ color: string; all: boolean }>();
  @Output() bgGradientApply = new EventEmitter<{ start: string; end: string }>();
  @Output() headerFooterApply = new EventEmitter<{ opts: PptHeaderFooter; all: boolean }>();
  @Output() transitionApply = new EventEmitter<{ type: PptTransitionType; durationMs: number; advanceAfterMs?: number; all: boolean }>();
  @Output() animationAdd = new EventEmitter<PptAnimation>();
  @Output() animationRemove = new EventEmitter<number>();
  @Output() animationMove = new EventEmitter<{ index: number; delta: -1 | 1 }>();
  @Output() previewEffects = new EventEmitter<void>();
  @Output() shapeSelect = new EventEmitter<string[]>();
  @Output() shapeRename = new EventEmitter<{ shapeId: string; name: string }>();
  @Output() shapeToggleHide = new EventEmitter<string>();
  @Output() shapeZOrder = new EventEmitter<{ shapeId: string; action: 'front' | 'back' | 'forward' | 'backward' }>();
  @Output() shapeAlign = new EventEmitter<PptAlignMode>();
  @Output() shapeDistribute = new EventEmitter<'horizontal' | 'vertical'>();
  @Output() shapeGroup = new EventEmitter<void>();
  @Output() shapeUngroup = new EventEmitter<void>();
  @Output() shapeStyleApply = new EventEmitter<Partial<PptShape>>();
  @Output() findJump = new EventEmitter<{ slideIndex: number; shapeId: string }>();
  @Output() replaceAll = new EventEmitter<{ query: string; replacement: string; caseSensitive: boolean }>();
  @Output() commentAdd = new EventEmitter<string>();
  @Output() commentReply = new EventEmitter<{ commentId: number; text: string }>();
  @Output() commentResolve = new EventEmitter<number>();
  @Output() commentDelete = new EventEmitter<number>();
  @Output() customShowSave = new EventEmitter<{ name: string; slideIndexes: number[] }>();
  @Output() customShowRun = new EventEmitter<number[]>();
  @Output() customShowDelete = new EventEmitter<number>();

  readonly layouts: readonly PptLayoutTemplate[] = PPT_LAYOUT_TEMPLATES;
  readonly icons = PPT_BUILTIN_ICONS;
  readonly themes = PPT_BUILTIN_THEMES;
  readonly variants = PPT_THEME_VARIANTS;
  readonly shapeTypes: PptShapeType[] = ['textbox', 'rect', 'roundRect', 'ellipse', 'triangle', 'diamond', 'arrowRight', 'line', 'arrow'];
  readonly palette = ['#1D4ED8', '#0F766E', '#DC2626', '#D97706', '#7C3AED', '#059669', '#0F172A', '#FFFFFF'];
  readonly transitions: PptTransitionType[] = ['none', 'cut', 'fade', 'push', 'wipe', 'morph', 'split', 'reveal', 'zoom', 'cover', 'pull'];
  readonly animations: PptAnimationEffect[] = ['appear', 'fade', 'fly-in', 'zoom', 'wipe'];
  readonly directions: PptAnimationDirection[] = ['bottom', 'left', 'right', 'top'];

  // Draft signals
  readonly tableRows = signal(3);
  readonly tableCols = signal(3);
  readonly smartArtLayout = signal<PptSmartArtLayout>('process');
  readonly smartArtText = signal('Plan\nBuild\nVerify');
  readonly chartType = signal<'column' | 'bar' | 'line' | 'pie'>('column');
  readonly chartTitle = signal('Quarterly Revenue');
  readonly iconColor = signal('#1D4ED8');
  readonly linkDraft = signal('https://');
  readonly variantDraft = signal('default');
  readonly bgColor = signal('#FFFFFF');
  readonly bgGradStart = signal('#1D4ED8');
  readonly bgGradEnd = signal('#0F766E');
  readonly hfDate = signal(true);
  readonly hfDateText = signal(new Date().toISOString().slice(0, 10));
  readonly hfFooter = signal(true);
  readonly hfFooterText = signal('');
  readonly hfNumber = signal(true);
  readonly hfHideTitle = signal(true);
  readonly transType = signal<PptTransitionType>('fade');
  readonly transDur = signal(500);
  readonly transAfter = signal(0);
  readonly animEffect = signal<PptAnimationEffect>('fade');
  readonly animDir = signal<PptAnimationDirection>('bottom');
  readonly animDur = signal(500);
  readonly animDelay = signal(0);
  readonly animTrigger = signal<PptAnimationTrigger>('click');
  readonly findQuery = signal('');
  readonly replaceText = signal('');
  readonly findCase = signal(false);
  readonly findResults = signal<PptFindMatch[]>([]);
  readonly commentDraft = signal('');
  readonly replyDrafts = signal<Record<number, string>>({});
  readonly spellResults = signal<PptSpellIssue[]>([]);
  readonly accessResults = signal<PptAccessibilityIssue[]>([]);
  readonly showName = signal('Highlights');
  readonly showRange = signal('1-2');
  readonly cameoStatus = signal<string>('');
  readonly shapeFillDraft = signal('#1D4ED8');
  readonly shapeStrokeDraft = signal('#1E3A8A');
  readonly shapeAltDraft = signal('');

  get currentSlide() {
    return this.ppt?.slides[this.selectedSlide] ?? null;
  }

  get slideShapes(): PptShape[] {
    return this.currentSlide?.shapes ?? [];
  }

  get slideAnimations(): PptAnimation[] {
    return this.currentSlide?.animations ?? [];
  }

  get slideComments() {
    return this.currentSlide?.comments ?? [];
  }

  label(key: string, fallback: string): string {
    const res = this.tr(key);
    return !res || res === key ? fallback : res;
  }

  insertSmartArt(): void {
    const items = this.smartArtText().split(/\r?\n/).map((s) => s.trim()).filter(Boolean);
    this.insertObject.emit({
      kind: 'smartart',
      smartArtLayout: this.smartArtLayout(),
      smartArtItems: items,
      color: this.iconColor(),
    });
  }

  onFileInput(event: Event, kind: 'picture' | 'video' | 'audio'): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) {
      this.insertObject.emit({ kind, file });
      input.value = '';
    }
  }

  runFind(): void {
    this.findResults.set(findInPpt(this.ppt, this.findQuery(), this.findCase()));
  }

  runReplace(): void {
    this.replaceAll.emit({
      query: this.findQuery(),
      replacement: this.replaceText(),
      caseSensitive: this.findCase(),
    });
    this.runFind();
  }

  runSpellCheck(): void {
    this.spellResults.set(checkPptSpelling(this.ppt));
  }

  runAccessibilityCheck(): void {
    this.accessResults.set(checkPptAccessibility(this.ppt));
  }

  submitComment(): void {
    const text = this.commentDraft().trim();
    if (!text) return;
    this.commentAdd.emit(text);
    this.commentDraft.set('');
  }

  setReplyDraft(commentId: number, value: string): void {
    this.replyDrafts.update((m) => ({ ...m, [commentId]: value }));
  }

  submitReply(commentId: number): void {
    const text = (this.replyDrafts()[commentId] ?? '').trim();
    if (!text) return;
    this.commentReply.emit({ commentId, text });
    this.setReplyDraft(commentId, '');
  }

  addAnim(): void {
    const targetId = this.selectedShapeIds[0];
    if (!targetId) return;
    this.animationAdd.emit({
      targetId,
      effect: this.animEffect(),
      direction: this.animEffect() === 'fly-in' ? this.animDir() : undefined,
      durationMs: Math.max(100, Math.min(5000, this.animDur())),
      delayMs: Math.max(0, Math.min(5000, this.animDelay())),
      trigger: this.animTrigger(),
    });
  }

  saveShow(): void {
    const indexes = this.parseSlideRange(this.showRange());
    this.customShowSave.emit({ name: this.showName(), slideIndexes: indexes });
  }

  private parseSlideRange(raw: string): number[] {
    const out: number[] = [];
    for (const part of raw.split(',')) {
      const m = /^\s*(\d+)(?:\s*-\s*(\d+))?\s*$/.exec(part);
      if (!m) continue;
      const start = Math.max(1, Number(m[1]));
      const end = m[2] ? Math.min(this.ppt.slides.length, Number(m[2])) : start;
      for (let i = start; i <= end; i++) out.push(i - 1);
    }
    return out.length ? [...new Set(out)] : [0];
  }

  async checkCamera(): Promise<void> {
    if (typeof navigator === 'undefined' || !navigator.mediaDevices?.getUserMedia) {
      this.cameoStatus.set(this.label('office.ppt.cameoUnavailable', 'Camera is not available on this device.'));
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ video: true });
      stream.getTracks().forEach((t) => t.stop());
      this.cameoStatus.set(this.label('office.ppt.cameoReady', 'Camera ready. Upload or record a clip to embed.'));
    } catch {
      this.cameoStatus.set(this.label('office.ppt.cameoUnavailable', 'Camera permission denied or no camera detected.'));
    }
  }
}
