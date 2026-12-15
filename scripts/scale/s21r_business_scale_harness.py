#!/usr/bin/env python3
"""TASK-648 / AC-S21-20 scale proof round 2 — REAL business path, concurrent client.

Fixes the TASK-642 mistake (subprocess-per-request against /q/health): this
harness drives an authenticated, tenant-scoped Core business read+write
(`GET/POST /api/v1/core/sample-records`) through the same request-scoped tenant
context, datasource resolver, pool and RLS path a real catalog/form write uses.

Client is a fixed-size `ThreadPoolExecutor` with per-worker persistent
`http.client` connections (keep-alive) — zero subprocess per request. The same
concurrency is applied at N=1,2,4 so a rising aggregate throughput proves
backend-replica scale-out rather than client-side throughput.

Every step logs PASS / FAIL / NOT RUN with the real command, UTC timestamp and
measured numbers. Nothing is fabricated; thresholds stay PROPOSED O-R21-05.
"""
from __future__ import annotations

import argparse
import collections
import concurrent.futures
import datetime as dt
import http.client
import json
import math
import re
import shlex
import shutil
import statistics
import subprocess
import sys
import time
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DEFAULT_EVIDENCE = REPO / "docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs"
SERVICE = "backend-scale"
TARGETS = (1, 2, 4)  # PROPOSED pending O-R21-05
PRIVKEY = REPO / "src/backend/src/main/resources/privateKey.pem"
MINT = REPO / "scripts/scale/s21r_mint_jwt.mjs"
SEED = REPO / "scripts/scale/s21r_business_seed.sql"
GREP = REPO / "scripts/qa/s21/s21_grep_evidence.sh"
DB = "openerp_test_s21rscale"
# S21-074: scale-only pgbouncer config (64-server pool for 4 JVMs x 16 conns).
COMPOSE_FILES = ("-f docker-compose.yml "
                 "-f scripts/scale/docker-compose.scale21r.yml")
TENANTS = {
    "A": ("aaaaaaaa-1111-4111-8111-111111111111",
          "00000000-0000-0000-0000-00000000a001", "s21-scale-a@openerp.local"),
    "B": ("bbbbbbbb-2222-4222-8222-222222222222",
          "00000000-0000-0000-0000-00000000b001", "s21-scale-b@openerp.local"),
}
# S21-078: separate read sessions. A POST sets a 2s read-your-writes marker for
# its (tenant, user); with only 2 writer users the marker is permanently live and
# every GET would fail-closed to the primary (no replica offload to measure).
# GETs use a distinct authenticated user per tenant so the replica route is real.
READERS = {
    "A": ("aaaaaaaa-1111-4111-8111-111111111111",
          "00000000-0000-0000-0000-00000000a002", "s21-scale-a-reader@openerp.local"),
    "B": ("bbbbbbbb-2222-4222-8222-222222222222",
          "00000000-0000-0000-0000-00000000b002", "s21-scale-b-reader@openerp.local"),
}


def stamp() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


class Evidence:
    def __init__(self, directory: Path, prefix: str) -> None:
        self.directory = directory
        self.prefix = prefix
        directory.mkdir(parents=True, exist_ok=True)
        self.main = directory / f"{prefix}_business_harness.log"
        self.main.write_text(
            "# TASK-648 business-path scale harness\n"
            f"start_utc={stamp()}\nbaseline=931df4fd + working tree\n"
            "path=GET/POST /api/v1/core/sample-records (authenticated, tenant-scoped, PG)\n"
            "client=ThreadPoolExecutor + persistent http.client keep-alive (no subprocess/request)\n"
            "thresholds=PROPOSED_PENDING_O-R21-05\n", encoding="utf-8")
        self.records: list[dict] = []

    def log(self, step: str, status: str, command: str, detail: str = "") -> None:
        line = f"[{stamp()}] {status:7s} {step}\n  command: {command}\n"
        if detail:
            line += "  detail: " + detail.replace("\n", "\n  detail: ") + "\n"
        with self.main.open("a", encoding="utf-8") as h:
            h.write(line)
        self.records.append({"at": stamp(), "step": step, "status": status,
                             "command": command, "detail": detail})
        print(line, end="")

    def write_json(self) -> Path:
        path = self.directory / f"{self.prefix}_business_harness_result.json"
        path.write_text(json.dumps({"generated_at": stamp(),
                                    "thresholds_status": "PROPOSED_PENDING_O-R21-05",
                                    "records": self.records}, indent=2, ensure_ascii=False),
                        encoding="utf-8")
        return path


def run(command: str, cwd: Path | None = None, timeout: int = 300,
        stdin_text: str | None = None) -> tuple[int, str]:
    try:
        p = subprocess.run(shlex.split(command), cwd=str(cwd or REPO),
                           capture_output=True, text=True, timeout=timeout,
                           input=stdin_text)
        return p.returncode, (p.stdout or "") + (p.stderr or "")
    except (subprocess.TimeoutExpired, OSError, ValueError) as exc:
        return 124, f"EXECUTION FAILED after {timeout}s: {exc}"


def preflight(ev: Evidence) -> bool:
    for binary in ("docker", "node", "curl", "bash"):
        if not shutil.which(binary):
            ev.log("preflight", "NOT RUN", f"command -v {binary}", "binary missing")
            return False
    code, out = run("docker ps --format '{{.Names}}'")
    names = set(out.split()) if code == 0 else set()
    missing = {"openerp-postgres-primary", "openerp-redis", "openerp-kafka"} - names
    ev.log("preflight.infra", "NOT RUN" if missing else "PASS", "docker ps",
           "missing=" + ",".join(sorted(missing)) if missing else "postgres/redis/kafka up")
    if missing:
        return False
    for tag, (tenant_id, user_id, email) in TENANTS.items():
        cmd = (f'node "{MINT}" "{PRIVKEY}" {tenant_id} {user_id} {email}')
        code, out = run(cmd, timeout=30)
        ev.log(f"preflight.jwt.{tag}", "PASS" if code == 0 and out.count(".") == 2 else "NOT RUN",
               f"node s21r_mint_jwt.mjs .../privateKey.pem {tenant_id} {user_id} <email>",
               f"minted_bytes={len(out.strip())}")
        TENANTS[tag] = (tenant_id, user_id, email, out.strip())
    for tag, (tenant_id, user_id, email) in READERS.items():
        cmd = (f'node "{MINT}" "{PRIVKEY}" {tenant_id} {user_id} {email}')
        code, out = run(cmd, timeout=30)
        ev.log(f"preflight.jwt.reader.{tag}", "PASS" if code == 0 and out.count(".") == 2 else "NOT RUN",
               f"node s21r_mint_jwt.mjs .../privateKey.pem {tenant_id} {user_id} <reader-email>",
               f"minted_bytes={len(out.strip())}")
        READERS[tag] = (tenant_id, user_id, email, out.strip())
    ready = all(len(v) == 4 and v[3].count(".") == 2
                for v in list(TENANTS.values()) + list(READERS.values()))
    if not ready:
        ev.log("preflight.jwt", "NOT RUN", "mint writer+reader JWTs", "one or more tokens missing")
    return ready


def seed_and_verify_replica(ev: Evidence) -> bool:
    """Seed the REAL primary, then wait for the physical streaming replica to
    replay the marker rows. Without this, a read-replica route would return an
    empty/stale set and any cross-tenant assertion would be meaningless."""
    cmd = f"docker exec -i openerp-postgres-primary psql -U openerp -d {DB}"
    code, out = run(cmd, timeout=120, stdin_text=SEED.read_text(encoding="utf-8"))
    ev.log("seed.primary", "PASS" if code == 0 else "NOT RUN",
           f"docker exec -i openerp-postgres-primary psql -U openerp -d {DB} < "
           "scripts/scale/s21r_business_seed.sql", out.strip()[:600])
    if code != 0:
        return False
    # idempotent seed: 5 A + 5 B marker rows minimum.
    q = ("select count(*) from core_sample_records "
         "where title like 'S21-073-%-seed-%'")
    replica_cmd = (f"docker exec openerp-postgres-replica psql -U openerp -d {DB} "
                   f'-tAc "{q}"')
    deadline = time.monotonic() + 60
    count = 0
    while time.monotonic() < deadline:
        code, out = run(replica_cmd, timeout=30)
        if code == 0 and out.strip().isdigit():
            count = int(out.strip())
            if count >= 10:
                break
        time.sleep(2)
    ok = count >= 10
    ev.log("seed.replica_replay", "PASS" if ok else "NOT RUN", replica_cmd,
           f"replica marker rows={count} (expect >=10); physical replica replay verified")
    return ok


def compose_up(ev: Evidence, n: int, force: bool) -> bool:
    flag = " --force-recreate" if force else ""
    # S21-074: start PgBouncer alongside the scale replicas so the write DS
    # (jdbc:postgresql://pgbouncer:6432/...) has a live session pool.
    cmd = (f"docker compose --profile scale --profile kafka --profile pgbouncer "
           f"{COMPOSE_FILES} up -d{flag} --scale {SERVICE}={n} {SERVICE} pgbouncer")
    code, out = run(cmd, timeout=600)
    ev.log(f"compose.up.{n}", "PASS" if code == 0 else "NOT RUN", cmd, out.strip()[:1500])
    return code == 0


def discover_ports(ev: Evidence, n: int) -> list[int]:
    code, out = run(f"docker ps --filter name={SERVICE} --format '{{{{.Ports}}}}'", timeout=60)
    ports = sorted({int(p) for p in re.findall(r"0\.0\.0\.0:(\d+)->8080", out)})
    ev.log(f"ports.{n}", "PASS" if len(ports) >= n else "NOT RUN", "docker ps --filter name=backend-scale",
           f"published={ports} expected>={n}")
    return ports


def wait_ready(ev: Evidence, n: int, ports: list[int], timeout: int = 300) -> bool:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        if len(ports) >= n:
            states = []
            for port in ports[:n]:
                conn = http.client.HTTPConnection("127.0.0.1", port, timeout=4)
                try:
                    conn.request("GET", "/q/health")
                    states.append(conn.getresponse().status == 200)
                except Exception:
                    states.append(False)
                finally:
                    conn.close()
            if states and all(states):
                ev.log(f"readiness.{n}", "PASS", "GET /q/health on all replica ports",
                       f"ports={ports[:n]} all 200")
                return True
        time.sleep(4)
        ports = discover_ports(ev, n)
    ev.log(f"readiness.{n}", "NOT RUN", "GET /q/health on all replica ports",
           f"timeout after {timeout}s; no load measured")
    return False


def wait_lag_sample(ev: Evidence, n: int, timeout: int = 90) -> bool:
    """Steady-state gate: a fresh lag sample must exist before measuring.

    A newly created JVM starts its lag probe asynchronously; until the first
    sample lands, routeDecision() correctly fails closed with HARD_ERROR
    (lag_sample_missing) and GET returns 503. That is AC-S21-10 behaviour and
    is pinned by tests, so the harness must not measure during the bootstrap
    window. Waiting here documents the real gate instead of hiding errors.
    """
    cmd = ('docker exec openerp-redis redis-cli -a openerp_redis_password '
           '--no-auth-warning -n 2 get db:replica-lag:shared')
    deadline = time.monotonic() + timeout
    sample = ""
    while time.monotonic() < deadline:
        code, out = run(cmd, timeout=15)
        if code == 0 and out.strip().startswith("v1|"):
            sample = out.strip()
            break
        time.sleep(1)
    ok = bool(sample)
    ev.log(f"lag_sample_gate.{n}", "PASS" if ok else "NOT RUN", cmd,
           f"fresh sample={sample[:120] if ok else 'absent after ' + str(timeout) + 's'}; "
           "fail-closed bootstrap window excluded from measurement")
    return ok


def percentile(ordered: list[float], q: float) -> float:
    if not ordered:
        return 0.0
    return ordered[min(len(ordered) - 1, math.ceil(q * len(ordered)) - 1)]


def worker(worker_id: int, port: int, count: int, tokens: dict, readers: dict, tag_seq: int,
           warmup: int) -> list[dict]:
    """One thread, one persistent connection, `count` business requests."""
    results: list[dict] = []
    conn = http.client.HTTPConnection("127.0.0.1", port, timeout=15)

    def do_one(idx: int, warmup: bool) -> None:
        nonlocal conn
        tag = "A" if (tag_seq + idx) % 2 == 0 else "B"
        is_write = (tag_seq + idx) % 5 == 0  # 20% real DB writes, 80% reads
        # GETs use the reader session (no ryw marker); POSTs use the writer session.
        token = (tokens if is_write else readers)[tag][3]
        if is_write:
            method = "POST"
            path = "/api/v1/core/sample-records"
            body = json.dumps({"title": f"S21-073-{tag}-write-{tag_seq}-{idx}",
                               "amount": 1.25, "status": "ACTIVE"})
            headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json",
                       "Content-Length": str(len(body))}
        else:
            method = "GET"
            path = "/api/v1/core/sample-records?page=0&size=20"
            body = None
            headers = {"Authorization": f"Bearer {token}"}
        t0 = time.perf_counter()
        status, payload, err = 0, "", ""
        for attempt in (0, 1):
            try:
                conn.request(method, path, body=body, headers=headers)
                resp = conn.getresponse()
                status = resp.status
                payload = resp.read().decode("utf-8", "replace")
                break
            except Exception as exc:  # reconnect once on a dropped keep-alive
                err = str(exc)[:120]
                try:
                    conn.close()
                except Exception:
                    pass
                conn = http.client.HTTPConnection("127.0.0.1", port, timeout=15)
        latency_ms = round((time.perf_counter() - t0) * 1000, 3)
        if warmup:
            return
        ok = status == 200 or status == 201
        leak = 0
        if ok and not is_write:
            try:
                items = json.loads(payload).get("data", {}).get("items", [])
                wrong = [i.get("title") for i in items
                         if not str(i.get("title", "")).startswith(f"S21-073-{tag}-")]
                leak = len(wrong)
            except Exception:
                err = (err + " json-parse-failed").strip()
                ok = False
        results.append({"tag": tag, "write": is_write, "status": status,
                        "latency_ms": latency_ms, "ok": ok, "leak": leak, "err": err})

    # warmup (not measured) then measured requests
    for i in range(warmup):
        do_one(i, warmup=True)
    for i in range(count):
        do_one(1000 + i, warmup=False)
    conn.close()
    return results


def pg_scalar(container: str, column: str) -> int | None:
    """Committed-transaction counter on a real PG node (read-side proof)."""
    q = f"SELECT {column} FROM pg_stat_database WHERE datname='{DB}'"
    cmd = f'docker exec {container} psql -U openerp -d {DB} -tAc "{q}"'
    code, out = run(cmd, timeout=30)
    return int(out.strip()) if code == 0 and out.strip().isdigit() else None


def load(ev: Evidence, n: int, ports: list[int], requests: int, concurrency: int,
         tokens: dict, readers: dict, warmup: int) -> dict | None:
    if len(ports) < n:
        ev.log(f"load.{n}", "NOT RUN", "port discovery", f"need {n} ports, got {ports}")
        return None
    per_worker = max(1, math.ceil(requests / concurrency))
    total = per_worker * concurrency
    replica_before = pg_scalar("openerp-postgres-replica", "xact_commit")
    primary_before = pg_scalar("openerp-postgres-primary", "xact_commit")
    start = time.perf_counter()
    all_results: list[dict] = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=concurrency) as pool:
        futures = [pool.submit(worker, w, ports[w % n], per_worker, tokens, readers, w * 7, warmup)
                   for w in range(concurrency)]
        for fut in concurrent.futures.as_completed(futures):
            try:
                all_results.extend(fut.result())
            except Exception as exc:
                ev.log(f"load.{n}.worker", "FAIL", "worker future", str(exc)[:200])
    elapsed = max(time.perf_counter() - start, 1e-9)
    if not all_results:
        ev.log(f"load.{n}", "NOT RUN", "concurrent load", "no results collected")
        return None
    lat = sorted(r["latency_ms"] for r in all_results if r["ok"])
    errors = sum(1 for r in all_results if not r["ok"])
    leaks = sum(r["leak"] for r in all_results)
    writes = sum(1 for r in all_results if r["write"])
    writes_ok = sum(1 for r in all_results if r["write"] and r["ok"])
    by_status = dict(collections.Counter(r["status"] for r in all_results))
    metrics = {
        "replicas": n, "concurrency": concurrency, "requests": len(all_results),
        "reads": len(all_results) - writes, "writes": writes, "writes_ok": writes_ok,
        "success": len(lat), "errors": errors,
        "error_rate": round(errors / len(all_results), 4),
        "throughput_rps": round(len(lat) / elapsed, 2),
        "wall_s": round(elapsed, 3),
        "p50_ms": round(percentile(lat, 0.50), 2),
        "p95_ms": round(percentile(lat, 0.95), 2),
        "p99_ms": round(percentile(lat, 0.99), 2),
        "max_ms": round(lat[-1], 2) if lat else 0,
        "cross_tenant_leak_rows": leaks,
        "reconnect_or_parse_errors": sum(1 for r in all_results if r["err"]),
        "status_counts": {str(k): v for k, v in by_status.items()},
        "ports": ports[:n],
        "path": "GET/POST /api/v1/core/sample-records",
    }
    ev.log(f"load.{n}", "PASS" if errors == 0 and leaks == 0 else "FAIL",
           f"ThreadPoolExecutor({concurrency}) x {per_worker} req/worker, "
           f"round-robin ports {ports[:n]}",
           json.dumps(metrics, ensure_ascii=False))
    replica_after = pg_scalar("openerp-postgres-replica", "xact_commit")
    primary_after = pg_scalar("openerp-postgres-primary", "xact_commit")
    if None not in (replica_before, replica_after, primary_before, primary_after):
        ev.log(f"db_activity.N{n}",
               "PASS" if replica_after > replica_before else "REVIEW",
               "docker exec <pg replica|primary> psql -tAc 'SELECT xact_commit FROM pg_stat_database'",
               f"replica_delta={replica_after - replica_before} "
               f"primary_delta={primary_after - primary_before}; "
               "replica delta includes the 1s probe baseline, read commits counted here")
    out = ev.directory / f"{ev.prefix}_business_N{n}.json"
    out.write_text(json.dumps(metrics, indent=2, ensure_ascii=False), encoding="utf-8")
    return metrics


def rest_grep(ev: Evidence) -> None:
    """Run the canonical s21_grep_evidence.sh in a temp dir; record only its
    classified DATA_CALLSITE count into this S21-073 evidence file."""
    tmp = ev.directory / f"{ev.prefix}_greptmp"
    tmp.mkdir(parents=True, exist_ok=True)
    # Use the Git-Bash absolute path: bare `bash` resolves to the WSL relay on
    # this host and fails with execvpe(/bin/bash) No such file or directory.
    # Git Bash also needs POSIX-style paths; backslashes break `mkdir -p "$OUT"`.
    bash = shutil.which("bash") or "bash"
    cmd = f'"{bash}" "{GREP.as_posix()}" "{tmp.as_posix()}"'
    code, out = run(cmd, timeout=420)
    summaries = sorted(tmp.glob("S21-063_*_00_summary.log"))
    count = "UNKNOWN"
    if summaries:
        text = summaries[-1].read_text(encoding="utf-8", errors="replace")
        m = re.search(r"DATA_CALLSITE_COUNT=(\d+)", text)
        if m:
            count = m.group(1)
    ev.log("rest.data_callsites", "PASS" if count == "0" else "REVIEW", cmd,
           f"canonical s21_grep_evidence.sh DATA_CALLSITE_COUNT={count} "
           f"(rc={code}); summary={summaries[-1].name if summaries else 'none'}")
    # Keep the evidence self-contained: copy the canonical summary into our prefix.
    if summaries:
        dest = ev.directory / f"{ev.prefix}_rest_grep_summary.log"
        dest.write_text(summaries[-1].read_text(encoding="utf-8", errors="replace"),
                        encoding="utf-8")


def routing_evidence(ev: Evidence, n: int) -> None:
    """Capture the live DB_READ_ROUTE_DECISION lines from the backend containers.

    REPLICA_OK/route=READ proves GETs hit the streaming replica; WRITE_PRIMARY/
    route=WRITE proves POSTs went to the primary; HARD_ERROR must be 0 (a fresh
    lag sample is required). The probe startup line proves read routing was
    genuinely enabled rather than silently falling back to the write DS.
    """
    cmd = ("docker compose --profile scale --profile kafka --profile pgbouncer "
           f"{COMPOSE_FILES} logs --no-color backend-scale")
    code, out = run(cmd, timeout=180)
    lines = [line for line in out.splitlines() if "DB_READ_ROUTE_DECISION" in line]
    replica_ok = sum(1 for line in lines if "decision=REPLICA_OK" in line and "route=READ" in line)
    fallback = sum(1 for line in lines if "decision=PRIMARY_FALLBACK" in line)
    hard_error = sum(1 for line in lines if "decision=HARD_ERROR" in line)
    writes = sum(1 for line in lines if "decision=WRITE_PRIMARY" in line and "route=WRITE" in line)
    probe = [line for line in out.splitlines() if "Replica lag probe started" in line]
    dest = ev.directory / f"{ev.prefix}_routing_N{n}.log"
    sample = lines[:30] + (["..."] if len(lines) > 60 else []) + lines[-30:]
    dest.write_text(
        f"# routing evidence after N={n} (rc={code})\n"
        f"audit_lines={len(lines)} replica_ok_route_read={replica_ok} "
        f"primary_fallback={fallback} hard_error={hard_error} "
        f"write_primary={writes} probe_started={len(probe)}\n\n"
        + "\n".join(sample) + "\n", encoding="utf-8")
    ev.log(f"routing.N{n}",
           "PASS" if replica_ok > 0 and writes > 0 and hard_error == 0 and probe else "REVIEW",
           cmd,
           f"audit_lines={len(lines)} replica_ok_route_read={replica_ok} "
           f"primary_fallback={fallback} hard_error={hard_error} write_primary={writes} "
           f"probe_started={len(probe)}; details={dest.name}")


def scaling_conclusion(ev: Evidence, metrics: dict[int, dict]) -> None:
    if not all(n in metrics for n in TARGETS):
        ev.log("scaling.verdict", "NOT RUN", "1/2/4 comparison",
               "one or more replica steps have no valid measurement")
        return
    rps = {n: metrics[n]["throughput_rps"] for n in TARGETS}
    g12 = round(rps[2] / rps[1], 2) if rps[1] else 0
    g24 = round(rps[4] / rps[2], 2) if rps[2] else 0
    scaling = rps[2] > rps[1] and rps[4] > rps[2]
    ev.log("scaling.numbers", "PASS" if scaling else "REVIEW", "throughput(N)=rps",
           f"N1={rps[1]} N2={rps[2]} N4={rps[4]} rps; gain_1to2={g12}x gain_2to4={g24}x; "
           f"thresholds PROPOSED O-R21-05")
    ev.log("scaling.verdict", "REVIEW", "AC-S21-20",
           ("throughput rises with replicas on a real business path (see numbers)" if scaling
            else "throughput does NOT rise monotonically with replicas — bottleneck to fix/review")
           + "; final CO/KHONG is QA/PM decision in TR-S21-001; O-R21-05 pending")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--evidence-dir", default=str(DEFAULT_EVIDENCE))
    ap.add_argument("--requests", type=int, default=480, help="total measured requests per replica step")
    ap.add_argument("--concurrency", type=int, default=24, help="fixed concurrent client threads")
    ap.add_argument("--warmup", type=int, default=12,
                    help="warmup requests per worker (JIT/cache steady state), not measured")
    ap.add_argument("--no-force", action="store_true",
                    help="never force-recreate; keep JVMs warm across replica steps")
    ap.add_argument("--prefix", default="S21-078")
    ap.add_argument("--replicas", type=int, nargs="+", default=list(TARGETS),
                    help="replica sequence; e.g. '4 1' for a scale-down control run")
    ap.add_argument("--skip-compose", action="store_true",
                    help="do not start/stop replicas (assume N=1 already up); only N=1 measured")
    ap.add_argument("--no-grep", action="store_true",
                    help="skip the slow canonical grep (use for short control runs)")
    args = ap.parse_args()
    ev = Evidence(Path(args.evidence_dir), args.prefix)
    ev.log("harness.config", "PASS", "TASK-651 / S21-078 round 4 (real read routing)",
           f"targets={args.replicas} requests/step={args.requests} concurrency={args.concurrency} "
           f"warmup/worker={args.warmup} force_recreate={not args.no_force} "
           "baseline=931df4fd+worktree; "
           "write.url=jdbc:postgresql://pgbouncer:6432/" + DB + "; "
           "read.url=jdbc:postgresql://postgres-replica:5432/" + DB + "; "
           "read.enabled=true; replica.probe.enabled=true interval=250ms; "
           "read.pool.max=48/min=0; "
           "GET=reader session / POST=writer session (ryw-isolated); "
           "scope predicate=DataScopePredicate (same as Panache @Filter); "
           "max_poll_records=500; JAVA_OPTS=-Xms64m -Xmx256m")
    if not preflight(ev):
        ev.log("verdict", "NOT RUN", "AC-S21-20", "preflight failed; no numbers fabricated")
        ev.write_json()
        return 2
    if not seed_and_verify_replica(ev):
        ev.log("verdict", "NOT RUN", "AC-S21-20", "seed/replica replay failed; no numbers fabricated")
        ev.write_json()
        return 2

    metrics: dict[int, dict] = {}
    first = True
    targets = (1,) if args.skip_compose else tuple(args.replicas)
    for n in targets:
        if not args.skip_compose and not compose_up(ev, n, force=first and not args.no_force):
            ev.log(f"load.{n}", "NOT RUN", "compose up", "replicas not started")
            first = False
            continue
        first = False
        ports = discover_ports(ev, n)
        if not wait_ready(ev, n, ports[:n]):
            ev.log(f"load.{n}", "NOT RUN", "readiness", "replicas not healthy")
            continue
        if not wait_lag_sample(ev, n):
            ev.log(f"load.{n}", "NOT RUN", "lag sample gate", "no fresh sample; no load fabricated")
            continue
        m = load(ev, n, ports, args.requests, args.concurrency, TENANTS, READERS, args.warmup)
        if m:
            metrics[n] = m
        routing_evidence(ev, n)
    if not args.no_grep:
        rest_grep(ev)
    scaling_conclusion(ev, metrics)
    ev.log("verdict", "REVIEW", "AC-S21-20",
           "business-path measurements above; CO/KHONG + threshold O-R21-05 are "
           "QA/PM decisions; developer did not fabricate or self-approve")
    ev.write_json()
    return 0


if __name__ == "__main__":
    sys.exit(main())
