#!/usr/bin/env python3
"""Spike S5 helper: emit SQL that publishes a plugin version from plugin.json.

Some default plugins (employee) have no plugin_versions row in Core migrations,
so PluginLifecycleService cannot install them. This fixture publishes the
current plugin.json manifest so the in-process bundle can be exercised. It is
evidence of a packaging gap, not a production migration. Run with -I.
"""
import base64
import json
import sys
from pathlib import Path

if len(sys.argv) != 3:
    print("usage: seed-plugin-version.py <plugin.json> <output.sql>", file=sys.stderr)
    sys.exit(2)

manifest = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8-sig"))
plugin_key = manifest["id"]
version = manifest["version"]
encoded = base64.b64encode(json.dumps(manifest).encode()).decode()

sql = f"""
INSERT INTO plugin_versions (catalog_id, version, release_status, core_compatibility,
    dependencies, platforms, permissions, entities, ui_manifest, distribution, manifest,
    migration_policy, rollback_strategy, template_version, published_at)
SELECT pc.id, '{version}', 'PUBLISHED', m->>'core_version_compatibility',
    COALESCE(m->'dependencies','[]'), COALESCE(m->'platforms','{{}}'),
    COALESCE(m->'permissions','[]'), COALESCE(m->'entities','[]'),
    COALESCE(m->'ui_manifest','{{}}'), COALESCE(m->'distribution','{{}}'),
    m, COALESCE(m->>'migration_policy','COMPATIBLE'),
    COALESCE(m->>'rollback_strategy','SNAPSHOT_RESTORE'), m->>'template_version', now()
FROM plugin_catalog pc, LATERAL (SELECT convert_from(decode('{encoded}','base64'),'UTF8')::jsonb AS m) x
WHERE pc.plugin_key = '{plugin_key}'
ON CONFLICT (catalog_id, version) DO NOTHING;
"""
Path(sys.argv[2]).write_text(sql, encoding="utf-8")
print(f"wrote {sys.argv[2]} for {plugin_key}@{version}")
