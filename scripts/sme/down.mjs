#!/usr/bin/env node
/**
 * `npm run sme:down` / `make down` — stop the default SME stack.
 * Keeps named volumes (openerp-pgdata, openerp-redisdata, openerp-storage)
 * unless `--volumes` is passed explicitly.
 *
 * Usage: node scripts/sme/down.mjs [--volumes] [--remove-orphans] [--help]
 */
import { compose, ensureDocker, fail, hasFlag, hasHelp, log, redact } from './lib/common.mjs';

const args = process.argv.slice(2);

if (hasHelp(args)) {
  console.log(`Usage: node scripts/sme/down.mjs [options]

Options:
  --volumes           Also remove named data volumes (destructive!)
  --remove-orphans    Remove containers for services not defined in compose
  --help              Show this help`);
  process.exit(0);
}

function main() {
  ensureDocker();
  const downArgs = ['down'];
  if (hasFlag(args, 'volumes') || args.includes('-v')) {
    downArgs.push('--volumes');
  }
  if (hasFlag(args, 'remove-orphans')) {
    downArgs.push('--remove-orphans');
  }
  log(`stopping default SME stack (docker compose ${downArgs.join(' ')})...`);
  compose(downArgs);
  log(downArgs.includes('--volumes')
    ? 'stack stopped; named volumes were removed'
    : 'stack stopped; named volumes kept (use --volumes to remove data)');
}

main();
