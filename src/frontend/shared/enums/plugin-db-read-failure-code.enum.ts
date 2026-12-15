/**
 * Sprint 21 / ADR-S21-004 1.4 §7.1.1 — mirrors the Core Java enum
 * `com.vn9melody.openerp.core.enums.PluginDbReadFailureCode` 1-1 (6 codes).
 * The enum constant name is the UPPER_SNAKE_CASE wire `code` returned in the
 * API error envelope; `PLUGIN_DB_READ_FAILURE_I18N_KEYS` resolves the
 * vi.json/en.json lookup key (no hardcoded display text).
 *
 * Pre-reopen names (PLUGIN_DB_READ_UNAVAILABLE, PLUGIN_DB_REPLICA_UNAVAILABLE,
 * PLUGIN_READ_REPLICA_UNAVAILABLE, PLUGIN_READ_REPLICA_LAG_FORBIDDEN) are
 * historical aliases on the backend only and are never emitted.
 *
 * Thresholds behind the TRIGGER codes are proposed and pending O-R21-05.
 */
export enum PluginDbReadFailureCode {
  // Triggers — a replica read was requested but is not safe to serve.
  PLUGIN_DB_READ_REPLICA_LAG = 'PLUGIN_DB_READ_REPLICA_LAG',
  PLUGIN_DB_READ_REPLICA_UNAVAILABLE = 'PLUGIN_DB_READ_REPLICA_UNAVAILABLE',
  PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN = 'PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN',

  // Decisions — explicit, audited outcomes (never a silent stale read).
  PLUGIN_DB_READ_FALLBACK_PRIMARY = 'PLUGIN_DB_READ_FALLBACK_PRIMARY',
  PLUGIN_DB_READ_HARD_ERROR = 'PLUGIN_DB_READ_HARD_ERROR',

  // Terminal — even the primary could not serve the route.
  PLUGIN_DB_ROUTE_FAILED = 'PLUGIN_DB_ROUTE_FAILED',
}

export enum PluginDbReadFailureKind {
  TRIGGER = 'TRIGGER',
  DECISION = 'DECISION',
  TERMINAL = 'TERMINAL',
}

export const PLUGIN_DB_READ_FAILURE_I18N_KEYS: Record<PluginDbReadFailureCode, string> = {
  [PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG]: 'plugin.db.read.failure.replica_lag',
  [PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE]: 'plugin.db.read.failure.replica_unavailable',
  [PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN]: 'plugin.db.read.failure.replica_lag_unknown',
  [PluginDbReadFailureCode.PLUGIN_DB_READ_FALLBACK_PRIMARY]: 'plugin.db.read.decision.fallback_primary',
  [PluginDbReadFailureCode.PLUGIN_DB_READ_HARD_ERROR]: 'plugin.db.read.decision.hard_error',
  [PluginDbReadFailureCode.PLUGIN_DB_ROUTE_FAILED]: 'plugin.db.read.failure.route_failed',
};

export const PLUGIN_DB_READ_FAILURE_KINDS: Record<PluginDbReadFailureCode, PluginDbReadFailureKind> = {
  [PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG]: PluginDbReadFailureKind.TRIGGER,
  [PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_UNAVAILABLE]: PluginDbReadFailureKind.TRIGGER,
  [PluginDbReadFailureCode.PLUGIN_DB_READ_REPLICA_LAG_UNKNOWN]: PluginDbReadFailureKind.TRIGGER,
  [PluginDbReadFailureCode.PLUGIN_DB_READ_FALLBACK_PRIMARY]: PluginDbReadFailureKind.DECISION,
  [PluginDbReadFailureCode.PLUGIN_DB_READ_HARD_ERROR]: PluginDbReadFailureKind.DECISION,
  [PluginDbReadFailureCode.PLUGIN_DB_ROUTE_FAILED]: PluginDbReadFailureKind.TERMINAL,
};
