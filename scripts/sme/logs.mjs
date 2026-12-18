#!/usr/bin/env node
/**
 * `npm run sme:logs` — tail logs of the default SME stack.
 *
 * Usage: node scripts/sme/logs.mjs [service ...] [--tail=200] [--no-follow] [--help]
 * Services: postgres-primary, redis, backend, web (default: all).
 */
import { argValue, compose, ensureDocker, hasHelp, SERVICES } from './lib/common.mjs';

const args = process.argv.slice(2);

if (hasHelp(args)) {
  console.log(`Usage: node scripts/sme/logs.mjs [service ...] [options]

Options:
  --tail <n>      Number of lines to show (default 200)
  --no-follow     Print logs and exit instead of following
  --help          Show this help

Services: ${SERVICES.join(', ')} (default: all)`);
  process.exit(0);
}

const tail = argValue(args, 'tail', '200');
const noFollow = args.includes('--no-follow');
const services = args.filter((arg) => !arg.startsWith('-') && arg !== tail);
const unknown = services.filter((service) => !SERVICES.includes(service));
if (unknown.length > 0) {
  console.error(`[sme] UNKNOWN_SERVICE: ${unknown.join(', ')}. Valid: ${SERVICES.join(', ')}`);
  process.exit(1);
}

ensureDocker();
const logArgs = ['logs', `--tail=${tail}`];
if (!noFollow) {
  logArgs.push('-f');
}
if (services.length > 0) {
  logArgs.push(...services);
}
compose(logArgs);
