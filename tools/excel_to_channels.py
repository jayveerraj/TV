"""Turns iptv-org-india-channels.xlsx into the channel list bundled with the app.

Usage (from the project root):
    pip install openpyxl
    python tools/excel_to_channels.py

Rows with "Yes" in "Already in Official tab" go to the Official tab, the rest to Community.
"""
import json
import pathlib

from openpyxl import load_workbook

ROOT = pathlib.Path(__file__).resolve().parent.parent
EXCEL = ROOT / "iptv-org-india-channels.xlsx"
OUT = ROOT / "composeApp" / "src" / "commonMain" / "composeResources" / "files" / "channels.json"


def text(value):
    return str(value).strip() if value is not None else ""


sheet = load_workbook(EXCEL, read_only=True)["Channels"]
rows = sheet.iter_rows(values_only=True)
header = [text(h) for h in next(rows)]

channels, seen = [], set()
for row in rows:
    cell = dict(zip(header, row))
    channel_id, name, url = text(cell["iptv-org ID"]), text(cell["Channel"]), text(cell["Stream URL"])
    if not channel_id or not name or not url or channel_id in seen:
        continue
    seen.add(channel_id)
    channel = {
        "id": channel_id,
        "name": name,
        "language": text(cell["Language"]),
        "category": text(cell["Category"]).split(",")[0].strip() or "Other",
        "official": text(cell["Already in Official tab"]).lower() == "yes",
        "streamUrl": url,
        "backupUrl": text(cell["Backup URL"]),
        "logoUrl": text(cell["Logo URL"]),
        "userAgent": text(cell["User-Agent"]),
        "referrer": text(cell["Referrer"]),
    }
    channels.append({k: v for k, v in channel.items() if v != ""})

OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text(json.dumps({"channels": channels}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
official = sum(c["official"] for c in channels)
print(f"{len(channels)} channels ({official} official, {len(channels) - official} community) -> {OUT.relative_to(ROOT)}")
