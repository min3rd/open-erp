#!/usr/bin/env node
/**
 * Keep the inventory plugin dictionaries inside the Angular workspace so the
 * `inventory-plugin` build can copy them as assets into META-INF/resources.
 * Angular requires asset inputs to be under the workspace root; the canonical
 * source remains plugins/inventory/web/src/i18n (and backend resource i18n).
 */
import { copyFileSync, mkdirSync } from 'node:fs';

const from = 'plugins/inventory/web/src/i18n';
const to = 'src/frontend/web/public/i18n-inventory';
mkdirSync(to, { recursive: true });
for (const locale of ['vi', 'en']) {
  copyFileSync(`${from}/${locale}.json`, `${to}/${locale}.json`);
}
console.log(`synced ${from} -> ${to}`);
