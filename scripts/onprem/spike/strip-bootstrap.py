#!/usr/bin/env python3
"""Spike S5 helper: copy a plugin JAR without its /internal/tenant bootstrap
resource. Five plugins declare the same endpoint, which Quarkus rejects when
they are composed into one application (ADR-S20-002 gap). This script does not
change plugin source; it only prepares a packaging experiment. Run with -I.
"""
import re
import sys
import zipfile
from pathlib import Path

PATTERN = re.compile(
    r"(.*/resource/[^/]*BootstrapResource(\$.*)?\.class)|(^application\.properties$)")


def strip(source: Path, target: Path) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    removed = []
    with zipfile.ZipFile(source, "r") as src, zipfile.ZipFile(
            target, "w", zipfile.ZIP_DEFLATED) as dst:
        for item in src.infolist():
            if PATTERN.match(item.filename):
                removed.append(item.filename)
                continue
            dst.writestr(item, src.read(item.filename))
    print(f"{source.name}: removed {len(removed)} bootstrap entries -> {target}")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("usage: strip-bootstrap.py <source.jar> <target.jar>", file=sys.stderr)
        sys.exit(2)
    strip(Path(sys.argv[1]), Path(sys.argv[2]))
