#!/usr/bin/env node
/**
 * Bundles the G5 runtime proof entry for the static Playwright harness.
 *
 * The generated `harness/runtime.bundle.js` is a build artifact and is
 * git-ignored: Playwright's webServer runs this script before serving the
 * harness so the browser always exercises the current shared runtime helpers.
 */
import { build } from 'esbuild';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const scriptDir = dirname(fileURLToPath(import.meta.url));
const e2eRoot = resolve(scriptDir, '..');
const entry = resolve(e2eRoot, 'harness', 'runtime-proof.ts');
const outfile = resolve(e2eRoot, 'harness', 'runtime.bundle.js');

await build({
  entryPoints: [entry],
  outfile,
  bundle: true,
  platform: 'browser',
  format: 'esm',
  target: ['chrome120'],
  sourcemap: false,
  legalComments: 'none',
  logLevel: 'info',
  tsconfigRaw: {
    compilerOptions: {
      experimentalDecorators: true,
      useDefineForClassFields: false,
      target: 'ES2022',
    },
  },
});
