/**
 * Sprint 20 / BUG-320: installer admin password policy helper.
 *
 * The policy mirrors `FirstRunService.validatePassword`:
 *   - at least 12 characters
 *   - at least one lowercase letter
 *   - at least one uppercase letter
 *   - at least one digit
 *   - at least one character outside [A-Za-z0-9]
 *
 * Generated passwords use a shell/URL-safe alphabet (no quotes, backslash,
 * `$`, backtick, `&`, `;`, `|`, `<`, `>`, whitespace) and always contain every
 * required class, so the result is policy-compliant by construction. The
 * generator still validates its own output and throws if that ever changes.
 */
import { randomInt } from 'node:crypto';

export const MIN_PASSWORD_LENGTH = 12;
export const RECOMMENDED_PASSWORD_LENGTH = 24;

const UPPER = 'ABCDEFGHJKLMNPQRSTUVWXYZ';
const LOWER = 'abcdefghijkmnopqrstuvwxyz';
const DIGITS = '23456789';
const SPECIAL = '!@#%*-_=+?';
const ALL = UPPER + LOWER + DIGITS + SPECIAL;

function pick(alphabet) {
  return alphabet[randomInt(alphabet.length)];
}

/**
 * @param {unknown} password
 * @returns {{valid: boolean, length: number, missing: string[]}}
 */
export function validateAdminPassword(password) {
  if (typeof password !== 'string') {
    return { valid: false, length: 0, missing: ['password_missing'] };
  }
  const missing = [];
  if (password.length < MIN_PASSWORD_LENGTH) {
    missing.push('min_length');
  }
  if (!/[a-z]/.test(password)) {
    missing.push('lowercase');
  }
  if (!/[A-Z]/.test(password)) {
    missing.push('uppercase');
  }
  if (!/\d/.test(password)) {
    missing.push('digit');
  }
  if (!/[^A-Za-z0-9]/.test(password)) {
    missing.push('special');
  }
  return { valid: missing.length === 0, length: password.length, missing };
}

/**
 * Generates a password that is guaranteed to satisfy the first-run policy.
 * @param {number} length
 * @returns {string}
 */
export function generateAdminPassword(length = RECOMMENDED_PASSWORD_LENGTH) {
  const size = Math.max(16, Number.isFinite(length) ? Math.trunc(length) : RECOMMENDED_PASSWORD_LENGTH);
  const chars = [pick(UPPER), pick(LOWER), pick(DIGITS), pick(SPECIAL)];
  while (chars.length < size) {
    chars.push(pick(ALL));
  }
  // Fisher-Yates with crypto randomness so the required classes are not at
  // predictable positions.
  for (let index = chars.length - 1; index > 0; index -= 1) {
    const swap = randomInt(index + 1);
    [chars[index], chars[swap]] = [chars[swap], chars[index]];
  }
  const password = chars.join('');
  const check = validateAdminPassword(password);
  if (!check.valid) {
    throw new Error(`generated admin password failed policy: ${check.missing.join(',')}`);
  }
  return password;
}
