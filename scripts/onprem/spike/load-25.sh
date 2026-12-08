#!/usr/bin/env bash
# Spike S5 load probe: 25 concurrent sessions for N seconds against the
# in-process catalog API. The token is read from SPIKE_TOKEN; nothing is
# printed. Usage: load-25.sh <base-url> <tenant> <user> <seconds> <out.csv>
set -u
BASE="$1"; TENANT="$2"; USER="$3"; SECONDS_TO_RUN="${4:-60}"; OUT="$5"
: "${SPIKE_TOKEN:?SPIKE_TOKEN must be set}"
: > "$OUT"
worker() {
  local deadline=$(( $(date +%s) + SECONDS_TO_RUN ))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    code=$(curl -s --max-time 10 -o /dev/null -w '%{http_code}' \
      -H "Authorization: Bearer $SPIKE_TOKEN" \
      -H "X-Tenant-Id: $TENANT" -H "X-User-Id: $USER" \
      -H "X-User-Permissions: catalog:item:read" \
      "$BASE/api/v1/plugins/runtime/catalog/api/v1/catalog/types")
    echo "$code" >> "$OUT"
  done
}
export -f worker
export BASE TENANT USER SECONDS_TO_RUN OUT SPIKE_TOKEN
for _ in $(seq 1 25); do worker & done
wait
echo "requests=$(wc -l < "$OUT")"
echo "status_counts:"; sort "$OUT" | uniq -c
