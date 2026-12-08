#!/usr/bin/env node
/**
 * Sprint 20 / BUG-320 regression: generate admin passwords repeatedly and
 * assert every value satisfies the first-run policy. Also asserts the known
 * failing shape observed by QA (base64url without a special character) is
 * rejected, so the test cannot silently pass after a policy change.
 *
 * Usage: node scripts/onprem/selftest-admin-password.mjs [iterations]
 */
import { generateAdminPassword, validateAdminPassword } from './lib/admin-password.mjs';

const iterations = Number.parseInt(process.argv[2] || '200', 10);
let failures = 0;

for (let index = 0; index < iterations; index += 1) {
  const password = generateAdminPassword(24);
  const check = validateAdminPassword(password);
  if (!check.valid || password.length < 16) {
    failures += 1;
    console.error(`FAIL iteration=${index} length=${check.length} missing=${check.missing.join(',')}`);
  }
}

// Shape observed by QA: a 43-char base64url string whose random bytes produced
// no `-`/`_`, so it had no special character and first-run rejected it.
const knownBad = 'Abcdefghijklmnopqrstuvwxyz0123456789ABCDEFGHI';
const knownBadCheck = validateAdminPassword(knownBad);
if (knownBadCheck.valid) {
  failures += 1;
  console.error('FAIL expected a base64url value without special characters to be rejected');
}
if (knownBadCheck.missing.includes('special') === false) {
  failures += 1;
  console.error('FAIL expected the missing class to be reported as special');
}

if (failures > 0) {
  console.error(`selftest-admin-password: FAIL failures=${failures}/${iterations}`);
  process.exit(1);
}
console.log(`selftest-admin-password: OK iterations=${iterations} policy=min12+upper+lower+digit+special`);
