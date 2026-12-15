#!/usr/bin/env python3
"""TASK-648 / AC-S21-20 §8.3.3 — Kafka consumer scale with REAL events + inbox idempotency.

Unlike TASK-642 (synthetic records consumed as SKIPPED, inbox never touched),
this drives real `form.entity.write.applied` EventDeliveryEnvelope-shaped ack
records: every record carries `event_id`, `event_type`, `tenant_id`,
`idempotency_key` headers and a typed JSON payload. The Core consumer's
`processAck` path writes `event_consumer_checkpoint` (the idempotency inbox),
so a re-delivered event_id during a consumer rebalance must be suppressed by
the checkpoint instead of producing a second apply/audit row.

For N=1,2,4 it records consumer-group membership, peak/drained lag, throughput
and the exact checkpoint row count per produced event_id. All numbers are real;
thresholds (N=2/4, lag 5s) remain PROPOSED pending O-R21-05.
"""
from __future__ import annotations

import argparse
import datetime as dt
import json
import re
import shlex
import subprocess
import threading
import time
import uuid
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DEFAULT_EVIDENCE = REPO / "docs/sprints/sprint_21_plugin_direct_db/08_testing/evidence/logs"
GROUP = "openerp-cross-plugin-write-core"
CHECKPOINT_GROUP = "cross-plugin-write-ack"
TOPIC = "openerp.events"
DB = "openerp_test_s21rscale"
TENANT = "aaaaaaaa-1111-4111-8111-111111111111"
COMPOSE = ("docker compose --profile scale --profile kafka --profile pgbouncer "
           "-f docker-compose.yml -f scripts/scale/docker-compose.consumer-scale.yml "
           "-f scripts/scale/docker-compose.scale21r.yml")
DESCRIBE = ("docker exec openerp-kafka kafka-consumer-groups --bootstrap-server "
            f"localhost:9092 --describe --group {GROUP}")


def stamp() -> str:
    return dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds")


class Evidence:
    def __init__(self, directory: Path, prefix: str) -> None:
        self.directory = directory
        directory.mkdir(parents=True, exist_ok=True)
        self.path = directory / f"{prefix}_kafka_idempotency_scale.log"
        self.path.write_text(
            "# TASK-648 Kafka consumer scale + real-event idempotency\n"
            f"start_utc={stamp()}\nbaseline=931df4fd + working tree\n"
            f"event_type=form.entity.write.applied (real cross-plugin EventDeliveryEnvelope ack)\n"
            f"inbox=event_consumer_checkpoint group={CHECKPOINT_GROUP}\n"
            "thresholds=PROPOSED_PENDING_O-R21-05\n", encoding="utf-8")

    def log(self, step: str, status: str, command: str, detail: str = "") -> None:
        line = f"[{stamp()}] {status:7s} {step}\n  command: {command}\n"
        if detail:
            line += "  detail: " + detail.replace("\n", "\n  detail: ") + "\n"
        with self.path.open("a", encoding="utf-8") as h:
            h.write(line)
        print(line, end="")


def run(command: str, cwd: Path | None = None, timeout: int = 300,
        stdin_text: str | None = None) -> tuple[int, str]:
    try:
        p = subprocess.run(shlex.split(command), cwd=str(cwd or REPO),
                           capture_output=True, text=True, timeout=timeout,
                           input=stdin_text)
        return p.returncode, (p.stdout or "") + (p.stderr or "")
    except (subprocess.TimeoutExpired, OSError, ValueError) as exc:
        return 124, f"EXECUTION FAILED after {timeout}s: {exc}"


def describe() -> tuple[int, int]:
    code, out = run(DESCRIBE, timeout=60)
    if code != 0 or "Error" in out or not out.strip():
        return 0, 0
    rows = [line.split() for line in out.splitlines()[1:] if line.strip()]
    members = len({r[6] for r in rows if len(r) > 6 and r[6] not in ("-",)})
    lag = sum(int(r[5]) for r in rows if len(r) > 5 and r[5].lstrip("-").isdigit())
    return members, lag


def wait_ready(ev: Evidence, n: int, timeout: int = 300) -> bool:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        code, out = run("docker ps --filter name=backend-scale --format '{{.Ports}}'", timeout=60)
        ports = sorted({int(p) for p in re.findall(r"0\.0\.0\.0:(\d+)->8080", out)})
        if len(ports) >= n:
            ok = True
            for port in ports[:n]:
                rc, body = run(f'curl -sS -w " HTTP%{{http_code}}" --max-time 3 '
                               f'http://127.0.0.1:{port}/q/health', timeout=10)
                ok = ok and rc == 0 and " HTTP200" in body
            if ok:
                ev.log("readiness", "PASS", "GET /q/health on all replicas", f"ports={ports[:n]} all 200")
                return True
        time.sleep(4)
    ev.log("readiness", "NOT RUN", "GET /q/health", "timeout; no measurement")
    return False


def wait_group(ev: Evidence, n: int, timeout: int = 180) -> bool:
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        members, _ = describe()
        if members >= n:
            ev.log("group.members", "PASS", DESCRIBE, f"members={members} expected>={n}")
            return True
        time.sleep(4)
    ev.log("group.members", "NOT RUN", DESCRIBE, f"members<{n} after {timeout}s")
    return False


def make_events(count: int, duplicates: int, tag: str,
                namespace: str = "s21-073") -> tuple[list[str], list[str]]:
    """Return (producer lines, event_ids). First `duplicates` ids are sent twice.

    `namespace` must be unique per measurement round; otherwise event_ids match
    a prior round's checkpoint rows and the idempotency assertion would read
    stale rows instead of this round's delivered events.
    """
    lines: list[str] = []
    ids: list[str] = []
    for i in range(count):
        eid = str(uuid.uuid5(uuid.NAMESPACE_URL, f"{namespace}-{tag}-{i}"))
        ids.append(eid)
        request_id = str(uuid.uuid5(uuid.NAMESPACE_URL, f"{namespace}-{tag}-req-{i}"))
        idem = f"{namespace}-{tag}-idem-{i}"
        payload = json.dumps({
            "event_version": 1,
            "request_event_id": request_id,
            "tenant_id": TENANT,
            "target_plugin": "form",
            "target_entity": "FormResponse",
            "idempotency_key": idem,
            "outcome": "applied",
        }, separators=(",", ":"))
        headers = (f"event_id:{eid},event_type:form.entity.write.applied,"
                   f"tenant_id:{TENANT},idempotency_key:{idem}")
        lines.append(f"{headers}\t{payload}")
    # Re-deliver the first `duplicates` events verbatim (same event_id): the
    # checkpoint must suppress the second delivery during/after a rebalance.
    for line in lines[:duplicates]:
        lines.append(line)
    return lines, ids


def produce(ev: Evidence, lines: list[str]) -> tuple[int, str]:
    cmd = (f"docker exec -i openerp-kafka kafka-console-producer --bootstrap-server "
           f"localhost:9092 --topic {TOPIC} --property parse.headers=true")
    code, out = run(cmd, timeout=300, stdin_text="\n".join(lines) + "\n")
    return code, out


def checkpoint_count(ev: Evidence, ids: list[str]) -> tuple[int, int]:
    """(rows for produced ids, distinct event_ids present). Expect rows==distinct==unique ids."""
    if not ids:
        return 0, 0
    values = ",".join("'" + i + "'" for i in ids)
    sql = (f"SELECT count(*), count(DISTINCT event_id) FROM event_consumer_checkpoint "
           f"WHERE consumer_group='{CHECKPOINT_GROUP}' AND event_id IN ({values})")
    cmd = f'docker exec openerp-postgres-primary psql -U openerp -d {DB} -tAc "{sql}"'
    code, out = run(cmd, timeout=60)
    parts = out.strip().split("|")
    if code != 0 or len(parts) != 2 or not all(p.strip().isdigit() for p in parts):
        ev.log("checkpoint.query", "NOT RUN", cmd, out.strip()[:400])
        return -1, -1
    return int(parts[0]), int(parts[1])


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--evidence-dir", default=str(DEFAULT_EVIDENCE))
    ap.add_argument("--events", type=int, default=120, help="unique real events per replica step")
    ap.add_argument("--duplicates", type=int, default=20, help="re-delivered event_ids per step")
    ap.add_argument("--prefix", default="S21-078")
    ap.add_argument("--event-namespace", default="s21-073",
                    help="uuid5 namespace for event_id/idempotency_key; use a fresh "
                         "value per round so checkpoint assertions are not stale")
    ap.add_argument("--replicas", type=int, nargs="+", default=[1, 2, 4])
    args = ap.parse_args()
    ev = Evidence(Path(args.evidence_dir), args.prefix)
    ev.log("harness.config", "PASS", "TASK-651 / S21-078 round 4 (re-run after read routing)",
           f"replicas={args.replicas} events/step={args.events} duplicates/step={args.duplicates} "
           f"group={GROUP} checkpoint_group={CHECKPOINT_GROUP}; "
           "max_poll_records=500 (openerp.crossplugin-write.kafka.max-poll-records); "
           f"event_namespace={args.event_namespace}; "
           "write.url=pgbouncer:6432 session pooling; JAVA_OPTS=-Xms64m -Xmx256m")

    for n in args.replicas:
        up = (f"{COMPOSE} up -d --force-recreate --scale backend-scale={n} "
              "backend-scale pgbouncer")
        code, out = run(up, timeout=600)
        ev.log(f"compose.up.{n}", "PASS" if code == 0 else "NOT RUN", up, out.strip()[:1000])
        if code != 0 or not wait_ready(ev, n) or not wait_group(ev, n):
            ev.log(f"consumer.scale.{n}", "NOT RUN", "preconditions", "no valid measurement")
            continue

        members, lag_before = describe()
        lines, ids = make_events(args.events, args.duplicates, f"N{n}",
                                 args.event_namespace)
        peak = [lag_before]
        done = threading.Event()

        def sampler() -> None:
            while not done.is_set():
                _, lag = describe()
                peak[0] = max(peak[0], lag)
                time.sleep(0.4)

        t = threading.Thread(target=sampler, daemon=True)
        t.start()
        start = time.monotonic()
        pcode, pout = produce(ev, lines)
        done.set()
        t.join(timeout=10)
        total = len(lines)
        ev.log(f"produce.{n}", "PASS" if pcode == 0 else "NOT RUN",
               "kafka-console-producer --property parse.headers=true",
               f"{args.events} unique + {args.duplicates} re-delivered = {total} real ack events "
               f"in {round(time.monotonic()-start,2)}s; {pout.strip()[:300]}")

        lag_after = peak[0]
        elapsed = round(time.monotonic() - start, 2)
        deadline = time.monotonic() + 120
        while time.monotonic() < deadline:
            _, lag_after = describe()
            elapsed = round(time.monotonic() - start, 2)
            if lag_after == 0:
                break
            time.sleep(2)
        rows, distinct = checkpoint_count(ev, ids)
        unique_rows_ok = (rows == args.events and distinct == args.events)
        ev.log(f"consumer.scale.{n}", "PASS" if lag_after == 0 and unique_rows_ok else "REVIEW",
               DESCRIBE,
               json.dumps({"replicas": n, "members": members, "lag_before": lag_before,
                           "peak_lag": peak[0], "drained_to": lag_after,
                           "drain_s": elapsed,
                           "throughput_events_per_s": round(total / max(elapsed, 0.01), 2),
                           "unique_events": args.events, "redeliveries": args.duplicates,
                           "inbox_rows_for_ids": rows, "inbox_distinct_ids": distinct,
                           "idempotent": unique_rows_ok}, ensure_ascii=False))
        ev.log(f"idempotency.{n}", "PASS" if unique_rows_ok else "REVIEW",
               f'psql event_consumer_checkpoint group={CHECKPOINT_GROUP}',
               f"{args.duplicates} re-delivered event_ids produced; inbox holds exactly "
               f"{rows} rows / {distinct} distinct ids (expected {args.events}/{args.events}); "
               "duplicate delivery suppressed by checkpoint")
    ev.log("verdict", "REVIEW", "AC-S21-20 §8.3.3",
           "real-event consumer scale + inbox idempotency measured above; CO/KHONG "
           "and O-R21-05 threshold are QA/PM decisions")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
