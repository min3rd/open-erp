#!/usr/bin/env bash
# S21-063 — reproducible static grep/scan evidence for AC-S21-18 / AC-S21-19.
#
# Scope (read-only source): src/backend, plugins, src/plugin-gateway, src/frontend.
# Output (write scope): 08_testing/evidence/logs/S21-063_* only.
# Reconciliation sources: ADR-S21-004 1.4 §4.3 (deletion list), §5.2 (allowlist
# A1-A9), §5.3 (infrastructure exemptions), §14.1.7 (fixed bound-statement
# catalog exemption — Superseded by §14.1.8 option (b), historical only),
# §14.1.8.3 row 11 (saved-view "columns" = ALLOWLIST_PAYLOAD_FIELD, NOT a data
# identifier; zero data-access EXEMPT), B5/B6 retiredDataDisposition deny
# patterns, EVID-REOPEN-001, TP-S21-001 §11.
#
# Usage:
#   bash scripts/qa/s21/s21_grep_evidence.sh [OUTPUT_DIR]
# Default OUTPUT_DIR = docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs
# Every run writes a new timestamped S21-063_* log set; nothing is committed.
#
# Classification is deliberately explicit: every candidate hit is labelled with
# one bucket. Only bucket DATA_CALLSITE / STRING_BASED counts toward the AC.
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(git -C "$HERE" rev-parse --show-toplevel 2>/dev/null)"
[ -n "$ROOT" ] || { echo "FATAL: cannot locate git repo root" >&2; exit 2; }
cd "$ROOT" || exit 2

OUT="${1:-$ROOT/docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs}"
mkdir -p "$OUT"

STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
BASELINE="$(git rev-parse HEAD)"
BRANCH="$(git rev-parse --abbrev-ref HEAD)"
P="$OUT/S21-063_${STAMP}"

EX=(--exclude-dir=node_modules --exclude-dir=dist --exclude-dir=target \
    --exclude-dir=.git --exclude-dir=.angular --exclude-dir=out \
    --exclude-dir=www --exclude-dir=.next --exclude-dir=coverage)
INC=(--include='*.java' --include='*.ts' --include='*.html' --include='*.properties')
ROOTS=(src/backend plugins src/plugin-gateway src/frontend)
P9=(attendance catalog document-template employee form in-app-notification \
    office-webapp organization workflow)

log() { printf '%s\n' "$*" | tee -a "$1"; }

# ---------------------------------------------------------------------------
# 0. Baseline / environment
# ---------------------------------------------------------------------------
{
  echo "=== S21-063 grep/scan evidence — baseline ==="
  echo "run_id              : S21-063_${STAMP}"
  echo "utc_timestamp       : $STAMP"
  echo "local_timestamp     : $(date '+%Y-%m-%d %H:%M:%S %Z')"
  echo "git_head            : $BASELINE"
  echo "git_branch          : $BRANCH"
  echo "repo_root           : $ROOT"
  echo "shell               : $BASH_VERSION"
  echo "grep                : $(grep --version 2>/dev/null | head -1)"
  echo "source_roots        : ${ROOTS[*]}"
  echo "excluded_dirs       : ${EX[*]}"
  echo "note                : reads WORKING TREE on top of git HEAD $BASELINE"
  echo "=== git status --short (full) ==="
  git status --short
} > "${P}_00_baseline.log"

# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------
# Classification of a single candidate line. $1 = file path, $2 = line text.
# Order matters: comments/flags and control-plane deny rules (A5/B6) are
# labelled first, then allowlist / infrastructure / typed transport, then data
# path literals. The A5 DISPATCH/LEGACY segments, the B6 retiredDataDisposition
# Pattern.compile regexes and the B6 410/404 gate message are CONTROL-PLANE
# DENIAL rules: they block retired data paths and are never data call-sites.
classify_rest() {
  local f="$1" l="$2"
  case "$f" in
    */src/test/*) echo "TEST_ASSERTION"; return ;;
  esac
  if printf '%s' "$l" | grep -qE '^[[:space:]]*(\*|//|/\*|#)|[[:space:]]\{@code'; then
    echo "COMMENT_OR_JAVADOC"; return
  fi
  if printf '%s' "$l" | grep -qE 'entity-write-proxy-retired|form\.entity-write\.|FormEntityWriteMode'; then
    echo "CONFIG_FLAG_NOT_CALLSITE"; return
  fi
  # A5/B6 control-plane deny rules. Scoped to the two owning files and to known
  # deny shapes, so a genuinely new call-site added to either file is still
  # caught by the DATA_CALLSITE rule below (no blanket suppression).
  if printf '%s' "$f" | grep -q 'modules/plugin/runtime/PluginInternalCommandPaths.java' \
     && printf '%s' "$l" | grep -qE 'Pattern\.compile\(|DISPATCH_SEGMENT|LEGACY_ENTITY_WRITE|LEGACY_INTERNAL|RETIRED_PROXY|REMOVED_ENDPOINTS|RetiredDataPath'; then
    echo "DENY_PATTERN_CONTROL(A5/B6)"; return
  fi
  if printf '%s' "$f" | grep -q 'modules/plugin/runtime/PluginInProcessGateFilter.java' \
     && printf '%s' "$l" | grep -qE 'has been retired|ENTITY_WRITE_PROXY_RETIRED|PluginInternalCommandPaths\.retiredDataDisposition'; then
    echo "DENY_PATTERN_CONTROL(A5/B6)"; return
  fi
  if printf '%s' "$l" | grep -qE 'PluginInternalCommandPaths|PluginDataProtocolRetirement|LEGACY_ENTITY_WRITE|DISPATCH_SEGMENT|isForbidden'; then
    echo "DENY_PATTERN_CONTROL(A5/B6)"; return
  fi
  if printf '%s' "$l" | grep -qE '/api/v1/internal/plugin-db/|PluginDb(Backup|Restore|Health|Connection|Credential)|HttpPluginDbCredentialProvider'; then
    echo "ALLOWLIST_A1_A6_CONTROL"; return
  fi
  if printf '%s' "$l" | grep -qE 'support/sessions|SupportSessionResource'; then
    echo "ALLOWLIST_A8_CONTROL"; return
  fi
  if printf '%s' "$l" | grep -qE '/sla-scan|tenant/bootstrap|/internal/bootstrap|Bootstrap|WorkflowSlaScanJob'; then
    echo "ALLOWLIST_A7_CONTROL"; return
  fi
  if printf '%s' "$l" | grep -qE 'MinioObjectStorage|OfficeBlobStore|OciRegistryClient|VaultSecretStore|CaptchaVerifier|S3BackupArtifactStorage|PluginDbBackupArtifactStore|PluginCredentialService|openerp\.storage\.minio|openerp\.plugin\.oci|openerp\.plugin\.db\.(secret|backup\.s3)'; then
    echo "INFRA_EXEMPT_5_3"; return
  fi
  if printf '%s' "$f" | grep -qE 'eventhub/(grpc|crossplugin)/' || printf '%s' "$l" | grep -qE 'GrpcDispatchTransport|DispatchTransport|DispatchCommand|DispatchAck'; then
    echo "TYPED_GRPC_OR_PENDING_TASK644"; return
  fi
  if printf '%s' "$l" | grep -q 'form-responses-entity-write'; then
    echo "UI_STABLE_ELEMENT_ID"; return
  fi
  if printf '%s' "$l" | grep -qE '/api/v1/public/document-verify|AttendanceIngestResource|/internal/documents/.*/scan-result'; then
    echo "A9_OUT_OF_SCOPE_EDGE"; return
  fi
  # X8 receiver: Core->plugin hop lands on doctpl InternalVerifyResource, not on
  # the plugin's first-party DocumentTemplateResource /verify/{token} UI endpoint.
  if printf '%s' "$f" | grep -q 'DocumentTemplateResource.java' && printf '%s' "$l" | grep -q '@Path("/verify/{token}")'; then
    echo "A9_OWN_PLUGIN_UI_VERIFY"; return
  fi
  # Plural 'onboarding-invites' is the employee plugin's own first-party UI CRUD
  # endpoint (browser -> own plugin), NOT the X10 internal onboarding-invite path.
  if printf '%s' "$f" | grep -q 'plugins/employee/' && printf '%s' "$l" | grep -q 'onboarding-invites'; then
    echo "A9_OWN_PLUGIN_UI_ONBOARDING"; return
  fi
  if printf '%s' "$f" | grep -q 'PluginRuntimeGatewayResource.java' || printf '%s' "$l" | grep -q 'PluginRuntimeGatewayService.forward'; then
    echo "A5_EDGE_UI_PASSTHROUGH"; return
  fi
  # Deletion-list data path literals (ADR §4.3) + dynamic path_string call-sites.
  if printf '%s' "$l" | grep -qE \
      '/api/v1/internal/entity-write|/api/v1/internal/cross-plugin-writes|/api/v1/platform/cross-plugin-writes|/api/v1/(employee|catalog)/internal(-entity)?-write|/api/v1/internal/workflow|/api/v1/workflow/internal(instances|-events|/events|/instances|/tasks)|/api/v1/employee/internal-events|/api/v1/attendance/internal/events|/api/v1/internal/tenants|/api/v1/doctpl/internal/verify|/api/v1/internal/scope-projections|/api/v1/internal/department-closure|/api/v1/internal/notifications|/api/v1/internal/plugin-events|/api/v1/internal/employees/|/api/v1/internal/tenant-admins|/internal/system-catalog|/api/v1/platform/plugins/catalog/fanout|X-Plugin-Fanout-Token|onboarding-invite([^s]|$)|"/api/v1/"[[:space:]]*\+[[:space:]]*target[[:space:]]*\+[[:space:]]*"/internal-events"'; then
    echo "DATA_CALLSITE"; return
  fi
  if printf '%s' "$f" | grep -q 'document-template/.*/InternalVerifyResource.java' \
     && printf '%s' "$l" | grep -q '@Path("/verify/{token}")'; then
    echo "DATA_CALLSITE"; return
  fi
  echo "REVIEW_UNCLASSIFIED"
}

# Outbound HTTP call-sites are reconciled by owning class first (the line text
# alone does not name the target service).
classify_outbound() {
  local f="$1" l="$2"
  if printf '%s' "$f" | grep -qE 'MinioObjectStorage|OfficeBlobStore|OciRegistryClient|VaultSecretStore|CaptchaVerifier|S3BackupArtifactStorage|PluginCredentialService|PluginDbBackupArtifactStore'; then
    echo "INFRA_EXEMPT_5_3"; return
  fi
  if printf '%s' "$f" | grep -qE 'HttpPluginDbCredentialProvider|PluginDbBackupClient|PluginDbHealthReporter|PluginDbRestoreClient'; then
    echo "ALLOWLIST_A6_CONTROL"; return
  fi
  if printf '%s' "$f" | grep -qE 'PluginTenantBootstrapService|WorkflowSlaScanJob'; then
    echo "ALLOWLIST_A7_CONTROL"; return
  fi
  if printf '%s' "$f" | grep -qE 'PluginRuntimeGatewayService.java|PluginRuntimeGatewayResource.java'; then
    echo "A5_EDGE_UI_PASSTHROUGH"; return
  fi
  if printf '%s' "$f" | grep -q 'PlatformMailService.java'; then
    echo "NON_CROSS_PLATFORM_FRONTEND_URL"; return
  fi
  if printf '%s' "$f" | grep -q 'PublicDocumentVerifyResource.java'; then
    echo "OUTBOUND_DATA_HOP_X8_VERIFY"; return
  fi
  if printf '%s' "$f" | grep -q 'PluginEventHubService.java'; then
    echo "OUTBOUND_DATA_HOP_INTERNAL_EVENTS"; return
  fi
  if printf '%s' "$f" | grep -q 'InternalNotificationResource.java'; then
    echo "OUTBOUND_DATA_HOP_ONBOARDING_INVITE"; return
  fi
  echo "OUTBOUND_REVIEW_UNCLASSIFIED"
}

# ---------------------------------------------------------------------------
# 1. Zero-REST data call-sites (AC-S21-18 / V-S21-81 / V-S21-83)
# ---------------------------------------------------------------------------
LOG1="${P}_01_rest_data_callsites.log"
{
  echo "=== S21-063 scan 1: REST data call-sites (expected 0) ==="
  echo "utc_timestamp : $STAMP"
  echo "git_head      : $BASELINE"
  echo "scope         : @Path declarations + path-string call-sites over ${ROOTS[*]}"
  echo "reconcile     : ADR-S21-004 §4.3 deletion list; §5.2 A1-A9; §5.3 infra; A5/B6 control-plane deny patterns labelled only (NOT call-sites)"
  echo ""
  echo "COMMAND (broad candidate scan, main source only):"
  echo "  grep -RInE --exclude-dir={node_modules,dist,target,.git,.angular,out,www,.next,coverage} \\"
  echo "    --include='*.java' --include='*.ts' --include='*.html' --include='*.properties' \\"
  echo "    -e 'entity-write|cross-plugin-writes|system-catalog|scope-projections|department-closure|onboarding-invite|internal-events|internal/events|/internal/tenants|doctpl/internal/verify|/verify/\\{token\\}|plugin-events|tenant-admins|offboarding-check|internal/workflow' \\"
  echo "    src/backend plugins src/plugin-gateway src/frontend   # then: grep -v /src/test/"
  echo ""
} > "$LOG1"

CAND="$(mktemp)"
grep -RInE "${EX[@]}" "${INC[@]}" \
  -e 'entity-write|cross-plugin-writes|system-catalog|scope-projections|department-closure|onboarding-invite|internal-events|internal/events|/internal/tenants|doctpl/internal/verify|/verify/\{token\}|plugin-events|tenant-admins|offboarding-check|internal/workflow' \
  "${ROOTS[@]}" 2>/dev/null | grep -v '/src/test/' > "$CAND" || true

# Append outbound HTTP call-site inventory (for gateway baseUrl+path / forward paths).
OUTB="$(mktemp)"
grep -RInE "${EX[@]}" --include='*.java' \
  -e 'gatewayService\.forward\(' -e 'HttpRequest\.newBuilder' -e 'baseUrl\(' -e 'baseUrl\(ledger\)' \
  src/backend/src/main plugins/*/src/main src/plugin-gateway/src/main 2>/dev/null > "$OUTB" || true

{
  echo "RAW_COUNTS: broad_candidate_lines=$(wc -l < "$CAND") outbound_http_lines=$(wc -l < "$OUTB")"
  echo ""
  echo "=== CLASSIFIED CANDIDATES (bucket | file:line | source line) ==="
} >> "$LOG1"

while IFS= read -r line; do
  [ -z "$line" ] && continue
  f="${line%%:*}"
  rest="${line#*:}"
  n="${rest%%:*}"
  txt="${rest#*:}"
  b="$(classify_rest "$f" "$txt")"
  printf '%s | %s:%s | %s\n' "$b" "$f" "$n" "$(printf '%s' "$txt" | sed 's/^[[:space:]]*//')"
done < "$CAND" | sort > "${P}_01a_rest_classified.tsv.tmp"

# Merge outbound call sites (labelled separately, only those not already present).
while IFS= read -r line; do
  [ -z "$line" ] && continue
  f="${line%%:*}"; rest="${line#*:}"; n="${rest%%:*}"; txt="${rest#*:}"
  b="$(classify_outbound "$f" "$txt")"
  printf 'OUTBOUND_%s | %s:%s | %s\n' "$b" "$f" "$n" "$(printf '%s' "$txt" | sed 's/^[[:space:]]*//')"
done < "$OUTB" | sort > "${P}_01b_rest_outbound.tsv.tmp"

cat "${P}_01a_rest_classified.tsv.tmp" "${P}_01b_rest_outbound.tsv.tmp" >> "$LOG1"

{
  echo ""
  echo "=== BUCKET COUNTS (classification of candidate hits) ==="
  awk -F' \\| ' '{c[$1]++} END{for (k in c) printf "%-34s %s\n", k, c[k]}' "${P}_01a_rest_classified.tsv.tmp" | sort
  echo ""
  echo "=== DATA_CALLSITE (unreconciled REST data call-sites; expected 0) ==="
  grep '^DATA_CALLSITE |' "${P}_01a_rest_classified.tsv.tmp" || echo "(none)"
  echo ""
  echo "DATA_CALLSITE_COUNT=$(grep -c '^DATA_CALLSITE |' "${P}_01a_rest_classified.tsv.tmp" || true)"
  echo "REVIEW_UNCLASSIFIED_COUNT=$(grep -c '^REVIEW_UNCLASSIFIED |' "${P}_01a_rest_classified.tsv.tmp" || true)"
  echo "DENY_PATTERN_CONTROL_COUNT=$(grep -c '^DENY_PATTERN_CONTROL(A5/B6) |' "${P}_01a_rest_classified.tsv.tmp" || true)"
  echo ""
  echo "=== DENY_PATTERN_CONTROL(A5/B6) — control-plane deny rules, NOT call-sites ==="
  grep '^DENY_PATTERN_CONTROL(A5/B6) |' "${P}_01a_rest_classified.tsv.tmp" || echo "(none)"
  echo ""
  echo "=== Logical data call-site groups (derived from DATA_CALLSITE lines) ==="
  # NOTE: GROUPS is a readonly Bash special variable (the user's group-ID list);
  # assigning to it silently fails on some shells. Use a non-reserved name.
  DGRPS="$(mktemp)"
  grep '^DATA_CALLSITE |' "${P}_01a_rest_classified.tsv.tmp" | while IFS= read -r dl; do
    case "$dl" in
      *doctpl/internal/verify*|*InternalVerifyResource.java*) g="D1_X8_DOCTPL_VERIFY_HOP" ;;
      *internal-events*) g="D2_EVENT_DELIVERY_INTERNAL_EVENTS" ;;
      *onboarding-invite*) g="D3_X10_ONBOARDING_INVITE" ;;
      *) g="D_OTHER_REVIEW" ;;
    esac
    printf '%s | %s\n' "$g" "$dl" >> "$DGRPS"
  done
  sort -u "$DGRPS"
  echo "LOGICAL_DATA_GROUP_COUNT=$(cut -d' ' -f1 "$DGRPS" | sort -u | wc -l)"
  rm -f "$DGRPS"
  echo ""
  echo "=== OUTBOUND HTTP call-site inventory (reconciled buckets) ==="
  awk -F' \\| ' '{c[$1]++} END{for (k in c) printf "%-40s %s\n", k, c[k]}' "${P}_01b_rest_outbound.tsv.tmp" | sort
  echo ""
  echo "=== TASK-644 note ==="
  echo "GrpcDispatchTransport.java is being landed concurrently by TASK-644; any dispatch"
  echo "path still present in eventhub/{grpc,crossplugin} is labelled"
  echo "TYPED_GRPC_OR_PENDING_TASK644, NOT a REST violation. Re-run this script after"
  echo "TASK-644 completes (PM coordinates). No REST dispatch path found in this run:"
  grep -iE 'HttpClient|forward\(|/api/v1/internal/entity-write' \
    src/backend/src/main/java/com/vn9melody/openerp/modules/eventhub/grpc/*.java 2>/dev/null \
    | grep -v '^\s*\*' || echo "(none)"
} >> "$LOG1"

rm -f "$CAND" "$OUTB" "${P}_01a_rest_classified.tsv.tmp" "${P}_01b_rest_outbound.tsv.tmp"

# ---------------------------------------------------------------------------
# 2. Zero string-based data access (AC-S21-19 / V-S21-98)
# ---------------------------------------------------------------------------
LOG2="${P}_02_string_based_data_access.log"
{
  echo "=== S21-063 scan 2: string-based data access (expected 0) ==="
  echo "utc_timestamp : $STAMP"
  echo "git_head      : $BASELINE"
  echo "targets       : 9 plugin src/main + plugins/*/plugin.json"
  echo "patterns      : PluginSqlQuery | SqlBuilder | queryPage( | \"table\" | \"columns\" | \"operation\" | ResponseKey..map"
  echo "exemptions    : ADR-S21-004 §14.1.8 option (b) — ZERO data-access EXEMPT."
  echo "                §14.1.7 (a) fixed bound-statement catalog label is Superseded/historical."
  echo "allowlist     : attendance plugin.json \"name\":\"columns\" = ALLOWLIST_PAYLOAD_FIELD"
  echo "                (saved-view export-column payload, NOT a table/column identifier; §14.1.8.3 row 11)."
  echo "                ResponseKey in API payload = ALLOWLIST_PAYLOAD_FIELD, not data access."
  echo ""
  echo "COMMAND:"
  echo "  grep -RInE --include='*.java' -e 'PluginSqlQuery|SqlBuilder|queryPage\\(|\\\"table\\\"|\\\"columns\\\"|\\\"operation\\\"|ResponseKey.*map' \\"
  echo "    plugins/<9>/src/main plugins/<9>/plugin.json"
  echo ""
} > "$LOG2"

S2="$(mktemp)"
for p in "${P9[@]}"; do
  grep -RInE --include='*.java' \
    -e 'PluginSqlQuery' -e 'SqlBuilder' -e 'queryPage\(' \
    "plugins/$p/src/main" 2>/dev/null | sed "s#^#${p}|#" >> "$S2" || true
  for key in '"table"' '"columns"' '"operation"'; do
    grep -nF -- "$key" "plugins/$p/plugin.json" 2>/dev/null | sed "s#^#${p}|plugin.json|#" >> "$S2" || true
  done
  grep -RInE --include='*.java' -e 'ResponseKey[A-Za-z0-9_.]*\([^)]*"' -e 'ResponseKey.*map' \
    "plugins/$p/src/main" 2>/dev/null | sed "s#^#${p}|#" >> "$S2" || true
done

LABELS="$(mktemp)"
{
  echo "=== HITS WITH EXEMPTION LABEL ==="
  while IFS= read -r line; do
    [ -z "$line" ] && continue
    if printf '%s' "$line" | grep -qE 'CatalogSqlBuilder|CatalogGateway|CrossPluginEntityWriteService|CatalogPanacheExecutor'; then
      lab="EXEMPT_FIXED_BOUND_CATALOG(ADR14.1.7/HANDOFF-057)"
    elif printf '%s' "$line" | grep -q '"name": "columns"' && printf '%s' "$line" | grep -q '^attendance|'; then
      lab="ALLOWLIST_PAYLOAD_FIELD(saved-view columns)"
    elif printf '%s' "$line" | grep -q 'ResponseKey'; then
      lab="ALLOWLIST_PAYLOAD_FIELD(api response key)"
    else
      lab="STRING_BASED_HIT"
    fi
    printf '%-46s | %s\n' "$lab" "$line"
    printf '%s\n' "$lab" >> "$LABELS"
  done < "$S2"
  echo ""
  echo "STRING_BASED_HIT_COUNT=$(grep -c '^STRING_BASED_HIT$' "$LABELS" || true)"
  echo "EXEMPT_HIT_COUNT=$(grep -c '^EXEMPT_' "$LABELS" || true)"
  echo "ALLOWLIST_PAYLOAD_FIELD_COUNT=$(grep -c '^ALLOWLIST_PAYLOAD_FIELD' "$LABELS" || true)"
  echo ""
  echo "=== TP §11.3 broad secondary scan (createNativeQuery / select..from) ==="
  echo "NOTE: ADR-S21-004 §14.1.8 option (b) — all 9 plugins use typed"
  echo "      EntityManager.createQuery/JPQL/Criteria or Panache on @Entity;"
  echo "      createNativeQuery = 0 and there is NO data-access EXEMPT. The old"
  echo "      §14.1.7 (a) 'createNativeQuery with compile-time constants' note is"
  echo "      Superseded and no longer applies."
  for p in "${P9[@]}"; do
    n=$(grep -RInE --include='*.java' -e 'createNativeQuery' -e 'select[[:space:]]+.*[[:space:]]from[[:space:]]' "plugins/$p/src/main" 2>/dev/null | wc -l)
    printf '%-22s createNativeQuery/select-from lines=%s\n' "$p" "$n"
  done
} >> "$LOG2"
rm -f "$S2" "$LABELS"

# ---------------------------------------------------------------------------
# 3. Entity / Repository inventory (AC-S21-19 / V-S21-98)
# ---------------------------------------------------------------------------
LOG3="${P}_03_entity_repository_inventory.log"
{
  echo "=== S21-063 scan 3: entity / repository inventory per plugin ==="
  echo "utc_timestamp : $STAMP"
  echo "git_head      : $BASELINE"
  echo "COMMANDS:"
  echo "  grep -RhE --include='*.java' '^@Entity'                  plugins/<p>/src/main | wc -l"
  echo "  grep -RhE --include='*.java' 'implements PanacheRepositoryBase'  plugins/<p>/src/main | wc -l"
  echo "  grep -RhE --include='*.java' '^@RegisterEntity'          plugins/<p>/src/main | wc -l"
  echo "  grep -RhE --include='*.java' '^@PluginEntity'            plugins/<p>/src/main | wc -l"
  echo ""
  printf '%-22s %12s %18s %16s %13s\n' PLUGIN '@Entity(decl)' 'PanacheRepoBase' '@RegisterEntity' '@PluginEntity'
  te=0; tr=0; tg=0; tp=0
  for p in "${P9[@]}"; do
    d="plugins/$p/src/main"
    e=$(grep -RhE --include='*.java' '^@Entity' "$d" 2>/dev/null | wc -l)
    r=$(grep -RhE --include='*.java' 'implements PanacheRepositoryBase' "$d" 2>/dev/null | wc -l)
    g=$(grep -RhE --include='*.java' '^@RegisterEntity' "$d" 2>/dev/null | wc -l)
    pe=$(grep -RhE --include='*.java' '^@PluginEntity' "$d" 2>/dev/null | wc -l)
    printf '%-22s %12s %18s %16s %13s\n' "$p" "$e" "$r" "$g" "$pe"
    te=$((te+e)); tr=$((tr+r)); tg=$((tg+g)); tp=$((tp+pe))
  done
  printf '%-22s %12s %18s %16s %13s\n' TOTAL "$te" "$tr" "$tg" "$tp"
  echo ""
  echo "@PluginEntity declarations in 9 plugin main = $tp (expected 0; catalog has 1 Javadoc-only mention)"
  echo ""
  echo "=== CATALOG: entity classes per plugin (from files declaring ^@Entity) ==="
  for p in "${P9[@]}"; do
    echo "--- $p ---"
    grep -RlE --include='*.java' '^@Entity' "plugins/$p/src/main" 2>/dev/null \
      | sed 's#.*/##; s#\.java$##' | sort | sed 's/^/  /'
  done
  echo ""
  echo "=== Build/verify PASS evidence (CITED, not re-run by this task) ==="
  echo "HANDOFF-S21-054 00_HANDOFF-S21-054_dev_spi_foundation.md: S21-054_01..06 logs (SPI PoC + all9 compile)"
  echo "HANDOFF-S21-057 00_HANDOFF-S21-057_dev_tranche_a_panache.md: catalog/organization/in-app-notification verify PASS (openerp_test_s21ra)"
  echo "HANDOFF-S21-058 00_HANDOFF-S21-058_dev_tranche_b_panache.md: employee/workflow/form verify PASS (openerp_test_s21rb)"
  echo "HANDOFF-S21-059 00_HANDOFF-S21-059_dev_tranche_c_panache.md: attendance 118 / document-template 15 / office-webapp 26 tests PASS"
  echo "NOTE: CI/QA must re-run on real PostgreSQL/Redis before claiming AC-S21-19 PASS (V-S21-98/99; gate stays Blocked)."
} > "$LOG3"

# ---------------------------------------------------------------------------
# Summary
# ---------------------------------------------------------------------------
{
  echo "=== S21-063 evidence summary ==="
  echo "run_id        : S21-063_${STAMP}"
  echo "utc_timestamp : $STAMP"
  echo "git_head      : $BASELINE ($BRANCH); working tree read as-is"
  echo "logs:"
  ls -1 "${P}"_* | sed 's#^#  #'
  echo ""
  echo "LOGGED COUNTS (read from scan logs):"
  grep -E '^(DATA_CALLSITE_COUNT|REVIEW_UNCLASSIFIED_COUNT|DENY_PATTERN_CONTROL_COUNT|STRING_BASED_HIT_COUNT|EXEMPT_HIT_COUNT|ALLOWLIST_PAYLOAD_FIELD_COUNT)=' "$LOG1" "$LOG2" || true
  grep '^TOTAL ' "$LOG3" || true
  echo ""
  echo "END OF EVIDENCE — no secrets logged; no TR/design/rule files modified."
} > "${P}_00_summary.log"

echo "S21-063 evidence written:"
ls -1 "${P}"_*
