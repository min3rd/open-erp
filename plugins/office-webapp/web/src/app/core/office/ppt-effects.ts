import { attr, descendants, findChild, findChildren, parseXml, type XmlNode } from '../binary/xml';
import type { PptShape, PptSlide } from './types';

export type PptTransitionType =
  | 'none' | 'fade' | 'push' | 'wipe' | 'split' | 'reveal' | 'cut' | 'zoom' | 'cover' | 'pull' | 'morph';

export interface PptTransition {
  type: PptTransitionType;
  durationMs: number;
  advanceOnClick?: boolean;
  advanceAfterMs?: number;
}

export type PptAnimationEffect = 'appear' | 'fade' | 'fly-in' | 'zoom' | 'wipe';
export type PptAnimationTrigger = 'click' | 'with' | 'after';
export type PptAnimationDirection = 'left' | 'right' | 'top' | 'bottom';

export interface PptAnimation {
  targetId: string;
  effect: PptAnimationEffect;
  durationMs: number;
  delayMs: number;
  trigger: PptAnimationTrigger;
  direction?: PptAnimationDirection;
}

export interface PptMorphPair {
  shapeId: string;
  from: { x: number; y: number; width: number; height: number; rotation: number; opacity: number; fill?: string };
  to: { x: number; y: number; width: number; height: number; rotation: number; opacity: number; fill?: string };
}

const TRANSITION_TAGS: Record<string, PptTransitionType> = {
  'p:fade': 'fade',
  'p:push': 'push',
  'p:wipe': 'wipe',
  'p:split': 'split',
  'p:reveal': 'reveal',
  'p:cut': 'cut',
  'p:zoom': 'zoom',
  'p:cover': 'cover',
  'p:pull': 'pull',
  'p14:morph': 'morph',
  'p159:morph': 'morph',
};

const FILTER_EFFECT: Record<string, { effect: PptAnimationEffect; direction?: PptAnimationDirection }> = {
  fade: { effect: 'fade' },
  'slide(fromBottom)': { effect: 'fly-in', direction: 'bottom' },
  'slide(fromLeft)': { effect: 'fly-in', direction: 'left' },
  'slide(fromRight)': { effect: 'fly-in', direction: 'right' },
  'slide(fromTop)': { effect: 'fly-in', direction: 'top' },
  'zoom(in)': { effect: 'zoom' },
  'wipe(up)': { effect: 'wipe', direction: 'bottom' },
  'wipe(down)': { effect: 'wipe', direction: 'top' },
  'wipe(left)': { effect: 'wipe', direction: 'right' },
  'wipe(right)': { effect: 'wipe', direction: 'left' },
};

const EFFECT_FILTER: Record<PptAnimationEffect, { filter: string; preset: number }> = {
  appear: { filter: '', preset: 1 },
  fade: { filter: 'fade', preset: 10 },
  'fly-in': { filter: 'slide(fromBottom)', preset: 2 },
  zoom: { filter: 'zoom(in)', preset: 23 },
  wipe: { filter: 'wipe(up)', preset: 22 },
};

const FLY_FILTER: Record<PptAnimationDirection, string> = {
  bottom: 'slide(fromBottom)',
  left: 'slide(fromLeft)',
  right: 'slide(fromRight)',
  top: 'slide(fromTop)',
};

const EFFECT_CSS: Record<PptAnimationEffect, string> = {
  appear: 'op-anim-appear',
  fade: 'op-anim-fade',
  'fly-in': 'op-anim-fly',
  zoom: 'op-anim-zoom',
  wipe: 'op-anim-wipe',
};

/** Returns true if the slide XML uses transitions or animations outside our supported set. */
export function hasUnknownEffect(root: XmlNode | undefined): boolean {
  if (!root) return false;
  const trans = findChild(root, 'p:transition');
  if (trans) {
    for (const child of trans.children) {
      if (child.name !== 'p:extLst' && child.name !== 'p:sndAc' && !TRANSITION_TAGS[child.name]) {
        return true;
      }
    }
  }
  const timing = findChild(root, 'p:timing');
  if (timing) {
    for (const anim of descendants(timing, 'p:animEffect')) {
      const filter = attr(anim, 'filter') ?? '';
      if (filter && !FILTER_EFFECT[filter]) return true;
    }
  }
  return false;
}

export function parseTransition(root: XmlNode | undefined): PptTransition | undefined {
  if (!root) return undefined;
  const node = findChild(root, 'p:transition');
  if (!node) return undefined;
  const durationMs = readDuration(node);
  const advanceAfterMs = attr(node, 'advTm') ? Number(attr(node, 'advTm')) : undefined;
  const advanceOnClick = attr(node, 'advClick') !== '0';
  for (const child of node.children) {
    const type = TRANSITION_TAGS[child.name];
    if (type) return { type, durationMs, advanceOnClick, advanceAfterMs };
  }
  return { type: 'none', durationMs, advanceOnClick, advanceAfterMs };
}

export function applyTransition(root: XmlNode, transition: PptTransition): void {
  root.children = root.children.filter((child) => child.name !== 'p:transition');
  if (transition.type === 'none') return;
  const dur = Math.max(100, Math.min(5000, Math.round(transition.durationMs || 500)));
  const spd = dur >= 700 ? 'slow' : dur <= 300 ? 'fast' : 'med';
  const attrs: Record<string, string> = {
    spd,
    'xmlns:p14': 'http://schemas.microsoft.com/office/powerpoint/2010/main',
    'p14:dur': String(dur),
  };
  if (transition.advanceOnClick === false) attrs['advClick'] = '0';
  if (transition.advanceAfterMs !== undefined && transition.advanceAfterMs >= 0) {
    attrs['advTm'] = String(Math.round(transition.advanceAfterMs));
  }
  const child: XmlNode = { name: '', attrs: {}, text: '', children: [] };
  if (transition.type === 'morph') {
    child.name = 'p14:morph';
    child.attrs = { option: 'byObject' };
  } else {
    child.name = `p:${transition.type}`;
    if (transition.type === 'push' || transition.type === 'wipe' || transition.type === 'reveal') {
      child.attrs = { dir: 'u' };
    }
  }
  const node: XmlNode = { name: 'p:transition', attrs, text: '', children: [child] };
  const anchor = root.children.findIndex((item) => item.name === 'p:clrMapOvr' || item.name === 'p:timing');
  if (anchor < 0) root.children.push(node);
  else root.children.splice(anchor, 0, node);
}

export function parseAnimations(root: XmlNode | undefined): PptAnimation[] {
  if (!root) return [];
  const timing = findChild(root, 'p:timing');
  if (!timing) return [];
  const animations: PptAnimation[] = [];
  walkTiming(timing, { durationMs: 500, delayMs: 0, trigger: 'click', preset: 0 }, animations);
  return animations;
}

interface TimingContext {
  durationMs: number;
  delayMs: number;
  trigger: PptAnimationTrigger;
  preset: number;
}

function walkTiming(node: XmlNode, context: TimingContext, out: PptAnimation[]): void {
  let current = context;
  if (node.name === 'p:cTn') {
    const duration = Number(attr(node, 'dur'));
    const preset = Number(attr(node, 'presetID') ?? 0);
    const nodeType = attr(node, 'nodeType') ?? '';
    const trigger: PptAnimationTrigger = nodeType === 'withEffect'
      ? 'with'
      : nodeType === 'afterEffect'
        ? 'after'
        : 'click';
    const delay = delayOf(node);
    current = {
      durationMs: Number.isFinite(duration) && duration > 0 ? duration : context.durationMs,
      delayMs: delay === undefined ? context.delayMs : Math.max(context.delayMs, delay),
      trigger: nodeType ? trigger : context.trigger,
      preset: Number.isFinite(preset) ? preset : context.preset,
    };
  }
  if (node.name === 'p:animEffect') {
    const filter = attr(node, 'filter') ?? '';
    const transition = attr(node, 'transition');
    if (transition === 'in' || transition === undefined) {
      const target = descendants(node, 'p:spTgt')[0];
      const targetId = attr(target, 'spid');
      const effectDuration = Number(attr(descendants(node, 'p:cTn')[0], 'dur'));
      if (targetId) {
        const mapped = FILTER_EFFECT[filter];
        const effect = mapped?.effect ?? presetEffect(current.preset) ?? 'fade';
        out.push({
          targetId,
          effect,
          direction: mapped?.direction,
          durationMs: Number.isFinite(effectDuration) && effectDuration > 0 ? effectDuration : current.durationMs,
          delayMs: current.delayMs,
          trigger: current.trigger,
        });
      }
    }
  } else if (node.name === 'p:set') {
    const target = descendants(node, 'p:spTgt')[0];
    const targetId = attr(target, 'spid');
    const attrName = textOfNode(descendants(node, 'p:attrName')[0]);
    if (targetId && attrName === 'style.visibility' && current.preset === 1) {
      out.push({
        targetId,
        effect: 'appear',
        durationMs: 1,
        delayMs: current.delayMs,
        trigger: current.trigger,
      });
    }
  }
  for (const child of node.children) walkTiming(child, current, out);
}

function textOfNode(node: XmlNode | undefined): string {
  if (!node) return '';
  return node.text + node.children.map(textOfNode).join('');
}

function delayOf(node: XmlNode): number | undefined {
  const condition = descendants(node, 'p:cond')[0];
  const delay = Number(attr(condition, 'delay'));
  return Number.isFinite(delay) && delay > 0 ? delay : undefined;
}

function presetEffect(preset: number): PptAnimationEffect | undefined {
  if (preset === 1) return 'appear';
  if (preset === 2) return 'fly-in';
  if (preset === 10) return 'fade';
  if (preset === 22) return 'wipe';
  if (preset === 23) return 'zoom';
  return undefined;
}

/** Replace the slide timing tree with a click/with/after entrance sequence. */
export function applyAnimations(root: XmlNode, animations: PptAnimation[]): void {
  root.children = root.children.filter((child) => child.name !== 'p:timing');
  if (!animations.length) return;
  const pars: string[] = [];
  let id = 3;
  for (const animation of animations) {
    const base = EFFECT_FILTER[animation.effect];
    const filterStr = animation.effect === 'fly-in' && animation.direction
      ? FLY_FILTER[animation.direction]
      : base.filter;
    const nodeType = animation.trigger === 'with'
      ? 'withEffect'
      : animation.trigger === 'after'
        ? 'afterEffect'
        : 'clickEffect';
    const dur = Math.max(1, Math.min(5000, Math.round(animation.durationMs || 500)));
    const delay = Math.max(0, Math.min(5000, Math.round(animation.delayMs || 0)));
    const effectXml = filterStr
      ? `<p:animEffect transition="in" filter="${filterStr}"><p:cBhvr><p:cTn id="${id + 2}" dur="${dur}"/><p:tgtEl><p:spTgt spid="${animation.targetId}"/></p:tgtEl></p:cBhvr></p:animEffect>`
      : `<p:set><p:cBhvr><p:cTn id="${id + 2}" dur="1" fill="hold"><p:stCondLst><p:cond delay="0"/></p:stCondLst></p:cTn><p:tgtEl><p:spTgt spid="${animation.targetId}"/></p:tgtEl><p:attrNameLst><p:attrName>style.visibility</p:attrName></p:attrNameLst></p:cBhvr><p:to><p:strVal val="visible"/></p:to></p:set>`;
    pars.push(`<p:par><p:cTn id="${id}" fill="hold"><p:stCondLst><p:cond delay="${delay}"/></p:stCondLst><p:childTnLst><p:par><p:cTn id="${id + 1}" presetID="${base.preset}" presetClass="entr" fill="hold" nodeType="${nodeType}"><p:stCondLst><p:cond delay="0"/></p:stCondLst><p:childTnLst>${effectXml}</p:childTnLst></p:cTn></p:par></p:childTnLst></p:cTn></p:par>`);
    id += 3;
  }
  const xml = `<?xml version="1.0"?><p:timing xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">`
    + `<p:tnLst><p:par><p:cTn id="1" dur="indefinite" restart="never" nodeType="tmRoot"><p:childTnLst>`
    + `<p:seq concurrent="1" nextAc="seek"><p:cTn id="2" dur="indefinite" nodeType="mainSeq"><p:childTnLst>${pars.join('')}</p:childTnLst></p:cTn>`
    + `<p:prevCondLst><p:cond evt="onPrev" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:prevCondLst>`
    + `<p:nextCondLst><p:cond evt="onNext" delay="0"><p:tgtEl><p:sldTgt/></p:tgtEl></p:cond></p:nextCondLst></p:seq>`
    + `</p:childTnLst></p:cTn></p:par></p:tnLst></p:timing>`;
  const timing = findChild(parseXml(xml), 'p:timing');
  if (!timing) return;
  const anchor = root.children.findIndex((item) => item.name === 'p:clrMapOvr');
  if (anchor < 0) root.children.push(timing);
  else root.children.splice(anchor + 1, 0, timing);
}

export function applyAnimation(slideRoot: XmlNode, animation: PptAnimation, existing: PptAnimation[]): PptAnimation[] {
  const next = [...existing, animation];
  applyAnimations(slideRoot, next);
  return next;
}

export function removeAnimationAt(slideRoot: XmlNode, animations: PptAnimation[], index: number): PptAnimation[] {
  const next = animations.filter((_, position) => position !== index);
  applyAnimations(slideRoot, next);
  return next;
}

export function moveAnimationAt(
  slideRoot: XmlNode,
  animations: PptAnimation[],
  index: number,
  delta: -1 | 1,
): PptAnimation[] {
  const target = index + delta;
  if (index < 0 || index >= animations.length || target < 0 || target >= animations.length) return animations;
  const next = [...animations];
  const [item] = next.splice(index, 1);
  next.splice(target, 0, item);
  applyAnimations(slideRoot, next);
  return next;
}

export function applyTransitionToAll(roots: XmlNode[], transition: PptTransition): void {
  for (const root of roots) applyTransition(root, transition);
}

/**
 * Matches shapes between two consecutive slides for Morph transition interpolation.
 * Primary key: explicit shape `name`; fallback: shape `kind` + ordinal index.
 */
export function computeMorphPairs(prevSlide: PptSlide | undefined, nextSlide: PptSlide | undefined): PptMorphPair[] {
  if (!prevSlide || !nextSlide) return [];
  const pairs: PptMorphPair[] = [];
  const usedPrev = new Set<string>();
  const byName = new Map<string, PptShape>();
  for (const s of prevSlide.shapes) {
    if (s.name && !byName.has(s.name)) byName.set(s.name, s);
  }
  const byKindCountPrev = new Map<string, PptShape[]>();
  for (const s of prevSlide.shapes) {
    const k = s.kind ?? 'text';
    const arr = byKindCountPrev.get(k) ?? [];
    arr.push(s);
    byKindCountPrev.set(k, arr);
  }
  const kindCursor = new Map<string, number>();

  for (const target of nextSlide.shapes) {
    let source: PptShape | undefined;
    if (target.name) {
      const candidate = byName.get(target.name);
      if (candidate && !usedPrev.has(candidate.id)) source = candidate;
    }
    if (!source) {
      const k = target.kind ?? 'text';
      const list = byKindCountPrev.get(k) ?? [];
      let idx = kindCursor.get(k) ?? 0;
      while (idx < list.length && usedPrev.has(list[idx].id)) idx++;
      if (idx < list.length) {
        source = list[idx];
        kindCursor.set(k, idx + 1);
      }
    }
    if (!source) continue;
    usedPrev.add(source.id);
    pairs.push({
      shapeId: target.id,
      from: {
        x: source.x,
        y: source.y,
        width: source.width,
        height: source.height,
        rotation: source.rotation ?? 0,
        opacity: source.opacity ?? 1,
        fill: source.fill,
      },
      to: {
        x: target.x,
        y: target.y,
        width: target.width,
        height: target.height,
        rotation: target.rotation ?? 0,
        opacity: target.opacity ?? 1,
        fill: target.fill,
      },
    });
  }
  return pairs;
}

export function transitionCss(type: PptTransitionType): string {
  return type === 'none' ? '' : `op-transition-${type}`;
}

export function animationCss(effect: PptAnimationEffect): string {
  return EFFECT_CSS[effect];
}

export function transitionLabelKey(type: PptTransitionType): string {
  return `office.ppt.transition.${type}`;
}

function readDuration(node: XmlNode): number {
  const direct = Number(attr(node, 'p14:dur'));
  if (Number.isFinite(direct) && direct > 0) return direct;
  const spd = attr(node, 'spd');
  if (spd === 'slow') return 750;
  if (spd === 'fast') return 250;
  return 500;
}

export { findChildren };
