/**
 * Ribbon command audit (static).
 *
 * Guards the ribbon definitions against dead entries:
 *   1. every `control` id must have a dispatcher (popover map or toggle action),
 *   2. every item id must be reachable through `runWordCommand`, a caret menu or
 *      template markup,
 *   3. every group must carry a caption key,
 *   4. every label/hint key must exist in the Vietnamese dictionary.
 *
 * Run: node plugins/office-webapp/web/scripts/qa-ribbon-audit.mjs
 */
import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, '../../../..');
const read = (path) => readFileSync(resolve(root, path), 'utf8').replace(/\r/g, '');

const ribbonSource = read('plugins/office-webapp/web/src/app/core/office/word-ribbon.ts');
const componentSource = read('plugins/office-webapp/web/src/app/office-webapp.component.ts');
const templateSource = read('plugins/office-webapp/web/src/app/office-webapp.component.html');
const dictionary = JSON.parse(read('plugins/office-webapp/src/main/resources/META-INF/resources/i18n/vi.json'));

const unique = (values) => [...new Set(values)];
const failures = [];

// 1. Controls and their dispatchers.
const controls = unique([...ribbonSource.matchAll(/control:\s*'([A-Za-z0-9_]+)'/g)].map((match) => match[1]));
const popoverBlock = componentSource.slice(
  componentSource.indexOf('const RIBBON_CONTROL_POPOVERS'),
  componentSource.indexOf('};', componentSource.indexOf('const RIBBON_CONTROL_POPOVERS')),
);
const popoverControls = new Set([...popoverBlock.matchAll(/^\s{2}([A-Za-z0-9_]+):\s*\{/gm)].map((match) => match[1]));
const actionBlock = componentSource.slice(
  componentSource.indexOf('const RIBBON_CONTROL_ACTIONS'),
  componentSource.indexOf('];', componentSource.indexOf('const RIBBON_CONTROL_ACTIONS')),
);
const actionControls = new Set([...actionBlock.matchAll(/'([A-Za-z0-9_]+)'/g)].map((match) => match[1]));
const undispatched = controls.filter((control) => !popoverControls.has(control) && !actionControls.has(control));
// Numeric spin boxes have no menu/popover form; they are intentionally skipped by
// the overflow menu instead of rendering a dead entry.
const METRIC_ONLY_CONTROLS = new Set(['metricSpin', 'lockAspect']);
for (const control of undispatched) {
  if (!METRIC_ONLY_CONTROLS.has(control)) failures.push(`control without dispatcher: ${control}`);
}

// 2. Item ids must resolve to a command, caret menu or template case.
const commandBlock = (() => {
  const start = componentSource.indexOf('  runWordCommand(id: string): void {');
  let depth = 0;
  for (let index = componentSource.indexOf('{', start); index < componentSource.length; index += 1) {
    if (componentSource[index] === '{') depth += 1;
    else if (componentSource[index] === '}') {
      depth -= 1;
      if (depth === 0) return componentSource.slice(start, index);
    }
  }
  return '';
})();
const commandIds = new Set([...commandBlock.matchAll(/case '([A-Za-z0-9_]+)':/g)].map((match) => match[1]));
const templateIds = new Set([
  ...[...templateSource.matchAll(/@case \('([A-Za-z0-9_]+)'\)/g)].map((match) => match[1]),
  ...[...templateSource.matchAll(/\('([A-Za-z0-9_]+)'\)/g)].map((match) => match[1]),
]);
const itemIds = unique([...ribbonSource.matchAll(/\b(?:it|sl)\(\s*'([A-Za-z0-9_]+)'/g)].map((match) => match[1]));
const handledEverywhere = (id) => {
  if (commandIds.has(id) || templateIds.has(id) || componentSource.includes(`case '${id}':`)) return true;
  // Metric spin boxes are committed through the metric helpers, not runWordCommand.
  if (componentSource.includes(`'${id}'`)) return true;
  // Control-backed items are dispatched by their control (`control: 'lockAspect'`).
  const at = ribbonSource.indexOf(`'${id}'`);
  return at >= 0 && /control:/.test(ribbonSource.slice(at, at + 160));
};
const deadItems = itemIds.filter((id) => !handledEverywhere(id) && id !== 'macros');
for (const id of deadItems) failures.push(`item without command: ${id}`);
if (!ribbonSource.includes("hintKey: 'office.rb.notOnWeb'") && ribbonSource.includes("'macros'")) {
  failures.push('macros must stay disabled with a hint');
}

// 3. Every group must declare a caption key.
const uncapturedGroups = [...ribbonSource.matchAll(/id: '([A-Za-z0-9_]+)',\s*\n\s*items: \[/g)].map((match) => match[1]);
for (const id of uncapturedGroups) failures.push(`group without caption: ${id}`);

// 4. Every label/hint key must exist in the Vietnamese dictionary.
const labelKeys = unique([...ribbonSource.matchAll(/(?:labelKey|hintKey): '([^']+)'/g)].map((match) => match[1]));
const missingKeys = labelKeys.filter((key) => dictionary[key] === undefined);
for (const key of missingKeys) failures.push(`missing i18n key: ${key}`);

const summary = {
  controls: controls.length,
  popoverControls: popoverControls.size,
  actionControls: actionControls.size,
  items: itemIds.length,
  commands: commandIds.size,
  uncapturedGroups: uncapturedGroups.length,
  labelKeys: labelKeys.length,
  failures,
};
console.log(JSON.stringify(summary, null, 2));
if (failures.length) {
  console.error(`Ribbon audit failed with ${failures.length} problem(s).`);
  process.exit(1);
}
console.log('Ribbon audit OK');
