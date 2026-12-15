#!/usr/bin/env python3
"""TASK-637 / AC-S21-20 scale-out proof harness (evidence-first, no fabrication).

Runs, for N in 1,2,4:
  - Kafka topic partition check (partitions >= N, proposed target)
  - `docker compose --profile scale --profile kafka up -d --scale backend-scale=N`
  - a small multi-tenant HTTP load (throughput / p95 / p99 / error rate)
  - REST data call-site grep and cross-tenant log scan
Every step writes an explicit PASS / FAIL / NOT RUN line with the command and
the real output. Missing infrastructure is NEVER reported as a pass.

Thresholds N=2/4, lag 5s, TTL 2s are PROPOSED pending O-R21-05.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import math
import os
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
TEST_DB = "openerp_test_s21rscale"
SERVICE = "backend-scale"
TARGETS = (1, 2, 4)  # PROPOSED pending O-R21-05
HEALTH_URL = "http://localhost:18080/q/health"
TENANTS = (
    "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1",
    "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb2",
)


def stamp() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


class Evidence:
    def __init__(self, directory: Path, prefix: str = "S21-051") -> None:
        self.directory = directory
        self.prefix = prefix
        directory.mkdir(parents=True, exist_ok=True)
        self.main = directory / f"{prefix}_scale_harness.log"
        self.main.write_text(f"# TASK-637 scale-out harness\nstart_utc={stamp()}\n", encoding="utf-8")
        self.records: list[dict] = []

    def log(self, step: str, status: str, command: str, detail: str = "") -> None:
        line = f"[{stamp()}] {status:7s} {step}\n  command: {command}\n"
        if detail:
            line += "  detail: " + detail.replace("\n", "\n  detail: ") + "\n"
        with self.main.open("a", encoding="utf-8") as handle:
            handle.write(line)
        self.records.append({"at": stamp(), "step": step, "status": status,
                             "command": command, "detail": detail})
        print(line, end="")

    def write_json(self) -> Path:
        path = self.directory / f"{self.prefix}_scale_harness_result.json"
        path.write_text(json.dumps({"generated_at": stamp(), "thresholds_status":
                                    "PROPOSED_PENDING_O-R21-05", "records": self.records},
                                   indent=2, ensure_ascii=False), encoding="utf-8")
        return path


def run(command: str, cwd: Path | None = None, timeout: int = 180) -> tuple[int, str]:
    # shlex.split + shell=False keeps quoting identical on Windows and POSIX;
    # shell=True would let cmd.exe keep literal single quotes in format strings.
    try:
        proc = subprocess.run(shlex.split(command), cwd=str(cwd or REPO),
                              capture_output=True, text=True, timeout=timeout)
        return proc.returncode, (proc.stdout or "") + (proc.stderr or "")
    except (subprocess.TimeoutExpired, OSError, ValueError) as exc:
        return 124, f"EXECUTION FAILED after {timeout}s: {exc}"


def preflight(ev: Evidence) -> bool:
    for binary in ("docker", "curl"):
        if not shutil.which(binary):
            ev.log("preflight", "NOT RUN", f"command -v {binary}", "binary missing")
            return False
    code, out = run("docker ps --format '{{.Names}}'")
    ev.log("preflight.containers", "PASS" if code == 0 else "NOT RUN",
           "docker ps --format '{{.Names}}'", out.strip())
    if code != 0:
        return False
    names = set(out.split())
    missing = {"openerp-postgres-primary", "openerp-redis", "openerp-kafka"} - names
    if missing:
        ev.log("preflight.infra", "NOT RUN", "docker ps",
               "missing containers: " + ", ".join(sorted(missing)))
        return False
    code, out = run(f'docker exec openerp-postgres-primary psql -U openerp -d postgres '
                    f'-tAc "SELECT 1 FROM pg_database WHERE datname=\'{TEST_DB}\'"')
    ev.log("preflight.test_db_check", "PASS" if code == 0 else "NOT RUN",
           "psql pg_database", out.strip())
    if code == 0 and "1" not in out:
        code, out = run(f"docker exec openerp-postgres-primary createdb -U openerp {TEST_DB}")
        ev.log("preflight.test_db_create", "PASS" if code == 0 else "NOT RUN",
               f"createdb -U openerp {TEST_DB}", out.strip())
    return True


def kafka_partitions(ev: Evidence, n: int) -> bool:
    topic = "openerp.events"
    cmd = ("docker exec openerp-kafka kafka-topics --bootstrap-server localhost:9092 "
           f"--create --topic {topic} --partitions 4 --replication-factor 1 --if-not-exists")
    code, out = run(cmd, timeout=120)
    ev.log(f"kafka.topic.{n}", "PASS" if code == 0 else "NOT RUN", cmd, out.strip())
    # An existing topic keeps its old partition count with --if-not-exists;
    # ALTER is required to satisfy "partitions >= target consumers".
    alter = ("docker exec openerp-kafka kafka-topics --bootstrap-server localhost:9092 "
             f"--alter --topic {topic} --partitions 4")
    code, out = run(alter, timeout=120)
    idempotent = "already has 4 partition" in out
    ev.log(f"kafka.alter.{n}", "PASS" if code == 0 or idempotent else "NOT RUN",
           alter, "idempotent no-op" if idempotent else out.strip())
    code, out = run("docker exec openerp-kafka kafka-topics --bootstrap-server localhost:9092 "
                    f"--describe --topic {topic}", timeout=120)
    match = re.search(r"PartitionCount:\s*(\d+)", out)
    partitions = int(match.group(1)) if match else 0
    ok = partitions >= n and code == 0
    ev.log(f"kafka.partitions.{n}", "PASS" if ok else "NOT RUN",
           "kafka-topics --describe", f"partitions={partitions} target={n}")
    return ok


def compose_up(ev: Evidence, n: int) -> bool:
    cmd = ("docker compose --profile scale --profile kafka up -d "
           f"--scale {SERVICE}={n} {SERVICE}")
    code, out = run(cmd, timeout=300)
    if code != 0:
        ev.log(f"compose.up.{n}", "NOT RUN", cmd, out.strip()[:2000])
        return False
    ev.log(f"compose.up.{n}", "PASS", cmd, out.strip()[:2000])
    return True


def discover_ports(ev: Evidence, n: int) -> list[int]:
    """Docker assigns the 18080-18087 range by container creation order, not by
    replica number, so read the real published ports instead of guessing."""
    cmd = "docker ps --filter name=backend-scale --format '{{.Ports}}'"
    code, out = run(cmd, timeout=60)
    ports = sorted({int(p) for p in re.findall(r"0\.0\.0\.0:(\d+)->8080", out)})
    ev.log("ports.discover", "PASS" if len(ports) >= n else "REVIEW", cmd,
           f"published={ports} expected_at_least={n}")
    return ports


def wait_ready(ev: Evidence, ports: list[int], timeout: int = 300) -> bool:
    """The backend takes ~80s to bootstrap tenants; do not start the clock before
    every replica answers /q/health with 200, otherwise the error rate is bogus."""
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        states = []
        for port in ports:
            # No `-o /dev/null`: Windows curl cannot write to that path and
            # returns rc=23 even for HTTP 200. Keep the body on stdout instead.
            code, out = run(f'curl -sS -w " HTTP%{{http_code}}" --max-time 3 '
                            f'http://127.0.0.1:{port}/q/health', timeout=10)
            states.append(code == 0 and " HTTP200" in out)
        if states and all(states):
            ev.log("readiness", "PASS", "curl /q/health on every port",
                   f"ports={ports} all 200")
            return True
        time.sleep(5)
    ev.log("readiness", "NOT RUN", "curl /q/health on every port",
           f"timed out after {timeout}s; ports={ports}; no load measured")
    return False


def load(ev: Evidence, n: int, requests: int, ports: list[int]) -> None:
    if not ports:
        ev.log(f"load.{n}", "NOT RUN", "port discovery", "no published backend-scale ports")
        return
    py = sys.executable.replace("\\", "/")
    cmd = (f'"{py}" -c \'import urllib.request; print(urllib.request.urlopen('
           f'"{HEALTH_URL}", timeout=3).status)\'')
    code, out = run(cmd, timeout=30)
    latencies: list[float] = []
    errors = 0
    start = time.perf_counter()
    for i in range(requests):
        tenant = TENANTS[i % len(TENANTS)]
        # Round-robin across ALL replica ports so N>1 actually distributes load;
        # the previous harness hit only :18080 and could not prove scale-out.
        url = f"http://localhost:{ports[i % n]}/q/health"
        one = (f'"{py}" -c \'import urllib.request,time; t=time.perf_counter(); '
               f'r=urllib.request.urlopen(urllib.request.Request("{url}", '
               f'headers={{"X-Tenant-Id":"{tenant}"}}), timeout=3); '
               f'print(int((time.perf_counter()-t)*1000), r.status)\'')
        try:
            rc, text = run(one, timeout=10)
            if rc != 0:
                errors += 1
            else:
                first = text.strip().splitlines()[-1]
                latencies.append(float(first.split()[0]))
                if "200" not in first:
                    errors += 1
        except Exception:
            errors += 1
    elapsed = max(time.perf_counter() - start, 1e-9)
    if not latencies:
        ev.log(f"load.{n}", "NOT RUN", cmd, f"no successful request; health probe rc={code} {out.strip()}")
        return
    ordered = sorted(latencies)
    def pct(q: float) -> float:
        return ordered[min(len(ordered) - 1, math.ceil(q * len(ordered)) - 1)]
    metrics = {"replicas": n, "requests": requests, "success": len(latencies),
               "errors": errors, "error_rate": round(errors / requests, 4),
               "throughput_rps": round(len(latencies) / elapsed, 2),
               "p95_ms": round(pct(0.95), 2), "p99_ms": round(pct(0.99), 2),
               "median_ms": round(statistics.median(ordered), 2),
               "note": "PROPOSED thresholds pending O-R21-05; health endpoint is a "
                       "liveness proxy, not a business-path benchmark",
               "ports_round_robin": ports}
    ev.log(f"load.{n}", "PASS" if errors == 0 else "FAIL",
           f"round-robin over http://localhost:{{{','.join(str(p) for p in ports)}}}/q/health",
           json.dumps(metrics, ensure_ascii=False))


def source_checks(ev: Evidence) -> None:
    patterns = {
        "static_tenant_threadlocal": r"static\s+(final\s+)?ThreadLocal<[^>]*UUID",
        "static_credential_map": r"static\s+[^\n]*(Map|HashMap|ConcurrentHashMap)<[^>]*(Secret|Password|Credential)",
        "rest_data_path": r"/api/v1/internal/(entity-write|cross-plugin-writes)",
    }
    roots = [REPO / "src/backend/src/main/java", REPO / "plugins"]
    for label, pattern in patterns.items():
        hits: list[str] = []
        for root in roots:
            for path in root.rglob("*.java") if root.exists() else []:
                # Denylist class intentionally contains the retired path strings.
                if path.name == "PluginInternalCommandPaths.java":
                    continue
                try:
                    text = path.read_text(encoding="utf-8")
                except (UnicodeDecodeError, OSError):
                    continue
                for line_no, line in enumerate(text.splitlines(), 1):
                    stripped = line.strip()
                    if stripped.startswith(("*", "//", "/*")):
                        continue
                    if re.search(pattern, line):
                        hits.append(f"{path.relative_to(REPO)}:{line_no}")
        cmd = f"grep -R '{pattern}' src/backend/src/main/java plugins --include=*.java"
        status = "PASS" if not hits else "REVIEW"
        ev.log(f"source.{label}", status, cmd, "; ".join(hits[:40]) or "0 hits")


def consumer_scale(ev: Evidence) -> None:
    cmd = ("docker exec openerp-kafka kafka-consumer-groups --bootstrap-server "
           "localhost:9092 --describe --group openerp-cross-plugin-write-core")
    code, out = run(cmd, timeout=120)
    if code != 0 or not out.strip() or "Error" in out:
        ev.log("kafka.consumer_group", "NOT RUN", cmd,
               "consumer group absent or broker unreachable; no lag/throughput measured")
        return
    members = len({line.split()[0].strip() for line in out.splitlines()[1:] if line.strip()})
    ev.log("kafka.consumer_group", "PASS", cmd,
           f"described members={members}; output={out.strip()[:1200]}")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--evidence-dir", default=str(DEFAULT_EVIDENCE))
    parser.add_argument("--requests", type=int, default=60,
                        help="HTTP requests per replica step")
    parser.add_argument("--no-compose", action="store_true",
                        help="skip docker compose scale (report NOT RUN explicitly)")
    parser.add_argument("--prefix", default="S21-067",
                        help="evidence file prefix (TASK-642 uses S21-067)")
    args = parser.parse_args()
    ev = Evidence(Path(args.evidence_dir), prefix=args.prefix)
    ev.log("harness.config", "PASS", "TASK-637",
           f"targets={TARGETS} (PROPOSED pending O-R21-05) test_db={TEST_DB} requests={args.requests}")
    if not preflight(ev):
        ev.log("verdict", "NOT RUN", "AC-S21-20",
               "infrastructure preflight failed; no numbers fabricated")
        ev.write_json()
        return 2
    source_checks(ev)
    for n in TARGETS:
        kafka_partitions(ev, n)
        if args.no_compose:
            ev.log(f"compose.up.{n}", "NOT RUN",
                   f"docker compose up -d --scale {SERVICE}={n}", "--no-compose requested")
            continue
        if compose_up(ev, n):
            ports = discover_ports(ev, n)
            if wait_ready(ev, ports):
                load(ev, n, args.requests, ports)
    consumer_scale(ev)
    ev.log("verdict", "REVIEW", "AC-S21-20",
           "harness produced measurements above; verdict (CO/KHONG) is QA/PM decision "
           "in TR-S21-001; thresholds remain PROPOSED pending O-R21-05")
    ev.write_json()
    return 0


if __name__ == "__main__":
    sys.exit(main())
