#!/usr/bin/env python3
"""TASK-642 / AC-S21-20: Kafka consumer scale 1 -> N evidence on the real broker.

For N=1 and N=2 the script stops the replicas, DELETES the consumer group (so a
stale group from a previous run cannot be mistaken for the new consumers), waits
for every replica to be healthy, publishes probe records to `openerp.events`,
and records consumer-group membership plus peak/drained lag.

Synthetic records carry no cross-plugin event-type header, so the consumer
commits them as SKIPPED (CrossPluginWriteKafkaConsumerJob.handle). This measures
scale/lag/throughput only and does NOT claim idempotency-inbox coverage.
Thresholds (N=2/4, lag 5s) are PROPOSED pending O-R21-05.
"""
from __future__ import annotations

import argparse
import datetime as dt
import re
import shlex
import subprocess
import threading
import time
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
GROUP = "openerp-cross-plugin-write-core"
TOPIC = "openerp.events"
COMPOSE = ("docker compose --profile scale --profile kafka "
           "-f docker-compose.yml -f scripts/scale/docker-compose.consumer-scale.yml")
DESCRIBE = ("docker exec openerp-kafka kafka-consumer-groups --bootstrap-server "
            f"localhost:9092 --describe --group {GROUP}")


def stamp() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


def run(cmd: str, cwd: Path | None = None, timeout: int = 300) -> tuple[int, str]:
    try:
        p = subprocess.run(shlex.split(cmd), cwd=str(cwd or REPO),
                           capture_output=True, text=True, timeout=timeout)
        return p.returncode, (p.stdout or "") + (p.stderr or "")
    except (subprocess.TimeoutExpired, OSError, ValueError) as exc:
        return 124, f"EXECUTION FAILED after {timeout}s: {exc}"


class Evidence:
    def __init__(self, path: Path) -> None:
        self.path = path
        path.write_text(f"# TASK-642 consumer scale 1->N\nstart_utc={stamp()}\n"
                        f"thresholds=PROPOSED_PENDING_O-R21-05\n", encoding="utf-8")

    def log(self, step: str, status: str, command: str, detail: str = "") -> None:
        line = (f"[{stamp()}] {status:7s} {step}\n  command: {command}\n"
                + ("  detail: " + detail.replace("\n", "\n  detail: ") + "\n" if detail else ""))
        with self.path.open("a", encoding="utf-8") as h:
            h.write(line)
        print(line, end="")


def describe() -> tuple[int, int]:
    code, out = run(DESCRIBE, timeout=60)
    if code != 0 or "Error" in out or not out.strip():
        return 0, 0
    rows = [line.split() for line in out.splitlines()[1:] if line.strip()]
    # columns: GROUP TOPIC PARTITION CURRENT-OFFSET LOG-END-OFFSET LAG CONSUMER-ID ...
    members = len({r[6] for r in rows if len(r) > 6 and r[6] not in ("-",)})
    lag = sum(int(r[5]) for r in rows if len(r) > 5 and r[5].lstrip("-").isdigit())
    return members, lag


def discover_ports() -> list[int]:
    code, out = run("docker ps --filter name=backend-scale --format '{{.Ports}}'", timeout=60)
    return sorted({int(p) for p in re.findall(r"0\.0\.0\.0:(\d+)->8080", out)})


def wait_ready(ev: Evidence, n: int, timeout: int = 300) -> bool:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        ports = discover_ports()
        if len(ports) >= n:
            states = []
            for port in ports:
                code, out = run(f'curl -sS -w " HTTP%{{http_code}}" --max-time 3 '
                                f'http://127.0.0.1:{port}/q/health', timeout=10)
                states.append(code == 0 and " HTTP200" in out)
            if all(states):
                ev.log("readiness", "PASS", "curl /q/health", f"ports={ports} all 200")
                return True
        time.sleep(5)
    ev.log("readiness", "NOT RUN", "curl /q/health", f"not ready after {timeout}s")
    return False


def wait_group(ev: Evidence, n: int, timeout: int = 180) -> bool:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        members, _ = describe()
        if members >= n:
            ev.log("group.present", "PASS", DESCRIBE, f"members={members} expected>={n}")
            return True
        time.sleep(4)
    ev.log("group.present", "NOT RUN", DESCRIBE, f"members<{n} after {timeout}s")
    return False


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--evidence-dir", default=str(REPO /
                    "docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs"))
    ap.add_argument("--events", type=int, default=500)
    ap.add_argument("--prefix", default="S21-067")
    args = ap.parse_args()
    directory = Path(args.evidence_dir)
    directory.mkdir(parents=True, exist_ok=True)
    ev = Evidence(directory / f"{args.prefix}_consumer_scale.log")

    for n in (1, 2):
        stop = f"{COMPOSE} stop backend-scale"
        code, out = run(stop, timeout=300)
        ev.log(f"stop.{n}", "PASS" if code == 0 else "REVIEW", stop, out.strip()[:800])
        delete = ("docker exec openerp-kafka kafka-consumer-groups --bootstrap-server "
                  f"localhost:9092 --delete --group {GROUP}")
        code, out = run(delete, timeout=120)
        ev.log(f"group.delete.{n}", "PASS" if code == 0 else "REVIEW", delete, out.strip()[:600])
        up = f"{COMPOSE} up -d --force-recreate --scale backend-scale={n} backend-scale"
        code, out = run(up, timeout=600)
        ev.log(f"compose.up.{n}", "PASS" if code == 0 else "NOT RUN", up, out.strip()[:1200])
        if code != 0 or not wait_ready(ev, n) or not wait_group(ev, n):
            ev.log(f"consumer.scale.{n}", "NOT RUN", "preconditions", "no valid measurement")
            continue

        members, lag_before = describe()
        ev.log(f"consumer.baseline.{n}", "PASS", DESCRIBE,
               f"replicas={n} members={members} lag_before={lag_before}")
        produce = (f"docker exec openerp-kafka sh -c 'for i in $(seq 1 {args.events}); "
                   f"do echo scale-probe-$i; done | kafka-console-producer "
                   f"--bootstrap-server localhost:9092 --topic {TOPIC}'")
        peak = [lag_before]
        done = threading.Event()

        def sampler() -> None:
            while not done.is_set():
                _, lag = describe()
                peak[0] = max(peak[0], lag)
                time.sleep(0.4)

        sampler_thread = threading.Thread(target=sampler, daemon=True)
        sampler_thread.start()
        start = time.monotonic()
        code, out = run(produce, timeout=300)
        done.set()
        sampler_thread.join(timeout=10)
        ev.log(f"produce.{n}", "PASS" if code == 0 else "NOT RUN", produce,
               f"{args.events} events, produce_wall_s={round(time.monotonic()-start,2)}, "
               + out.strip()[:500])

        deadline = time.monotonic() + 90
        lag_after, elapsed = peak[0], round(time.monotonic() - start, 2)
        while time.monotonic() < deadline:
            _, lag_after = describe()
            elapsed = round(time.monotonic() - start, 2)
            if lag_after == 0:
                break
            time.sleep(2)
        ev.log(f"consumer.scale.{n}", "PASS" if peak[0] > 0 and lag_after == 0 else "REVIEW",
               DESCRIBE,
               f"replicas={n} members={members} lag_before={lag_before} peak={peak[0]} "
               f"drained_to={lag_after} in {elapsed}s; "
               f"throughput={round(args.events / max(elapsed, 0.01),2)} events/s; "
               "synthetic SKIPPED records (idempotency NOT exercised)")
    ev.log("verdict", "REVIEW", "AC-S21-20 §8.3.3",
           "lag/membership measured; verdict remains QA/PM decision; "
           "idempotency-inbox duplicate check Not Run with synthetic records")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
